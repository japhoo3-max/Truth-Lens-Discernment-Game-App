package com.example.core.data

import android.util.Base64
import com.example.core.model.*
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.CharBuffer
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import java.util.Arrays
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Phase 13: Complete Berean Notebook Backup & Integrity Service.
 *
 * Creates, inspects, and verifies versioned `.truthlensbackup` ZIP archives containing:
 * - `manifest.json` (schema version, app version, counts, timestamp, SHA-256 digests, optional KDF metadata)
 * - `dossiers/<id>.json` (or `.enc` when encrypted with a user-chosen password)
 *
 * Fully offline-first. Never silently alters or overwrites user investigations.
 * Integrity verification checks archive bytes against recorded SHA-256 checksums;
 * it does not authenticate external historical or theological truth.
 */
class NotebookBackupService(
    private val handoffService: InvestigationHandoffService = InvestigationHandoffServiceImpl()
) {
    companion object {
        private const val MANIFEST_ENTRY = "manifest.json"
        private const val DOSSIERS_PREFIX = "dossiers/"
        private const val MAX_ARCHIVE_BYTES = 100L * 1024L * 1024L
        private const val MAX_ENTRY_BYTES = 10 * 1024 * 1024
        private const val MAX_TOTAL_DECOMPRESSED_BYTES = 150L * 1024L * 1024L
        private const val MIN_ACCEPTABLE_V2_KDF_ITERATIONS = 10_000
        private const val GCM_TAG_BITS = BACKUP_GCM_TAG_BITS
        private const val GCM_IV_BYTES = BACKUP_GCM_IV_LENGTH_BYTES
        private const val SALT_BYTES = BACKUP_SALT_BYTES

        /**
         * RFC 2898 PBKDF2-HMAC-SHA256 fallback using [Mac]("HmacSHA256"), which has been available
         * on Android since API 1. Ensures Android API 24-25 never silently downgrade new backups
         * to PBKDF2WithHmacSHA1.
         */
        internal fun derivePbkdf2HmacSha256ViaMac(
            passwordChars: CharArray,
            salt: ByteArray,
            iterations: Int,
            keyLengthBytes: Int = 32
        ): ByteArray {
            val passwordByteBuffer = Charsets.UTF_8.encode(CharBuffer.wrap(passwordChars))
            val passwordBytes = ByteArray(passwordByteBuffer.remaining()).also { passwordByteBuffer.get(it) }
            val derived = ByteArray(keyLengthBytes)
            try {
                val mac = Mac.getInstance("HmacSHA256")
                mac.init(SecretKeySpec(passwordBytes, "HmacSHA256"))
                val hashLen = mac.macLength
                val blockCount = (keyLengthBytes + hashLen - 1) / hashLen
                val blockIndex = ByteArray(4)
                var offset = 0
                for (block in 1..blockCount) {
                    blockIndex[0] = (block ushr 24).toByte()
                    blockIndex[1] = (block ushr 16).toByte()
                    blockIndex[2] = (block ushr 8).toByte()
                    blockIndex[3] = block.toByte()

                    mac.reset()
                    mac.update(salt)
                    mac.update(blockIndex)
                    var u = mac.doFinal()
                    val t = u.copyOf()
                    for (iter in 2..iterations) {
                        mac.reset()
                        u = mac.doFinal(u)
                        for (j in t.indices) {
                            t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
                        }
                    }
                    val toCopy = minOf(hashLen, keyLengthBytes - offset)
                    System.arraycopy(t, 0, derived, offset, toCopy)
                    offset += toCopy
                    Arrays.fill(t, 0.toByte())
                    Arrays.fill(u, 0.toByte())
                }
                return derived
            } finally {
                Arrays.fill(passwordBytes, 0.toByte())
                if (passwordByteBuffer.hasArray()) {
                    Arrays.fill(passwordByteBuffer.array(), 0.toByte())
                }
            }
        }
    }

    /**
     * Writes a complete, checksummed `.truthlensbackup` archive atomically to [outputFile].
     */
    fun createBackup(
        dossiers: List<InvestigationDossier>,
        outputFile: File,
        appVersionName: String = "1.0",
        appVersionCode: Int = 1,
        password: String? = null
    ): BackupManifest {
        outputFile.parentFile?.mkdirs()
        val tempFile = File(outputFile.parentFile, "${outputFile.name}.tmp")
        return try {
            val manifest = FileOutputStream(tempFile).use { fos ->
                createBackupToStream(
                    dossiers = dossiers,
                    outputStream = fos,
                    appVersionName = appVersionName,
                    appVersionCode = appVersionCode,
                    password = password
                )
            }
            if (outputFile.exists()) {
                outputFile.delete()
            }
            if (!tempFile.renameTo(outputFile)) {
                tempFile.copyTo(outputFile, overwrite = true)
                tempFile.delete()
            }
            manifest
        } catch (e: Exception) {
            tempFile.delete()
            throw e
        }
    }

    /**
     * Streams a `.truthlensbackup` archive directly into any [OutputStream] (e.g., Android SAF document URI).
     */
    fun createBackupToStream(
        dossiers: List<InvestigationDossier>,
        outputStream: OutputStream,
        appVersionName: String = "1.0",
        appVersionCode: Int = 1,
        password: String? = null
    ): BackupManifest {
        val sortedDossiers = dossiers.sortedBy { it.id }
        val useEncryption = !password.isNullOrEmpty()
        val secureRandom = SecureRandom()

        var saltBytes: ByteArray? = null
        var aesKey: SecretKeySpec? = null

        if (useEncryption) {
            saltBytes = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
            aesKey = deriveHardenedSha256AesKey(
                password = password!!,
                salt = saltBytes,
                iterations = HARDENED_KDF_ITERATIONS
            )
        }

        val entryChecksums = linkedMapOf<String, String>()
        val entryIvsBase64 = linkedMapOf<String, String>()
        val preparedEntries = mutableListOf<Pair<String, ByteArray>>()
        val uniqueTags = sortedDossiers.flatMap { it.tags }.map { it.trim() }.filter { it.isNotEmpty() }.toSet()

        sortedDossiers.forEach { dossier ->
            val jsonBytes = handoffService.exportToJson(dossier).toByteArray(Charsets.UTF_8)
            val sha256 = computeSha256Hex(jsonBytes)
            val entryName = if (useEncryption) {
                "$DOSSIERS_PREFIX${dossier.id}.json.enc"
            } else {
                "$DOSSIERS_PREFIX${dossier.id}.json"
            }
            entryChecksums[entryName] = sha256
            val storedPayload = if (useEncryption && aesKey != null) {
                val (iv, encryptedPayload) = encryptAesGcmWithIv(jsonBytes, aesKey, secureRandom)
                entryIvsBase64[entryName] = encodeBase64(iv)
                encryptedPayload
            } else {
                jsonBytes
            }
            preparedEntries.add(entryName to storedPayload)
        }

        val archiveDigestInput = entryChecksums.entries
            .sortedBy { it.key }
            .joinToString("\n") { "${it.key}:${it.value}" }
            .toByteArray(Charsets.UTF_8)
        val archiveSha256 = computeSha256Hex(archiveDigestInput)

        val manifest = BackupManifest(
            backupId = UUID.randomUUID().toString(),
            backupSchemaVersion = CURRENT_BACKUP_SCHEMA_VERSION,
            appVersionName = appVersionName,
            appVersionCode = appVersionCode,
            createdAtEpochMs = System.currentTimeMillis(),
            dossierCount = sortedDossiers.size,
            uniqueTagCount = uniqueTags.size,
            archiveSha256 = archiveSha256,
            entryChecksums = entryChecksums,
            isEncrypted = useEncryption,
            kdfVersion = if (useEncryption) CURRENT_KDF_VERSION else 0,
            kdfAlgorithm = if (useEncryption) KDF_ALGORITHM_PBKDF2_HMAC_SHA256 else null,
            kdfIterations = if (useEncryption) HARDENED_KDF_ITERATIONS else 0,
            kdfMemoryCostKb = if (useEncryption) 0 else null,
            kdfParallelism = if (useEncryption) 1 else null,
            kdfSaltBase64 = saltBytes?.let { encodeBase64(it) },
            cipherAlgorithm = if (useEncryption) CURRENT_CIPHER_ALGORITHM else null,
            gcmIvLengthBytes = GCM_IV_BYTES,
            gcmTagBits = GCM_TAG_BITS,
            entryIvsBase64 = entryIvsBase64
        )

        val manifestBytes = serializeManifest(manifest).toByteArray(Charsets.UTF_8)

        ZipOutputStream(outputStream).use { zos ->
            zos.putNextEntry(ZipEntry(MANIFEST_ENTRY))
            zos.write(manifestBytes)
            zos.closeEntry()

            preparedEntries.forEach { (entryName, payload) ->
                zos.putNextEntry(ZipEntry(entryName))
                zos.write(payload)
                zos.closeEntry()
            }
            zos.finish()
        }

        return manifest
    }

    /**
     * Validates a `.truthlensbackup` file without mutating the Notebook.
     */
    fun inspectBackupFile(
        backupFile: File,
        existingDossierIds: Set<String> = emptySet(),
        password: String? = null
    ): BackupInspectionResult {
        if (!backupFile.exists() || !backupFile.isFile) {
            return BackupInspectionResult.Invalid(
                userMessage = "The selected backup file could not be found.",
                errorCode = BackupErrorCode.IO_FAILURE
            )
        }
        if (backupFile.length() == 0L) {
            return BackupInspectionResult.Invalid(
                userMessage = "The selected backup file is empty (0 bytes) and cannot be restored.",
                errorCode = BackupErrorCode.EMPTY_ARCHIVE
            )
        }
        if (backupFile.length() > MAX_ARCHIVE_BYTES) {
            return BackupInspectionResult.Invalid(
                userMessage = "The backup file exceeds the maximum supported archive size (100 MB).",
                errorCode = BackupErrorCode.TOO_LARGE
            )
        }
        return try {
            backupFile.inputStream().use { fis ->
                inspectBackupStream(fis, existingDossierIds, password)
            }
        } catch (_: Exception) {
            BackupInspectionResult.Invalid(
                userMessage = "Unable to read the backup file. Check that it is accessible and undamaged.",
                errorCode = BackupErrorCode.IO_FAILURE
            )
        }
    }

    /**
     * Validates a `.truthlensbackup` stream completely in memory before restoration.
     * Detects malformed ZIPs, truncated streams, missing manifests, unsupported versions,
     * tampered/corrupted SHA-256 checksums, wrong encryption passwords, and invalid dossiers.
     */
    fun inspectBackupStream(
        inputStream: InputStream,
        existingDossierIds: Set<String> = emptySet(),
        password: String? = null
    ): BackupInspectionResult {
        val rawArchiveBytes = try {
            readBoundedBytes(inputStream, MAX_ARCHIVE_BYTES.toInt())
                ?: return BackupInspectionResult.Invalid(
                    userMessage = "The backup archive exceeds the maximum supported size (100 MB).",
                    errorCode = BackupErrorCode.TOO_LARGE
                )
        } catch (_: Exception) {
            return BackupInspectionResult.Invalid(
                userMessage = "Unable to read the backup archive.",
                errorCode = BackupErrorCode.IO_FAILURE
            )
        }

        if (rawArchiveBytes.isEmpty()) {
            return BackupInspectionResult.Invalid(
                userMessage = "The selected backup archive is empty.",
                errorCode = BackupErrorCode.EMPTY_ARCHIVE
            )
        }

        // Verify ZIP local file header signature ("PK") to distinguish corrupted/random bytes early
        if (rawArchiveBytes.size < 4 || rawArchiveBytes[0] != 0x50.toByte() || rawArchiveBytes[1] != 0x4B.toByte()) {
            return BackupInspectionResult.Invalid(
                userMessage = "The selected file is not a valid Truth Lens backup archive.",
                errorCode = BackupErrorCode.MALFORMED_ARCHIVE
            )
        }

        val entries = linkedMapOf<String, ByteArray>()
        var totalDecompressed = 0L
        var sawAtLeastOneEntry = false

        try {
            ZipInputStream(ByteArrayInputStream(rawArchiveBytes)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    sawAtLeastOneEntry = true
                    if (entry.isDirectory) {
                        zis.closeEntry()
                        continue
                    }
                    val name = entry.name
                    if (name.contains("..") || name.startsWith("/") || name.startsWith("\\")) {
                        return BackupInspectionResult.Invalid(
                            userMessage = "Backup rejected due to unsafe archive entry path.",
                            errorCode = BackupErrorCode.MALFORMED_ARCHIVE
                        )
                    }
                    val entryBytes = readBoundedBytes(zis, MAX_ENTRY_BYTES)
                        ?: return BackupInspectionResult.Invalid(
                            userMessage = "An entry inside the backup archive exceeds the maximum allowed size (10 MB).",
                            errorCode = BackupErrorCode.TOO_LARGE
                        )
                    totalDecompressed += entryBytes.size
                    if (totalDecompressed > MAX_TOTAL_DECOMPRESSED_BYTES) {
                        return BackupInspectionResult.Invalid(
                            userMessage = "Decompressed backup size exceeds the safe limit (150 MB).",
                            errorCode = BackupErrorCode.TOO_LARGE
                        )
                    }
                    entries[name] = entryBytes
                    zis.closeEntry()
                }
            }
        } catch (_: EOFException) {
            return BackupInspectionResult.Invalid(
                userMessage = "The backup archive appears truncated or incomplete and cannot be restored.",
                errorCode = BackupErrorCode.MALFORMED_ARCHIVE
            )
        } catch (_: ZipException) {
            return BackupInspectionResult.Invalid(
                userMessage = "The backup archive is damaged or malformed and cannot be opened.",
                errorCode = BackupErrorCode.MALFORMED_ARCHIVE
            )
        } catch (_: Exception) {
            return BackupInspectionResult.Invalid(
                userMessage = "Unable to unpack the backup archive. The file may be truncated or corrupted.",
                errorCode = BackupErrorCode.MALFORMED_ARCHIVE
            )
        }

        // Also validate ZIP end-of-central-directory marker (0x50 0x4B 0x05 0x06) to catch truncated tails
        if (!sawAtLeastOneEntry || !hasValidZipCentralDirectoryEnd(rawArchiveBytes)) {
            return BackupInspectionResult.Invalid(
                userMessage = "The backup archive is incomplete or missing its closing directory record.",
                errorCode = BackupErrorCode.MALFORMED_ARCHIVE
            )
        }

        val manifestBytes = entries[MANIFEST_ENTRY]
            ?: return BackupInspectionResult.Invalid(
                userMessage = "Backup manifest is missing. This archive cannot be verified.",
                errorCode = BackupErrorCode.MISSING_MANIFEST
            )

        val manifest = parseManifest(manifestBytes.toString(Charsets.UTF_8))
            ?: return BackupInspectionResult.Invalid(
                userMessage = "Backup manifest is malformed or unreadable.",
                errorCode = BackupErrorCode.MALFORMED_ARCHIVE
            )

        if (!manifest.backupSchemaVersion.startsWith("1.")) {
            return BackupInspectionResult.Invalid(
                userMessage = "Unsupported backup schema version '${manifest.backupSchemaVersion}'. Please update TRUTH LENS™ to restore this archive.",
                errorCode = BackupErrorCode.UNSUPPORTED_SCHEMA
            )
        }

        val dossierEntries = entries.filterKeys { it.startsWith(DOSSIERS_PREFIX) }
        if (dossierEntries.size != manifest.dossierCount) {
            return BackupInspectionResult.Invalid(
                userMessage = "Backup entry count mismatch: manifest records ${manifest.dossierCount} investigation(s), but archive contains ${dossierEntries.size}.",
                errorCode = BackupErrorCode.CHECKSUM_MISMATCH
            )
        }

        // Verify exact set of expected checksum entries exist
        if (manifest.entryChecksums.keys != dossierEntries.keys) {
            return BackupInspectionResult.Invalid(
                userMessage = "Backup file list does not match manifest integrity records.",
                errorCode = BackupErrorCode.CHECKSUM_MISMATCH
            )
        }

        // Handle password-protected encryption metadata & structural validation
        var decryptionKey: SecretKeySpec? = null
        if (manifest.isEncrypted) {
            if (manifest.kdfVersion < LEGACY_KDF_VERSION || manifest.kdfVersion > CURRENT_KDF_VERSION) {
                return BackupInspectionResult.Invalid(
                    userMessage = "Unsupported encryption KDF version '${manifest.kdfVersion}'. Please update TRUTH LENS™.",
                    errorCode = BackupErrorCode.UNSUPPORTED_KDF
                )
            }

            val requestedAlgorithm = manifest.kdfAlgorithm
            val isSupportedAlgo = when (manifest.kdfVersion) {
                LEGACY_KDF_VERSION -> requestedAlgorithm == KDF_ALGORITHM_PBKDF2_HMAC_SHA256 ||
                    requestedAlgorithm == LEGACY_KDF_ALGORITHM_PBKDF2_HMAC_SHA1
                else -> requestedAlgorithm == KDF_ALGORITHM_PBKDF2_HMAC_SHA256
            }
            if (!isSupportedAlgo) {
                return BackupInspectionResult.Invalid(
                    userMessage = "Unsupported encryption key derivation algorithm '${requestedAlgorithm ?: "missing"}'.",
                    errorCode = BackupErrorCode.UNSUPPORTED_KDF
                )
            }

            if (manifest.kdfVersion >= CURRENT_KDF_VERSION && manifest.kdfIterations < MIN_ACCEPTABLE_V2_KDF_ITERATIONS) {
                return BackupInspectionResult.Invalid(
                    userMessage = "Unsupported KDF iteration count (${manifest.kdfIterations}).",
                    errorCode = BackupErrorCode.UNSUPPORTED_KDF
                )
            }

            if (manifest.kdfVersion >= CURRENT_KDF_VERSION && manifest.cipherAlgorithm != CURRENT_CIPHER_ALGORITHM) {
                return BackupInspectionResult.Invalid(
                    userMessage = "Unsupported backup cipher '${manifest.cipherAlgorithm ?: "missing"}'.",
                    errorCode = BackupErrorCode.UNSUPPORTED_KDF
                )
            }
            if (manifest.cipherAlgorithm != null && manifest.cipherAlgorithm != CURRENT_CIPHER_ALGORITHM) {
                return BackupInspectionResult.Invalid(
                    userMessage = "Unsupported backup cipher '${manifest.cipherAlgorithm}'.",
                    errorCode = BackupErrorCode.UNSUPPORTED_KDF
                )
            }
            if (manifest.gcmIvLengthBytes != GCM_IV_BYTES || manifest.gcmTagBits != GCM_TAG_BITS) {
                return BackupInspectionResult.Invalid(
                    userMessage = "Unsupported AES-GCM parameters (IV=${manifest.gcmIvLengthBytes}B, tag=${manifest.gcmTagBits}b).",
                    errorCode = BackupErrorCode.UNSUPPORTED_KDF
                )
            }

            val saltBase64 = manifest.kdfSaltBase64
            val salt = saltBase64?.takeIf { it.isNotBlank() }?.let { decodeBase64(it) }
            if (salt == null || salt.size < SALT_BYTES) {
                return BackupInspectionResult.Invalid(
                    userMessage = "Encrypted backup is missing a valid key-derivation salt.",
                    errorCode = BackupErrorCode.MISSING_SALT
                )
            }

            val minCipherPayloadBytes = GCM_IV_BYTES + (GCM_TAG_BITS / 8)
            val seenIvs = mutableSetOf<String>()
            for ((entryName, rawPayload) in dossierEntries.entries.sortedBy { it.key }) {
                if (rawPayload.size <= minCipherPayloadBytes) {
                    return BackupInspectionResult.Invalid(
                        userMessage = "Encrypted entry '$entryName' is missing its initialization vector (nonce) or authentication tag.",
                        errorCode = BackupErrorCode.MISSING_NONCE
                    )
                }
                if (manifest.kdfVersion >= CURRENT_KDF_VERSION) {
                    val expectedIvB64 = manifest.entryIvsBase64[entryName]
                    val expectedIv = expectedIvB64?.takeIf { it.isNotBlank() }?.let { decodeBase64(it) }
                    if (expectedIv == null || expectedIv.size != GCM_IV_BYTES) {
                        return BackupInspectionResult.Invalid(
                            userMessage = "Encrypted backup manifest is missing a valid nonce for '$entryName'.",
                            errorCode = BackupErrorCode.MISSING_NONCE
                        )
                    }
                    val canonicalIvKey = encodeBase64(expectedIv)
                    if (!seenIvs.add(canonicalIvKey)) {
                        return BackupInspectionResult.Invalid(
                            userMessage = "Encrypted archive reuses an AES-GCM nonce and was rejected for security.",
                            errorCode = BackupErrorCode.CORRUPTED_ENTRY
                        )
                    }
                    val payloadIv = rawPayload.copyOfRange(0, GCM_IV_BYTES)
                    if (!payloadIv.contentEquals(expectedIv)) {
                        return BackupInspectionResult.Invalid(
                            userMessage = "Encrypted entry '$entryName' nonce does not match manifest metadata.",
                            errorCode = BackupErrorCode.CORRUPTED_ENTRY
                        )
                    }
                }
            }

            if (password.isNullOrEmpty()) {
                return BackupInspectionResult.PasswordRequired(manifest = manifest, isIncorrectAttempt = false)
            }

            val iterations = manifest.kdfIterations.takeIf { it > 0 } ?: LEGACY_KDF_ITERATIONS
            decryptionKey = when {
                manifest.kdfVersion == LEGACY_KDF_VERSION &&
                    requestedAlgorithm == LEGACY_KDF_ALGORITHM_PBKDF2_HMAC_SHA1 ->
                    deriveLegacyV1Sha1AesKey(password = password, salt = salt, iterations = iterations)
                else ->
                    deriveHardenedSha256AesKey(password = password, salt = salt, iterations = iterations)
            }
        }

        val parsedDossiers = mutableListOf<InvestigationDossier>()
        val seenIdsInArchive = mutableSetOf<String>()
        val warnings = mutableListOf<String>()
        val verifiedChecksums = linkedMapOf<String, String>()

        for ((entryName, rawPayload) in dossierEntries.entries.sortedBy { it.key }) {
            val plaintextBytes = if (manifest.isEncrypted && decryptionKey != null) {
                try {
                    decryptAesGcm(rawPayload, decryptionKey)
                } catch (_: AEADBadTagException) {
                    return BackupInspectionResult.PasswordRequired(manifest = manifest, isIncorrectAttempt = true)
                } catch (_: Exception) {
                    return BackupInspectionResult.Invalid(
                        userMessage = "Failed to decrypt entry '$entryName'. The backup may be corrupted or damaged.",
                        errorCode = BackupErrorCode.CORRUPTED_ENTRY
                    )
                }
            } else {
                rawPayload
            }

            val actualSha256 = computeSha256Hex(plaintextBytes)
            val expectedSha256 = manifest.entryChecksums[entryName]
            if (expectedSha256 == null || !actualSha256.equals(expectedSha256, ignoreCase = true)) {
                return BackupInspectionResult.Invalid(
                    userMessage = "Integrity verification failed for '$entryName'. The backup may be corrupted or altered.",
                    errorCode = BackupErrorCode.CHECKSUM_MISMATCH
                )
            }
            verifiedChecksums[entryName] = actualSha256

            val jsonText = plaintextBytes.toString(Charsets.UTF_8)
            when (val parseRes = handoffService.importFromJsonDetailed(jsonText)) {
                is DossierJsonParseResult.Failure -> {
                    return BackupInspectionResult.Invalid(
                        userMessage = "Corrupted investigation in backup ($entryName): ${parseRes.userMessage}",
                        errorCode = BackupErrorCode.CORRUPTED_ENTRY
                    )
                }
                is DossierJsonParseResult.Success -> {
                    val dossier = parseRes.dossier
                    val validation = handoffService.validateDossier(dossier)
                    if (!validation.isValid) {
                        return BackupInspectionResult.Invalid(
                            userMessage = "Investigation '${dossier.effectiveTitle}' failed validation: ${validation.issues.joinToString("; ")}",
                            errorCode = BackupErrorCode.CORRUPTED_ENTRY
                        )
                    }
                    if (!seenIdsInArchive.add(dossier.id)) {
                        return BackupInspectionResult.Invalid(
                            userMessage = "Backup contains duplicate internal identifier '${dossier.id}'. Restore aborted to prevent conflict.",
                            errorCode = BackupErrorCode.CORRUPTED_ENTRY
                        )
                    }
                    parsedDossiers.add(dossier)
                }
            }
        }

        // Verify archive-level SHA-256 checksum
        val expectedArchiveInput = verifiedChecksums.entries
            .sortedBy { it.key }
            .joinToString("\n") { "${it.key}:${it.value}" }
            .toByteArray(Charsets.UTF_8)
        val computedArchiveSha = computeSha256Hex(expectedArchiveInput)
        if (!computedArchiveSha.equals(manifest.archiveSha256, ignoreCase = true)) {
            return BackupInspectionResult.Invalid(
                userMessage = "Archive-level SHA-256 checksum verification failed. Restore aborted to protect your Notebook.",
                errorCode = BackupErrorCode.CHECKSUM_MISMATCH
            )
        }

        val duplicateIds = parsedDossiers.map { it.id }.filter { existingDossierIds.contains(it) }
        val newDossierCount = parsedDossiers.size - duplicateIds.size
        if (parsedDossiers.isEmpty()) {
            warnings.add("This verified backup archive contains 0 investigations.")
        }
        if (duplicateIds.isNotEmpty()) {
            warnings.add("${duplicateIds.size} investigation(s) share IDs with items already in your Berean Notebook.")
        }

        return BackupInspectionResult.Valid(
            manifest = manifest,
            dossiers = parsedDossiers,
            duplicateIds = duplicateIds,
            newDossierCount = newDossierCount,
            warnings = warnings
        )
    }

    fun computeSha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun serializeManifest(manifest: BackupManifest): String {
        val root = JSONObject().apply {
            put("backupId", manifest.backupId)
            put("backupSchemaVersion", manifest.backupSchemaVersion)
            put("appVersionName", manifest.appVersionName)
            put("appVersionCode", manifest.appVersionCode)
            put("createdAtEpochMs", manifest.createdAtEpochMs)
            put("dossierCount", manifest.dossierCount)
            put("uniqueTagCount", manifest.uniqueTagCount)
            put("archiveSha256", manifest.archiveSha256)
            put("isEncrypted", manifest.isEncrypted)
            if (manifest.kdfVersion > 0) put("kdfVersion", manifest.kdfVersion)
            if (manifest.kdfAlgorithm != null) put("kdfAlgorithm", manifest.kdfAlgorithm)
            if (manifest.kdfIterations > 0) put("kdfIterations", manifest.kdfIterations)
            if (manifest.kdfMemoryCostKb != null) put("kdfMemoryCostKb", manifest.kdfMemoryCostKb)
            if (manifest.kdfParallelism != null) put("kdfParallelism", manifest.kdfParallelism)
            if (manifest.kdfSaltBase64 != null) put("kdfSaltBase64", manifest.kdfSaltBase64)
            if (manifest.cipherAlgorithm != null) put("cipherAlgorithm", manifest.cipherAlgorithm)
            if (manifest.isEncrypted) {
                put("gcmIvLengthBytes", manifest.gcmIvLengthBytes)
                put("gcmTagBits", manifest.gcmTagBits)
                val ivsObj = JSONObject()
                manifest.entryIvsBase64.forEach { (k, v) -> ivsObj.put(k, v) }
                put("entryIvsBase64", ivsObj)
            }
            put("epistemicIntegrityNotice", manifest.epistemicIntegrityNotice)

            val checksObj = JSONObject()
            manifest.entryChecksums.forEach { (k, v) -> checksObj.put(k, v) }
            put("entryChecksums", checksObj)
        }
        return root.toString(2)
    }

    private fun parseManifest(jsonString: String): BackupManifest? {
        return try {
            val root = JSONObject(jsonString)
            if (!root.has("backupId") || !root.has("backupSchemaVersion") || !root.has("archiveSha256")) {
                return null
            }
            val checksObj = root.optJSONObject("entryChecksums") ?: return null
            val checksums = linkedMapOf<String, String>()
            val keys = checksObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                checksums[key] = checksObj.getString(key)
            }
            val isEncrypted = root.optBoolean("isEncrypted", false)
            val parsedKdfVersion = if (root.has("kdfVersion")) {
                root.optInt("kdfVersion", 0)
            } else if (isEncrypted) {
                LEGACY_KDF_VERSION
            } else {
                0
            }
            val entryIvs = linkedMapOf<String, String>()
            root.optJSONObject("entryIvsBase64")?.let { ivsObj ->
                val ivKeys = ivsObj.keys()
                while (ivKeys.hasNext()) {
                    val key = ivKeys.next()
                    entryIvs[key] = ivsObj.getString(key)
                }
            }
            BackupManifest(
                backupId = root.getString("backupId"),
                backupSchemaVersion = root.getString("backupSchemaVersion"),
                appVersionName = root.optString("appVersionName", "1.0"),
                appVersionCode = root.optInt("appVersionCode", 1),
                createdAtEpochMs = root.optLong("createdAtEpochMs", 0L),
                dossierCount = root.getInt("dossierCount"),
                uniqueTagCount = root.optInt("uniqueTagCount", 0),
                archiveSha256 = root.getString("archiveSha256"),
                entryChecksums = checksums,
                isEncrypted = isEncrypted,
                kdfVersion = parsedKdfVersion,
                kdfAlgorithm = root.optString("kdfAlgorithm").ifBlank { null },
                kdfIterations = root.optInt("kdfIterations", 0),
                kdfMemoryCostKb = if (root.has("kdfMemoryCostKb")) root.optInt("kdfMemoryCostKb") else null,
                kdfParallelism = if (root.has("kdfParallelism")) root.optInt("kdfParallelism") else null,
                kdfSaltBase64 = root.optString("kdfSaltBase64").ifBlank { null },
                cipherAlgorithm = root.optString("cipherAlgorithm").ifBlank { null },
                gcmIvLengthBytes = root.optInt("gcmIvLengthBytes", GCM_IV_BYTES),
                gcmTagBits = root.optInt("gcmTagBits", GCM_TAG_BITS),
                entryIvsBase64 = entryIvs,
                epistemicIntegrityNotice = root.optString("epistemicIntegrityNotice", "")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun readBoundedBytes(stream: InputStream, maxBytes: Int): ByteArray? {
        val baos = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            baos.write(buffer, 0, read)
        }
        return baos.toByteArray()
    }

    private fun hasValidZipCentralDirectoryEnd(bytes: ByteArray): Boolean {
        // Scan backwards in the last 66 KB (max ZIP comment size + EOCD header) for PK\x05\x06
        val minIndex = maxOf(0, bytes.size - 65_560)
        for (i in (bytes.size - 22) downTo minIndex) {
            if (bytes[i] == 0x50.toByte() &&
                bytes[i + 1] == 0x4B.toByte() &&
                bytes[i + 2] == 0x05.toByte() &&
                bytes[i + 3] == 0x06.toByte()
            ) {
                return true
            }
        }
        return false
    }

    private fun deriveHardenedSha256AesKey(
        password: String,
        salt: ByteArray,
        iterations: Int
    ): SecretKeySpec {
        val passwordChars = password.toCharArray()
        var derivedBytes: ByteArray? = null
        try {
            derivedBytes = try {
                val factory = SecretKeyFactory.getInstance(KDF_ALGORITHM_PBKDF2_HMAC_SHA256)
                val spec = PBEKeySpec(passwordChars, salt, iterations, 256)
                try {
                    factory.generateSecret(spec).encoded
                } finally {
                    spec.clearPassword()
                }
            } catch (_: NoSuchAlgorithmException) {
                // API 24-25 fallback using RFC 2898 PBKDF2-HMAC-SHA256 over Mac("HmacSHA256")
                // so newly created backups never downgrade to PBKDF2WithHmacSHA1.
                derivePbkdf2HmacSha256ViaMac(passwordChars, salt, iterations, 32)
            }
            return SecretKeySpec(derivedBytes, "AES")
        } finally {
            Arrays.fill(passwordChars, '\u0000')
            derivedBytes?.let { Arrays.fill(it, 0.toByte()) }
        }
    }

    /**
     * Isolated legacy decryption path strictly for Phase 13 v1 archives that recorded
     * PBKDF2WithHmacSHA1 on API 24-25. Never used for new archive creation.
     */
    private fun deriveLegacyV1Sha1AesKey(
        password: String,
        salt: ByteArray,
        iterations: Int
    ): SecretKeySpec {
        val passwordChars = password.toCharArray()
        var derivedBytes: ByteArray? = null
        val spec = PBEKeySpec(passwordChars, salt, iterations, 256)
        return try {
            val factory = SecretKeyFactory.getInstance(LEGACY_KDF_ALGORITHM_PBKDF2_HMAC_SHA1)
            derivedBytes = factory.generateSecret(spec).encoded
            SecretKeySpec(derivedBytes, "AES")
        } finally {
            spec.clearPassword()
            Arrays.fill(passwordChars, '\u0000')
            derivedBytes?.let { Arrays.fill(it, 0.toByte()) }
        }
    }

    private fun encryptAesGcmWithIv(
        plaintext: ByteArray,
        key: SecretKeySpec,
        random: SecureRandom
    ): Pair<ByteArray, ByteArray> {
        val iv = ByteArray(GCM_IV_BYTES).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance(CURRENT_CIPHER_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)
        val combined = ByteArray(iv.size + ciphertext.size).apply {
            System.arraycopy(iv, 0, this, 0, iv.size)
            System.arraycopy(ciphertext, 0, this, iv.size, ciphertext.size)
        }
        return iv to combined
    }

    private fun decryptAesGcm(ivAndCiphertext: ByteArray, key: SecretKeySpec): ByteArray {
        require(ivAndCiphertext.size > GCM_IV_BYTES) { "Invalid encrypted payload length" }
        val iv = ivAndCiphertext.copyOfRange(0, GCM_IV_BYTES)
        val ciphertext = ivAndCiphertext.copyOfRange(GCM_IV_BYTES, ivAndCiphertext.size)
        val cipher = Cipher.getInstance(CURRENT_CIPHER_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun encodeBase64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun decodeBase64(value: String): ByteArray? = try {
        Base64.decode(value, Base64.DEFAULT)
    } catch (_: Exception) {
        null
    }
}
