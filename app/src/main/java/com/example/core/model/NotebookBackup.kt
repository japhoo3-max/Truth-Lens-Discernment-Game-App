package com.example.core.model

/**
 * Phase 13: Complete Berean Notebook Backup & Restore Domain Models
 *
 * Designed for deterministic offline integrity verification and safe,
 * transactional archive restoration without risking silent data loss.
 */

const val TRUTH_LENS_BACKUP_EXTENSION = ".truthlensbackup"
const val CURRENT_BACKUP_SCHEMA_VERSION = "1.0.0"
const val LEGACY_KDF_VERSION = 1
const val CURRENT_KDF_VERSION = 2
const val LEGACY_KDF_ITERATIONS = 65_536
const val HARDENED_KDF_ITERATIONS = 310_000
const val KDF_ALGORITHM_PBKDF2_HMAC_SHA256 = "PBKDF2WithHmacSHA256"
const val LEGACY_KDF_ALGORITHM_PBKDF2_HMAC_SHA1 = "PBKDF2WithHmacSHA1"
const val CURRENT_CIPHER_ALGORITHM = "AES/GCM/NoPadding"
const val BACKUP_GCM_IV_LENGTH_BYTES = 12
const val BACKUP_GCM_TAG_BITS = 128
const val BACKUP_SALT_BYTES = 16

data class BackupManifest(
    val backupId: String,
    val backupSchemaVersion: String = CURRENT_BACKUP_SCHEMA_VERSION,
    val appVersionName: String = "1.0",
    val appVersionCode: Int = 1,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val dossierCount: Int = 0,
    val uniqueTagCount: Int = 0,
    val archiveSha256: String = "",
    val entryChecksums: Map<String, String> = emptyMap(),
    val isEncrypted: Boolean = false,
    val kdfVersion: Int = 0,
    val kdfAlgorithm: String? = null,
    val kdfIterations: Int = 0,
    val kdfMemoryCostKb: Int? = null,
    val kdfParallelism: Int? = null,
    val kdfSaltBase64: String? = null,
    val cipherAlgorithm: String? = null,
    val gcmIvLengthBytes: Int = BACKUP_GCM_IV_LENGTH_BYTES,
    val gcmTagBits: Int = BACKUP_GCM_TAG_BITS,
    val entryIvsBase64: Map<String, String> = emptyMap(),
    val epistemicIntegrityNotice: String =
        "Integrity Verification Notice: Matching SHA-256 checksums verify that archived file bytes " +
            "have not been altered or corrupted since backup creation. Integrity verification does NOT " +
            "authenticate the historical, linguistic, or theological truth of user-recorded content."
)

enum class BackupErrorCode {
    EMPTY_ARCHIVE,
    MALFORMED_ARCHIVE,
    MISSING_MANIFEST,
    UNSUPPORTED_SCHEMA,
    UNSUPPORTED_KDF,
    MISSING_SALT,
    MISSING_NONCE,
    CHECKSUM_MISMATCH,
    CORRUPTED_ENTRY,
    WRONG_PASSWORD,
    TOO_LARGE,
    IO_FAILURE
}

sealed class BackupInspectionResult {
    data class Valid(
        val manifest: BackupManifest,
        val dossiers: List<InvestigationDossier>,
        val duplicateIds: List<String>,
        val newDossierCount: Int,
        val warnings: List<String> = emptyList()
    ) : BackupInspectionResult()

    data class PasswordRequired(
        val manifest: BackupManifest,
        val isIncorrectAttempt: Boolean = false
    ) : BackupInspectionResult()

    data class Invalid(
        val userMessage: String,
        val errorCode: BackupErrorCode
    ) : BackupInspectionResult()
}

enum class RestoreMode(val label: String, val description: String) {
    MERGE_KEEP_EXISTING(
        label = "Merge Safely into Existing Notebook",
        description = "Adds investigations from the backup while protecting your current Notebook against silent overwrite."
    ),
    REPLACE_ALL(
        label = "Replace Entire Notebook",
        description = "Replaces all current investigations with the validated contents of this backup after explicit confirmation."
    )
}

enum class MergeDuplicateStrategy(val label: String) {
    SKIP_EXISTING("Keep my existing investigations when IDs match"),
    IMPORT_AS_NEW_COPY("Keep existing AND import matching IDs as new copies")
}

sealed class BackupRestoreResult {
    data class Success(
        val restoredCount: Int,
        val skippedDuplicatesCount: Int,
        val mergedNewCopiesCount: Int,
        val backupId: String,
        val mode: RestoreMode
    ) : BackupRestoreResult()

    data class Failure(
        val userMessage: String,
        val wasRollbackPerformed: Boolean
    ) : BackupRestoreResult()
}
