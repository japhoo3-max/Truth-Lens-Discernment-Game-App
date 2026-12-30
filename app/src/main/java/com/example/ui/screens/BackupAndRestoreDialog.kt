package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.example.core.model.*
import com.example.ui.theme.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

private enum class BackupDialogTab(val label: String) {
    CREATE("CREATE BACKUP"),
    RESTORE("RESTORE BACKUP")
}

@Composable
fun BackupAndRestoreDialog(
    totalDossierCount: Int,
    uniqueTagCount: Int,
    isOperationInProgress: Boolean,
    inspectionResult: BackupInspectionResult?,
    statusMessage: String?,
    errorMessage: String?,
    onCreateBackupToUri: (uri: Uri, password: String?) -> Unit,
    onCreateBackupShareFile: (password: String?, onReady: (File) -> Unit) -> Unit,
    onInspectBackupFromUri: (uri: Uri, password: String?) -> Unit,
    onRetryPassword: (password: String) -> Unit,
    onExecuteRestore: (mode: RestoreMode, duplicateStrategy: MergeDuplicateStrategy) -> Unit,
    onCancelRestorePreview: () -> Unit,
    onClearMessages: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(BackupDialogTab.CREATE) }

    // Create backup options
    var useEncryption by remember { mutableStateOf(false) }
    var backupPassword by remember { mutableStateOf("") }
    var backupPasswordConfirm by remember { mutableStateOf("") }
    var passwordMismatchError by remember { mutableStateOf<String?>(null) }

    // Restore options
    var unlockPassword by remember { mutableStateOf("") }
    var selectedRestoreMode by remember { mutableStateOf(RestoreMode.MERGE_KEEP_EXISTING) }
    var selectedDuplicateStrategy by remember { mutableStateOf(MergeDuplicateStrategy.SKIP_EXISTING) }
    var replaceConfirmed by remember { mutableStateOf(false) }

    val fileDateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val displayDateFormat = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }

    val createSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            val pwd = if (useEncryption) backupPassword else null
            backupPassword = ""
            backupPasswordConfirm = ""
            onCreateBackupToUri(uri, pwd)
        }
    }

    val openSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            unlockPassword = ""
            replaceConfirmed = false
            selectedRestoreMode = RestoreMode.MERGE_KEEP_EXISTING
            onInspectBackupFromUri(uri, null)
        }
    }

    fun validateCreatePassword(): Boolean {
        if (!useEncryption) {
            passwordMismatchError = null
            return true
        }
        if (backupPassword.length < 6) {
            passwordMismatchError = "Use at least 6 characters for backup encryption."
            return false
        }
        if (backupPassword != backupPasswordConfirm) {
            passwordMismatchError = "Passwords do not match."
            return false
        }
        passwordMismatchError = null
        return true
    }

    Dialog(onDismissRequest = { if (!isOperationInProgress) onDismiss() }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .testTag("backup_restore_dialog"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.2.dp, ApertureCyan)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Archive,
                            contentDescription = null,
                            tint = AmberIllumination,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "NOTEBOOK BACKUP & RESTORE",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = FontFamily.Serif,
                                    letterSpacing = 0.8.sp
                                ),
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Offline-First Encrypted Archive ($TRUTH_LENS_BACKUP_EXTENSION)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApertureCyan
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isOperationInProgress,
                        modifier = Modifier.testTag("backup_dialog_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                    }
                }

                // Tab Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackupDialogTab.entries.forEach { tab ->
                        val isSelected = activeTab == tab
                        OutlinedButton(
                            onClick = {
                                activeTab = tab
                                onClearMessages()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_tab_${tab.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isSelected) AmberIllumination else LensBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isSelected) AmberIllumination.copy(alpha = 0.16f) else LensCardElevated,
                                contentColor = if (isSelected) AmberIllumination else TextSecondary
                            )
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isOperationInProgress) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = ApertureCyan,
                        trackColor = LensCardElevated
                    )
                }

                // Status / Error Banners
                if (statusMessage != null) {
                    Surface(
                        color = ApertureCyan.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ApertureCyan)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ApertureCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        color = Color(0xFF7F1D1D).copy(alpha = 0.4f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFEF4444)),
                        modifier = Modifier.testTag("backup_invalid_error_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (activeTab == BackupDialogTab.CREATE) {
                    // Archive Summary
                    Surface(
                        color = LensCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, LensBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "ARCHIVE CONTENTS SUMMARY",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "$totalDossierCount investigation(s) · $uniqueTagCount unique tag(s)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Preserves all claims, evidence sources, scripture contexts, hermeneutical frameworks, comparative assessments, cross-investigation links, and revision history.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    // Integrity vs Truth Boundary Notice
                    Surface(
                        color = LensCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = AmberIllumination, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Each archive embeds SHA-256 checksums to verify byte integrity against corruption. Integrity checks verify file accuracy—not the historical or theological truth of notes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    // Optional Password Encryption
                    Surface(
                        color = LensCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (useEncryption) ApertureCyan else LensBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Protect Backup with Password",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "AES-256-GCM encryption (PBKDF2-HMAC-SHA256, 310,000 iterations).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                Switch(
                                    checked = useEncryption,
                                    onCheckedChange = {
                                        useEncryption = it
                                        passwordMismatchError = null
                                    },
                                    modifier = Modifier.testTag("encrypt_backup_switch")
                                )
                            }

                            if (useEncryption) {
                                Text(
                                    text = "Warning: Passwords are never stored or recoverable. There is no backdoor or universal key. If forgotten, the backup cannot be opened.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberIllumination
                                )
                                OutlinedTextField(
                                    value = backupPassword,
                                    onValueChange = {
                                        backupPassword = it
                                        passwordMismatchError = null
                                    },
                                    label = { Text("Passphrase (min 6 chars)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("backup_password_input")
                                )
                                OutlinedTextField(
                                    value = backupPasswordConfirm,
                                    onValueChange = {
                                        backupPasswordConfirm = it
                                        passwordMismatchError = null
                                    },
                                    label = { Text("Confirm Passphrase") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("backup_password_confirm_input")
                                )
                                if (passwordMismatchError != null) {
                                    Text(
                                        text = passwordMismatchError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFEF4444)
                                    )
                                }
                            }
                        }
                    }

                    // Export Actions
                    Button(
                        onClick = {
                            if (validateCreatePassword()) {
                                val dateStr = fileDateFormat.format(Date())
                                createSafLauncher.launch("truth_lens_notebook_$dateStr$TRUTH_LENS_BACKUP_EXTENSION")
                            }
                        },
                        enabled = !isOperationInProgress,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberIllumination,
                            contentColor = MidnightNavy
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("backup_save_saf_button")
                    ) {
                        Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("SAVE .truthlensbackup TO DEVICE", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            if (validateCreatePassword()) {
                                val pwd = if (useEncryption) backupPassword else null
                                backupPassword = ""
                                backupPasswordConfirm = ""
                                onCreateBackupShareFile(pwd) { file ->
                                    try {
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/octet-stream"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_SUBJECT, file.name)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Berean Notebook Backup"))
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "Saved backup: ${file.name}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        enabled = !isOperationInProgress,
                        border = BorderStroke(1.dp, ApertureCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("backup_share_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = ApertureCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("EXPORT & SHARE BACKUP ARCHIVE", color = ApertureCyan, fontWeight = FontWeight.Bold)
                    }

                    // 5-Point Privacy & Backup Control Disclosure
                    Surface(
                        color = LensCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, LensBorder),
                        modifier = Modifier.testTag("privacy_backup_disclosure_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "PRIVACY & BACKUP DATA BOUNDARIES",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApertureCyan,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "1. App-Private Data: Stored strictly on this device. Android OS Cloud Backup & automatic device transfer are disabled (allowBackup=false).",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "2. .truthlensbackup Archives: Under your control. When password-protected, entries are encrypted with AES-256-GCM (PBKDF2-HMAC-SHA256, 310,000 iterations).",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "3. Exported Markdown / PDF / JSON: Created unencrypted for portability unless you protect them externally.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "4. Shared Files & Clipboard: Once shared via Share Sheet or copied to the clipboard, external apps and OS clipboard history are outside TRUTH LENS™ control.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "5. OS-Managed Cloud Sync: Disabled by privacy policy so private investigations never upload automatically.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                } else {
                    // RESTORE TAB
                    Button(
                        onClick = { openSafLauncher.launch(arrayOf("*/*")) },
                        enabled = !isOperationInProgress,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ApertureCyan,
                            contentColor = MidnightNavy
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("restore_pick_file_button")
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("SELECT .truthlensbackup FILE", fontWeight = FontWeight.Bold)
                    }

                    when (inspectionResult) {
                        is BackupInspectionResult.PasswordRequired -> {
                            Surface(
                                color = LensCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AmberIllumination)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = AmberIllumination)
                                        Text(
                                            text = "Encrypted Backup Detected",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Archive contains ${inspectionResult.manifest.dossierCount} investigation(s). Enter the passphrase used when creating this backup.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    if (inspectionResult.isIncorrectAttempt) {
                                        Text(
                                            text = "Incorrect passphrase or modified/damaged encrypted entry. Verify your passphrase and archive integrity.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFEF4444)
                                        )
                                    }
                                    OutlinedTextField(
                                        value = unlockPassword,
                                        onValueChange = { unlockPassword = it },
                                        label = { Text("Backup Passphrase") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("restore_password_input")
                                    )
                                    Button(
                                        onClick = {
                                            val pwd = unlockPassword
                                            unlockPassword = ""
                                            onRetryPassword(pwd)
                                        },
                                        enabled = unlockPassword.isNotEmpty() && !isOperationInProgress,
                                        colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("restore_unlock_button")
                                    ) {
                                        Text("UNLOCK & VERIFY CHECKSUMS", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        is BackupInspectionResult.Valid -> {
                            val manifest = inspectionResult.manifest
                            Surface(
                                color = LensCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ApertureCyan),
                                modifier = Modifier.testTag("restore_preview_card")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Verified, contentDescription = null, tint = ApertureCyan)
                                        Text(
                                            text = "VERIFIED BACKUP PREVIEW",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ApertureCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Investigations in Archive: ${manifest.dossierCount} (${inspectionResult.newDossierCount} new, ${inspectionResult.duplicateIds.size} matching existing IDs)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Created: ${displayDateFormat.format(Date(manifest.createdAtEpochMs))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "Schema v${manifest.backupSchemaVersion} · App v${manifest.appVersionName} · Unique Tags: ${manifest.uniqueTagCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                    if (manifest.isEncrypted) {
                                        val legacyLabel = if (manifest.kdfVersion <= LEGACY_KDF_VERSION) " (Legacy KDF v1)" else " (Hardened KDF v${manifest.kdfVersion})"
                                        Text(
                                            text = "Protection: ${manifest.cipherAlgorithm ?: CURRENT_CIPHER_ALGORITHM} · ${manifest.kdfAlgorithm ?: KDF_ALGORITHM_PBKDF2_HMAC_SHA256} · ${manifest.kdfIterations} iters$legacyLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ApertureCyan
                                        )
                                    }
                                    Text(
                                        text = "SHA-256 Digest Verified: ${manifest.archiveSha256.take(16)}… (verifies file bytes only; does not authenticate historical or theological claims)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberIllumination
                                    )
                                }
                            }

                            // Restore Mode Choice
                            Text(
                                text = "CHOOSE RESTORE STRATEGY",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                letterSpacing = 0.8.sp
                            )

                            RestoreMode.entries.forEach { mode ->
                                val isSelected = selectedRestoreMode == mode
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedRestoreMode = mode
                                            replaceConfirmed = false
                                        }
                                        .testTag("restore_mode_${mode.name.lowercase()}"),
                                    color = if (isSelected) ApertureCyan.copy(alpha = 0.14f) else LensCardElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (isSelected) ApertureCyan else LensBorder)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = {
                                                    selectedRestoreMode = mode
                                                    replaceConfirmed = false
                                                }
                                            )
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = mode.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            modifier = Modifier.padding(start = 36.dp)
                                        )
                                    }
                                }
                            }

                            if (selectedRestoreMode == RestoreMode.MERGE_KEEP_EXISTING && inspectionResult.duplicateIds.isNotEmpty()) {
                                Surface(
                                    color = LensCardElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, LensBorder)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Matching ID Handling (${inspectionResult.duplicateIds.size} duplicate IDs found):",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberIllumination,
                                            fontWeight = FontWeight.Bold
                                        )
                                        MergeDuplicateStrategy.entries.forEach { strat ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { selectedDuplicateStrategy = strat }
                                            ) {
                                                RadioButton(
                                                    selected = selectedDuplicateStrategy == strat,
                                                    onClick = { selectedDuplicateStrategy = strat }
                                                )
                                                Text(
                                                    text = strat.label,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (selectedRestoreMode == RestoreMode.REPLACE_ALL) {
                                Surface(
                                    color = Color(0xFF7F1D1D).copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0xFFEF4444))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { replaceConfirmed = !replaceConfirmed }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = replaceConfirmed,
                                            onCheckedChange = { replaceConfirmed = it },
                                            modifier = Modifier.testTag("replace_all_confirm_checkbox")
                                        )
                                        Text(
                                            text = "I confirm replacing all current Berean Notebook investigations (campaign progress and XP remain untouched).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onCancelRestorePreview,
                                    enabled = !isOperationInProgress,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("cancel_restore_button"),
                                    border = BorderStroke(1.dp, LensBorder)
                                ) {
                                    Text("CANCEL", color = TextSecondary)
                                }

                                Button(
                                    onClick = { onExecuteRestore(selectedRestoreMode, selectedDuplicateStrategy) },
                                    enabled = !isOperationInProgress &&
                                        (selectedRestoreMode != RestoreMode.REPLACE_ALL || replaceConfirmed),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selectedRestoreMode == RestoreMode.REPLACE_ALL) Color(0xFFD32F2F) else AmberIllumination,
                                        contentColor = if (selectedRestoreMode == RestoreMode.REPLACE_ALL) Color.White else MidnightNavy
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("confirm_restore_button")
                                ) {
                                    Text("RESTORE", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        else -> {
                            Surface(
                                color = LensCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, LensBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "SAFE TRANSACTIONAL RESTORE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ApertureCyan,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Before touching your Notebook, TRUTH LENS™ verifies the archive format, manifest schema, SHA-256 checksums, and duplicate IDs, and lets you choose Merge or Replace.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
