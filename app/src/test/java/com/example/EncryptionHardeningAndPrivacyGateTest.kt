package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.BereanNotebookRepository
import com.example.core.data.InvestigationHandoffService
import com.example.core.data.InvestigationHandoffServiceImpl
import com.example.core.data.NotebookBackupService
import com.example.core.data.TruthLensRepository
import com.example.core.model.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.SecureRandom
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Phase 13.1: Privacy Architecture, Cryptographic Hardening & Release Gate Test Suite.
 *
 * Verifies:
 * 1. Correct password restoration (hardened v2 KDF)
 * 2. Incorrect password rejection
 * 3. Modified ciphertext rejection (AES-GCM tag verification failure)
 * 4. Modified authentication-tag rejection
 * 5. Missing/short salt rejection (MISSING_SALT)
 * 6. Missing nonce/IV, truncated payload & nonce reuse rejection (MISSING_NONCE / CORRUPTED_ENTRY)
 * 7. Unsupported KDF version, algorithm, iteration count & cipher rejection (UNSUPPORTED_KDF)
 * 8. Legacy v1 encrypted archive restoration (SHA-256 & SHA-1 at 65,536 iters) without downgrading new backups
 * 9. RFC 2898 Mac("HmacSHA256") fallback bit-for-bit equivalence to JCA PBKDF2WithHmacSHA256
 * 10. Full KDF & cipher parameter preservation in manifest.json
 * 11. Backup integrity verification & epistemic boundary notice
 * 12. Duplicate dossier handling after decryption (SKIP_EXISTING & IMPORT_AS_NEW_COPY)
 * 13. Interrupted encrypted restore rollback
 * 14. No plaintext dossier leakage inside encrypted entries or manifest
 * 15. No password/key leakage & OS Auto Backup opt-out verification
 * 16. Real measured KDF iteration timing benchmarks (65,536 vs 310,000 vs 600,000)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EncryptionHardeningAndPrivacyGateTest {

    private lateinit var context: Context
    private lateinit var handoffService: InvestigationHandoffService
    private lateinit var gameRepository: TruthLensRepository
    private lateinit var notebookRepository: BereanNotebookRepository
    private lateinit var backupService: NotebookBackupService
    private lateinit var tempBackupDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        cleanStorageDirs()
        context.getSharedPreferences("truth_lens_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        handoffService = InvestigationHandoffServiceImpl()
        gameRepository = TruthLensRepository(context)
        notebookRepository = BereanNotebookRepository(context, handoffService, gameRepository)
        backupService = NotebookBackupService(handoffService)
        tempBackupDir = File(context.cacheDir, "phase13_1_backups").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }
    }

    private fun cleanStorageDirs() {
        listOf("berean_notebook_dossiers", "backup_staging", "backup_rollback", "research_exports", "backups").forEach { dir ->
            val target = File(context.filesDir, dir)
            if (target.exists()) target.deleteRecursively()
        }
    }

    private fun rewriteZipEntries(
        source: File,
        dest: File,
        transformManifest: ((JSONObject) -> Unit)? = null,
        transformEntry: ((String, ByteArray) -> ByteArray)? = null
    ) {
        ZipFile(source).use { zip ->
            ZipOutputStream(dest.outputStream()).use { zos ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val raw = zip.getInputStream(entry).readBytes()
                    val outBytes = when {
                        entry.name == "manifest.json" && transformManifest != null -> {
                            val obj = JSONObject(String(raw, Charsets.UTF_8))
                            transformManifest(obj)
                            obj.toString(2).toByteArray(Charsets.UTF_8)
                        }
                        transformEntry != null -> transformEntry(entry.name, raw)
                        else -> raw
                    }
                    zos.putNextEntry(ZipEntry(entry.name))
                    zos.write(outBytes)
                    zos.closeEntry()
                }
            }
        }
    }

    // 1. Correct password restoration (Hardened v2)
    @Test
    fun test01_correctPasswordRestorationHardenedV2() {
        val d1 = notebookRepository.createNewInvestigation(
            title = "Hardened V2 Restoration",
            claimText = "Confidential proposition under hardened v2 AES-GCM.",
            tags = listOf("CANON", "HARDENED")
        )
        val archive = File(tempBackupDir, "v2_ok$TRUTH_LENS_BACKUP_EXTENSION")
        val manifest = notebookRepository.createBackup(archive, password = "Berean-V2-Passphrase!")

        assertEquals(CURRENT_KDF_VERSION, manifest.kdfVersion)
        assertEquals(KDF_ALGORITHM_PBKDF2_HMAC_SHA256, manifest.kdfAlgorithm)
        assertEquals(HARDENED_KDF_ITERATIONS, manifest.kdfIterations)

        cleanStorageDirs()
        val freshRepo = BereanNotebookRepository(context, handoffService, gameRepository)
        val inspection = freshRepo.inspectBackupFile(archive, password = "Berean-V2-Passphrase!")
        assertTrue("Valid password must yield Valid inspection", inspection is BackupInspectionResult.Valid)

        val restored = freshRepo.restoreFromBackup(inspection as BackupInspectionResult.Valid, RestoreMode.REPLACE_ALL)
        assertTrue(restored is BackupRestoreResult.Success)
        assertEquals(d1.originalClaimText, freshRepo.getDossier(d1.id)?.originalClaimText)
    }

    // 2. Incorrect password rejection
    @Test
    fun test02_incorrectPasswordRejection() {
        notebookRepository.createNewInvestigation("Wrong Pass Study", "Sensitive note alpha")
        val archive = File(tempBackupDir, "v2_wrong_pass$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(archive, password = "Correct-Password-123")

        val noPass = notebookRepository.inspectBackupFile(archive, password = null)
        assertTrue(noPass is BackupInspectionResult.PasswordRequired)
        assertFalse((noPass as BackupInspectionResult.PasswordRequired).isIncorrectAttempt)

        val wrongPass = notebookRepository.inspectBackupFile(archive, password = "Wrong-Password-999")
        assertTrue(wrongPass is BackupInspectionResult.PasswordRequired)
        assertTrue((wrongPass as BackupInspectionResult.PasswordRequired).isIncorrectAttempt)
    }

    // 3. Modified ciphertext rejection
    @Test
    fun test03_modifiedCiphertextRejection() {
        val d = notebookRepository.createNewInvestigation("Cipher Tamper", "Original untouched claim")
        val archive = File(tempBackupDir, "v2_orig$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(archive, password = "Cipher-Pass-2026")

        val tampered = File(tempBackupDir, "v2_tampered_ct$TRUTH_LENS_BACKUP_EXTENSION")
        val targetEntry = "dossiers/${d.id}.json.enc"
        rewriteZipEntries(archive, tampered, transformEntry = { name, bytes ->
            if (name == targetEntry) {
                val copy = bytes.copyOf()
                // Flip a byte inside the ciphertext body (after 12B IV, well before final 16B GCM tag)
                copy[BACKUP_GCM_IV_LENGTH_BYTES + 4] = (copy[BACKUP_GCM_IV_LENGTH_BYTES + 4].toInt() xor 0x55).toByte()
                copy
            } else bytes
        })

        val res = notebookRepository.inspectBackupFile(tampered, password = "Cipher-Pass-2026")
        assertFalse("Modified ciphertext must NEVER validate", res is BackupInspectionResult.Valid)
        assertTrue(
            "AEAD tag failure must reject ciphertext modification",
            res is BackupInspectionResult.PasswordRequired && res.isIncorrectAttempt
        )
    }

    // 4. Modified authentication-tag rejection
    @Test
    fun test04_modifiedAuthenticationTagRejection() {
        val d = notebookRepository.createNewInvestigation("Tag Tamper", "Original tag claim")
        val archive = File(tempBackupDir, "v2_orig_tag$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(archive, password = "Tag-Pass-2026")

        val tampered = File(tempBackupDir, "v2_tampered_tag$TRUTH_LENS_BACKUP_EXTENSION")
        val targetEntry = "dossiers/${d.id}.json.enc"
        rewriteZipEntries(archive, tampered, transformEntry = { name, bytes ->
            if (name == targetEntry) {
                val copy = bytes.copyOf()
                // Flip last byte (inside 16-byte AES-GCM authentication tag)
                copy[copy.lastIndex] = (copy[copy.lastIndex].toInt() xor 0x01).toByte()
                copy
            } else bytes
        })

        val res = notebookRepository.inspectBackupFile(tampered, password = "Tag-Pass-2026")
        assertFalse("Modified GCM tag must NEVER validate", res is BackupInspectionResult.Valid)
        assertTrue(res is BackupInspectionResult.PasswordRequired && res.isIncorrectAttempt)
    }

    // 5. Missing or too-short salt rejection
    @Test
    fun test05_missingAndShortSaltRejection() {
        notebookRepository.createNewInvestigation("Salt Check", "Claim requiring salt")
        val archive = File(tempBackupDir, "v2_salt$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(archive, password = "Salt-Pass-2026")

        val missingSaltZip = File(tempBackupDir, "no_salt$TRUTH_LENS_BACKUP_EXTENSION")
        rewriteZipEntries(archive, missingSaltZip, transformManifest = { obj ->
            obj.remove("kdfSaltBase64")
        })
        val resMissing = notebookRepository.inspectBackupFile(missingSaltZip, password = "Salt-Pass-2026")
        assertTrue(resMissing is BackupInspectionResult.Invalid)
        assertEquals(BackupErrorCode.MISSING_SALT, (resMissing as BackupInspectionResult.Invalid).errorCode)

        val shortSaltZip = File(tempBackupDir, "short_salt$TRUTH_LENS_BACKUP_EXTENSION")
        rewriteZipEntries(archive, shortSaltZip, transformManifest = { obj ->
            obj.put("kdfSaltBase64", Base64.encodeToString(ByteArray(4) { 1 }, Base64.NO_WRAP))
        })
        val resShort = notebookRepository.inspectBackupFile(shortSaltZip, password = "Salt-Pass-2026")
        assertTrue(resShort is BackupInspectionResult.Invalid)
        assertEquals(BackupErrorCode.MISSING_SALT, (resShort as BackupInspectionResult.Invalid).errorCode)
    }

    // 6. Missing nonce / truncated payload / nonce reuse rejection
    @Test
    fun test06_missingNonceAndNonceReuseRejection() {
        val d1 = notebookRepository.createNewInvestigation("Nonce Check 1", "Claim One")
        val d2 = notebookRepository.createNewInvestigation("Nonce Check 2", "Claim Two")
        val archive = File(tempBackupDir, "v2_nonce$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(archive, password = "Nonce-Pass-2026")

        // A. Missing entryIvsBase64 entry in manifest
        val missingIvManifest = File(tempBackupDir, "missing_iv_meta$TRUTH_LENS_BACKUP_EXTENSION")
        rewriteZipEntries(archive, missingIvManifest, transformManifest = { obj ->
            obj.getJSONObject("entryIvsBase64").remove("dossiers/${d1.id}.json.enc")
        })
        val resMissingMeta = notebookRepository.inspectBackupFile(missingIvManifest, password = "Nonce-Pass-2026")
        assertEquals(BackupErrorCode.MISSING_NONCE, (resMissingMeta as BackupInspectionResult.Invalid).errorCode)

        // B. Truncated encrypted entry (<= 28 bytes = missing IV or tag)
        val truncatedPayload = File(tempBackupDir, "short_payload$TRUTH_LENS_BACKUP_EXTENSION")
        rewriteZipEntries(archive, truncatedPayload, transformEntry = { name, bytes ->
            if (name == "dossiers/${d1.id}.json.enc") ByteArray(16) { 0x22 } else bytes
        })
        val resShortPayload = notebookRepository.inspectBackupFile(truncatedPayload, password = "Nonce-Pass-2026")
        assertEquals(BackupErrorCode.MISSING_NONCE, (resShortPayload as BackupInspectionResult.Invalid).errorCode)

        // C. Duplicate nonce/IV across entries in manifest
        val reusedNonce = File(tempBackupDir, "reused_iv$TRUTH_LENS_BACKUP_EXTENSION")
        rewriteZipEntries(archive, reusedNonce, transformManifest = { obj ->
            val ivs = obj.getJSONObject("entryIvsBase64")
            val firstIv = ivs.getString("dossiers/${d1.id}.json.enc")
            ivs.put("dossiers/${d2.id}.json.enc", firstIv)
        })
        val resReused = notebookRepository.inspectBackupFile(reusedNonce, password = "Nonce-Pass-2026")
        assertEquals(BackupErrorCode.CORRUPTED_ENTRY, (resReused as BackupInspectionResult.Invalid).errorCode)
    }

    // 7. Unsupported KDF version, algorithm, iterations & cipher rejection
    @Test
    fun test07_unsupportedKdfAndCipherRejection() {
        notebookRepository.createNewInvestigation("KDF Check", "Claim for KDF gate")
        val archive = File(tempBackupDir, "v2_kdf_base$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(archive, password = "Kdf-Pass-2026")

        // A. Future KDF version
        val futureKdf = File(tempBackupDir, "kdf_v99$TRUTH_LENS_BACKUP_EXTENSION")
        rewriteZipEntries(archive, futureKdf, transformManifest = { it.put("kdfVersion", 99) })
        assertEquals(
            BackupErrorCode.UNSUPPORTED_KDF,
            (notebookRepository.inspectBackupFile(futureKdf, "Kdf-Pass-2026") as BackupInspectionResult.Invalid).errorCode
        )

        // B. Unknown KDF algorithm
        val unknownAlgo = File(tempBackupDir, "kdf_unknown$TRUTH_LENS_BACKUP_EXTENSION")
        rewriteZipEntries(archive, unknownAlgo, transformManifest = { it.put("kdfAlgorithm", "CustomScrypt99") })
        assertEquals(
            BackupErrorCode.UNSUPPORTED_KDF,
            (notebookRepository.inspectBackupFile(unknownAlgo, "Kdf-Pass-2026") as BackupInspectionResult.Invalid).errorCode
        )

        // C. Weak KDF iterations on v2
        val weakIters = File(tempBackupDir, "kdf_weak_iters$TRUTH_LENS_BACKUP_EXTENSION")
        rewriteZipEntries(archive, weakIters, transformManifest = { it.put("kdfIterations", 500) })
        assertEquals(
            BackupErrorCode.UNSUPPORTED_KDF,
            (notebookRepository.inspectBackupFile(weakIters, "Kdf-Pass-2026") as BackupInspectionResult.Invalid).errorCode
        )

        // D. Attempted downgrade of v2 archive to SHA-1
        val downgradeSha1 = File(tempBackupDir, "kdf_v2_sha1$TRUTH_LENS_BACKUP_EXTENSION")
        rewriteZipEntries(archive, downgradeSha1, transformManifest = { it.put("kdfAlgorithm", "PBKDF2WithHmacSHA1") })
        assertEquals(
            BackupErrorCode.UNSUPPORTED_KDF,
            (notebookRepository.inspectBackupFile(downgradeSha1, "Kdf-Pass-2026") as BackupInspectionResult.Invalid).errorCode
        )

        // E. Unsupported cipher
        val badCipher = File(tempBackupDir, "bad_cipher$TRUTH_LENS_BACKUP_EXTENSION")
        rewriteZipEntries(archive, badCipher, transformManifest = { it.put("cipherAlgorithm", "AES/ECB/PKCS5Padding") })
        assertEquals(
            BackupErrorCode.UNSUPPORTED_KDF,
            (notebookRepository.inspectBackupFile(badCipher, "Kdf-Pass-2026") as BackupInspectionResult.Invalid).errorCode
        )
    }

    // 8. Legacy Phase 13 v1 encrypted archive restoration (both SHA-256 & isolated SHA-1) without downgrading new backups
    @Test
    fun test08_legacyV1EncryptedArchiveRestoration() {
        val legacyPassword = "Legacy-V1-Password"
        val dossierId = UUID.randomUUID().toString()
        val dossier = InvestigationDossier(
            id = dossierId,
            title = "Legacy V1 Study",
            originalClaimText = "Restored seamlessly from Phase 13 v1 archive."
        )
        val jsonBytes = handoffService.exportToJson(dossier).toByteArray(Charsets.UTF_8)
        val entryName = "dossiers/$dossierId.json.enc"
        val entrySha = backupService.computeSha256Hex(jsonBytes)
        val archiveSha = backupService.computeSha256Hex("$entryName:$entrySha".toByteArray(Charsets.UTF_8))

        // Build both v1 SHA-256 and v1 SHA-1 archives mimicking Phase 13 output (no kdfVersion field)
        listOf(KDF_ALGORITHM_PBKDF2_HMAC_SHA256, LEGACY_KDF_ALGORITHM_PBKDF2_HMAC_SHA1).forEach { legacyAlgo ->
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val keyBytes = SecretKeyFactory.getInstance(legacyAlgo)
                .generateSecret(PBEKeySpec(legacyPassword.toCharArray(), salt, LEGACY_KDF_ITERATIONS, 256))
                .encoded
            val keySpec = SecretKeySpec(keyBytes, "AES")
            val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(jsonBytes)
            val payload = iv + encrypted

            val legacyManifest = JSONObject().apply {
                put("backupId", "legacy-v1-$legacyAlgo")
                put("backupSchemaVersion", "1.0.0")
                put("dossierCount", 1)
                put("archiveSha256", archiveSha)
                put("isEncrypted", true)
                put("kdfAlgorithm", legacyAlgo)
                put("kdfIterations", LEGACY_KDF_ITERATIONS)
                put("kdfSaltBase64", Base64.encodeToString(salt, Base64.NO_WRAP))
                put("entryChecksums", JSONObject().apply { put(entryName, entrySha) })
            }.toString(2).toByteArray(Charsets.UTF_8)

            val legacyFile = File(tempBackupDir, "legacy_${legacyAlgo}$TRUTH_LENS_BACKUP_EXTENSION")
            ZipOutputStream(legacyFile.outputStream()).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(legacyManifest)
                zos.closeEntry()
                zos.putNextEntry(ZipEntry(entryName))
                zos.write(payload)
                zos.closeEntry()
            }
            val originalBytesSnapshot = legacyFile.readBytes()

            cleanStorageDirs()
            val freshRepo = BereanNotebookRepository(context, handoffService, gameRepository)
            val inspection = freshRepo.inspectBackupFile(legacyFile, password = legacyPassword)
            assertTrue("Legacy v1 ($legacyAlgo) must inspect as Valid", inspection is BackupInspectionResult.Valid)
            val valid = inspection as BackupInspectionResult.Valid
            assertEquals(LEGACY_KDF_VERSION, valid.manifest.kdfVersion)
            assertEquals(legacyAlgo, valid.manifest.kdfAlgorithm)

            val restoreRes = freshRepo.restoreFromBackup(valid, RestoreMode.REPLACE_ALL)
            assertTrue(restoreRes is BackupRestoreResult.Success)
            assertEquals(dossier.originalClaimText, freshRepo.getDossier(dossierId)?.originalClaimText)

            // Confirm original legacy archive file was NOT silently rewritten
            assertArrayEquals(originalBytesSnapshot, legacyFile.readBytes())
        }
    }

    // 9. RFC 2898 Mac("HmacSHA256") fallback equivalence to JCA PBKDF2WithHmacSHA256
    @Test
    fun test09_rfc2898MacFallbackBitExactEquivalence() {
        val salt = ByteArray(16) { idx -> (idx * 13 + 7).toByte() }
        val passwords = listOf(
            "Simple-Ascii-Pass-2026",
            "Πνεῦμα-Berean-Word-🔑!"
        )
        passwords.forEach { pwd ->
            val chars = pwd.toCharArray()
            val jcaKey = SecretKeyFactory.getInstance(KDF_ALGORITHM_PBKDF2_HMAC_SHA256)
                .generateSecret(PBEKeySpec(chars, salt, 10_000, 256))
                .encoded
            val macKey = NotebookBackupService.derivePbkdf2HmacSha256ViaMac(
                passwordChars = pwd.toCharArray(),
                salt = salt,
                iterations = 10_000,
                keyLengthBytes = 32
            )
            assertArrayEquals("RFC 2898 Mac fallback must match JCA PBKDF2WithHmacSHA256 bit-for-bit", jcaKey, macKey)
        }
    }

    // 10. Full KDF & cipher parameter preservation in manifest.json
    @Test
    fun test10_fullKdfAndCipherParameterPreservation() {
        val d1 = notebookRepository.createNewInvestigation("Meta Study 1", "Claim 1")
        val d2 = notebookRepository.createNewInvestigation("Meta Study 2", "Claim 2")
        val archive = File(tempBackupDir, "v2_full_meta$TRUTH_LENS_BACKUP_EXTENSION")
        val manifest = notebookRepository.createBackup(archive, password = "Metadata-Pass-2026")

        assertEquals(2, manifest.kdfVersion)
        assertEquals("PBKDF2WithHmacSHA256", manifest.kdfAlgorithm)
        assertEquals(310_000, manifest.kdfIterations)
        assertEquals(0, manifest.kdfMemoryCostKb)
        assertEquals(1, manifest.kdfParallelism)
        assertEquals("AES/GCM/NoPadding", manifest.cipherAlgorithm)
        assertEquals(12, manifest.gcmIvLengthBytes)
        assertEquals(128, manifest.gcmTagBits)
        assertEquals(2, manifest.entryIvsBase64.size)

        ZipFile(archive).use { zip ->
            val rawManifest = zip.getInputStream(zip.getEntry("manifest.json")).bufferedReader().readText()
            val json = JSONObject(rawManifest)
            assertEquals(2, json.getInt("kdfVersion"))
            assertEquals("PBKDF2WithHmacSHA256", json.getString("kdfAlgorithm"))
            assertEquals(310_000, json.getInt("kdfIterations"))
            assertEquals(0, json.getInt("kdfMemoryCostKb"))
            assertEquals(1, json.getInt("kdfParallelism"))
            assertEquals("AES/GCM/NoPadding", json.getString("cipherAlgorithm"))
            assertEquals(12, json.getInt("gcmIvLengthBytes"))
            assertEquals(128, json.getInt("gcmTagBits"))

            val ivsJson = json.getJSONObject("entryIvsBase64")
            val iv1 = ivsJson.getString("dossiers/${d1.id}.json.enc")
            val iv2 = ivsJson.getString("dossiers/${d2.id}.json.enc")
            assertNotEquals("Each encrypted dossier must receive a fresh unique nonce/IV", iv1, iv2)
            assertEquals(12, Base64.decode(iv1, Base64.DEFAULT).size)
            assertEquals(12, Base64.decode(iv2, Base64.DEFAULT).size)
        }
    }

    // 11. Backup integrity verification & epistemic boundary notice
    @Test
    fun test11_backupIntegrityAndEpistemicBoundaryNotice() {
        val d = notebookRepository.createNewInvestigation("Integrity Gate", "Claim for SHA-256 check")
        val archive = File(tempBackupDir, "integrity_gate$TRUTH_LENS_BACKUP_EXTENSION")
        val manifest = notebookRepository.createBackup(archive, password = "Integrity-Pass-2026")

        assertTrue(manifest.epistemicIntegrityNotice.contains("does NOT authenticate", ignoreCase = true))

        val tamperedManifest = File(tempBackupDir, "bad_archive_sha$TRUTH_LENS_BACKUP_EXTENSION")
        rewriteZipEntries(archive, tamperedManifest, transformManifest = { obj ->
            obj.put("archiveSha256", "0".repeat(64))
        })
        val res = notebookRepository.inspectBackupFile(tamperedManifest, password = "Integrity-Pass-2026")
        assertEquals(BackupErrorCode.CHECKSUM_MISMATCH, (res as BackupInspectionResult.Invalid).errorCode)
        assertNotNull(d.id)
    }

    // 12. Duplicate dossier handling after decryption
    @Test
    fun test12_duplicateDossierHandlingAfterDecryption() {
        val shared = notebookRepository.createNewInvestigation("Local Original", "Shared claim")
        val archive = File(tempBackupDir, "dup_enc$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(archive, password = "Dup-Pass-2026")

        notebookRepository.renameDossier(shared.id, "Locally Modified Title")

        val inspSkip = notebookRepository.inspectBackupFile(archive, password = "Dup-Pass-2026") as BackupInspectionResult.Valid
        val skipRes = notebookRepository.restoreFromBackup(
            inspSkip,
            RestoreMode.MERGE_KEEP_EXISTING,
            MergeDuplicateStrategy.SKIP_EXISTING
        ) as BackupRestoreResult.Success
        assertEquals(1, skipRes.skippedDuplicatesCount)
        assertEquals("Locally Modified Title", notebookRepository.getDossier(shared.id)?.effectiveTitle)

        val inspCopy = notebookRepository.inspectBackupFile(archive, password = "Dup-Pass-2026") as BackupInspectionResult.Valid
        val copyRes = notebookRepository.restoreFromBackup(
            inspCopy,
            RestoreMode.MERGE_KEEP_EXISTING,
            MergeDuplicateStrategy.IMPORT_AS_NEW_COPY
        ) as BackupRestoreResult.Success
        assertEquals(1, copyRes.mergedNewCopiesCount)
        assertEquals(2, notebookRepository.getAllSummaries().size)
    }

    // 13. Interrupted encrypted restore rollback
    @Test
    fun test13_interruptedEncryptedRestoreRollback() {
        val existing = notebookRepository.createNewInvestigation("Existing Intact Study", "Must not be lost")

        val incomingArchive = File(tempBackupDir, "enc_rollback$TRUTH_LENS_BACKUP_EXTENSION")
        val incoming = (1..3).map { idx ->
            InvestigationDossier(id = "enc-in-$idx", title = "Encrypted Incoming $idx", originalClaimText = "Incoming $idx")
        }
        backupService.createBackup(incoming, incomingArchive, password = "Rollback-Pass-2026")

        val validated = notebookRepository.inspectBackupFile(incomingArchive, password = "Rollback-Pass-2026") as BackupInspectionResult.Valid
        val failed = notebookRepository.restoreFromBackup(
            validated = validated,
            mode = RestoreMode.REPLACE_ALL,
            simulateFailureAfterCount = 1
        )
        assertTrue(failed is BackupRestoreResult.Failure)
        assertTrue((failed as BackupRestoreResult.Failure).wasRollbackPerformed)
        assertEquals(1, notebookRepository.getAllSummaries().size)
        assertNotNull(notebookRepository.getDossier(existing.id))
        assertNull(notebookRepository.getDossier("enc-in-1"))
    }

    // 14. No plaintext dossier leakage in encrypted archive or manifest
    @Test
    fun test14_noPlaintextDossierLeakageInEncryptedArchiveOrManifest() {
        val secretTitle = "SECRET_TITLE_XYZ_991"
        val secretClaim = "SECRET_CLAIM_ALPHA_772"
        val secretNotes = "SECRET_PRIVATE_NOTES_553"
        val secretTag = "SECRET_TAG_334"
        notebookRepository.createNewInvestigation(secretTitle, secretClaim, tags = listOf(secretTag)).let { created ->
            notebookRepository.saveDossier(created.copy(userNotes = secretNotes), origin = "TEST")
        }

        val archive = File(tempBackupDir, "zero_leak$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(archive, password = "Zero-Leak-Pass-2026")

        val archiveBytes = archive.readBytes()
        val rawArchiveString = String(archiveBytes, Charsets.ISO_8859_1)
        assertFalse(rawArchiveString.contains(secretTitle))
        assertFalse(rawArchiveString.contains(secretClaim))
        assertFalse(rawArchiveString.contains(secretNotes))
        assertFalse(rawArchiveString.contains(secretTag))

        ZipFile(archive).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                val text = String(zip.getInputStream(entry).readBytes(), Charsets.UTF_8)
                assertFalse("Leak in ${entry.name}", text.contains(secretTitle))
                assertFalse("Leak in ${entry.name}", text.contains(secretClaim))
                assertFalse("Leak in ${entry.name}", text.contains(secretNotes))
                assertFalse("Leak in ${entry.name}", text.contains(secretTag))
            }
        }
    }

    // 15. No password/key leakage & OS Auto Backup opt-out verification
    @Test
    fun test15_noPasswordLeakageAndPrivacyManifestAudit() {
        val secretPass = "Ultra-Secret-Passphrase-8811"
        notebookRepository.createNewInvestigation("Privacy Gate Study", "Private claim")
        val archive = File(tempBackupDir, "pwd_leak_audit$TRUTH_LENS_BACKUP_EXTENSION")
        val manifest = notebookRepository.createBackup(archive, password = secretPass)

        assertFalse(manifest.toString().contains(secretPass))
        val wrong = notebookRepository.inspectBackupFile(archive, password = "wrong-$secretPass")
        assertFalse(wrong.toString().contains(secretPass))
        val valid = notebookRepository.inspectBackupFile(archive, password = secretPass)
        assertFalse(valid.toString().contains(secretPass))

        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val pkgInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_PROVIDERS or PackageManager.GET_PERMISSIONS)
        val flags = pkgInfo.applicationInfo?.flags ?: 0
        assertEquals(0, flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
        val nonInternalPerms = (pkgInfo.requestedPermissions?.toList() ?: emptyList())
            .filterNot { it == "${context.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" }
        assertTrue("Unexpected permissions found: $nonInternalPerms", nonInternalPerms.isEmpty())
    }

    // 16. Measured KDF iteration timing benchmark (65,536 vs 310,000 vs 600,000)
    @Test
    fun test16_measuredKdfIterationBenchmarks() {
        val salt = ByteArray(16) { it.toByte() }
        val passwordChars = "Benchmark-Passphrase-2026!".toCharArray()
        val iterationLevels = listOf(65_536, 310_000, 600_000)

        iterationLevels.forEach { iters ->
            val tJcaStart = System.nanoTime()
            val jcaKey = SecretKeyFactory.getInstance(KDF_ALGORITHM_PBKDF2_HMAC_SHA256)
                .generateSecret(PBEKeySpec(passwordChars, salt, iters, 256))
                .encoded
            val jcaMs = (System.nanoTime() - tJcaStart) / 1_000_000L

            val tMacStart = System.nanoTime()
            val macKey = NotebookBackupService.derivePbkdf2HmacSha256ViaMac(
                passwordChars = passwordChars,
                salt = salt,
                iterations = iters,
                keyLengthBytes = 32
            )
            val macMs = (System.nanoTime() - tMacStart) / 1_000_000L

            assertArrayEquals(jcaKey, macKey)
            println("PHASE13_1_KDF_BENCHMARK: iterations=$iters jca_ms=$jcaMs mac_fallback_ms=$macMs")
        }
    }
}
