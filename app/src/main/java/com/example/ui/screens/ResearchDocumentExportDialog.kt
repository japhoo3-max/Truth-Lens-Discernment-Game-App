package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.example.core.model.InvestigationDossier
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ExportDocumentType(val label: String, val description: String) {
    FULL_INVESTIGATION("Full Investigation Dossier", "Complete multi-section research dossier with claims, evidence, frameworks, scripture, and audit history."),
    COMPETING_INTERPRETATIONS("Competing Interpretations Matrix", "Comparative analysis document contrasting traditions, explanatory scope, steelman summaries, and calibrated verdict.")
}

enum class ExportFormat(val label: String, val extension: String) {
    MARKDOWN("Markdown (.md)", ".md"),
    PDF("Native Android PDF (.pdf)", ".pdf")
}

@Composable
fun ResearchDocumentExportDialog(
    dossier: InvestigationDossier,
    onDismiss: () -> Unit,
    onGenerateMarkdown: (isComparison: Boolean) -> String?,
    onGeneratePdf: (context: Context, isComparison: Boolean, outputFile: File) -> File?,
    onPreviewMarkdown: (title: String, markdown: String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var selectedDocType by remember { mutableStateOf(ExportDocumentType.FULL_INVESTIGATION) }
    var selectedFormat by remember { mutableStateOf(ExportFormat.MARKDOWN) }
    var isGenerating by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .testTag("export_document_dialog"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, ApertureCyan)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = AmberIllumination,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "GENERATE RESEARCH REPORT",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                letterSpacing = 1.sp
                            ),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = dossier.effectiveTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = ApertureCyan
                        )
                    }
                }

                // Epistemic Integrity Notice
                Surface(
                    color = LensCardElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = AmberIllumination,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Research Integrity Guarantee: Exported documents maintain all epistemic caveats (PROVISIONAL, UNVERIFIED, NOT YET EXAMINED). No claims are presented as authenticated dogmatic facts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                // 1. Report Type Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "1. SELECT REPORT TYPE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        letterSpacing = 1.sp
                    )
                    ExportDocumentType.entries.forEach { type ->
                        val isSelected = selectedDocType == type
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedDocType = type },
                            color = if (isSelected) ApertureCyan.copy(alpha = 0.15f) else LensCardElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) ApertureCyan else LensBorder
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedDocType = type },
                                        colors = RadioButtonDefaults.colors(selectedColor = ApertureCyan)
                                    )
                                    Text(
                                        text = type.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) ApertureCyan else TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = type.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(start = 32.dp)
                                )
                            }
                        }
                    }
                }

                // 2. Format Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "2. SELECT OUTPUT FORMAT",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        letterSpacing = 1.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExportFormat.entries.forEach { format ->
                            val isSelected = selectedFormat == format
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedFormat = format },
                                color = if (isSelected) AmberIllumination.copy(alpha = 0.15f) else LensCardElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) AmberIllumination else LensBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (format == ExportFormat.PDF) Icons.Default.PictureAsPdf else Icons.Default.Code,
                                        contentDescription = null,
                                        tint = if (isSelected) AmberIllumination else TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = format.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) AmberIllumination else TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        border = BorderStroke(1.dp, LensBorder)
                    ) {
                        Text("CANCEL")
                    }

                    // Preview Button (Markdown)
                    Button(
                        onClick = {
                            val isComp = selectedDocType == ExportDocumentType.COMPETING_INTERPRETATIONS
                            val md = onGenerateMarkdown(isComp) ?: ""
                            onPreviewMarkdown(
                                if (isComp) "Comparative Report: ${dossier.effectiveTitle}" else dossier.effectiveTitle,
                                md
                            )
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("preview_export_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ApertureCyan.copy(alpha = 0.2f),
                            contentColor = ApertureCyan
                        ),
                        border = BorderStroke(1.dp, ApertureCyan)
                    ) {
                        Text("PREVIEW")
                    }

                    // Export / Share Button
                    Button(
                        onClick = {
                            isGenerating = true
                            val isComp = selectedDocType == ExportDocumentType.COMPETING_INTERPRETATIONS
                            if (selectedFormat == ExportFormat.MARKDOWN) {
                                val md = onGenerateMarkdown(isComp) ?: ""
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Truth Lens Report", md))
                                Toast.makeText(context, "Markdown copied to clipboard!", Toast.LENGTH_SHORT).show()
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, md)
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TITLE, "${dossier.effectiveTitle}.md")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Research Report"))
                                isGenerating = false
                                onDismiss()
                            } else {
                                coroutineScope.launch {
                                    try {
                                        val safeName = dossier.effectiveTitle
                                            .replace(Regex("[^a-zA-Z0-9_]"), "_")
                                            .trim('_')
                                            .ifEmpty { "investigation" }
                                            .take(30)
                                        val prefix = if (isComp) "Comparison_" else "Dossier_"
                                        val exportDir = File(context.filesDir, "research_exports").apply { mkdirs() }
                                        val pdfFile = File(exportDir, "$prefix$safeName.pdf")
                                        val generated = withContext(Dispatchers.IO) {
                                            onGeneratePdf(context, isComp, pdfFile)
                                        }
                                        if (generated != null && generated.exists()) {
                                            Toast.makeText(
                                                context,
                                                "PDF saved: ${generated.name} (${generated.length()} bytes)",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            try {
                                                val uri = FileProvider.getUriForFile(
                                                    context,
                                                    "${context.packageName}.fileprovider",
                                                    generated
                                                )
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "application/pdf"
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    putExtra(Intent.EXTRA_SUBJECT, generated.nameWithoutExtension)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(
                                                    Intent.createChooser(shareIntent, "Share PDF Research Report")
                                                )
                                            } catch (_: Exception) {
                                                // FileProvider / chooser may be unavailable in non-activity test contexts
                                            }
                                            onDismiss()
                                        } else {
                                            Toast.makeText(context, "PDF generation failed.", Toast.LENGTH_SHORT).show()
                                        }
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Export error: ${e.message}", Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isGenerating = false
                                    }
                                }
                            }
                        },
                        enabled = !isGenerating,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("execute_export_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberIllumination,
                            contentColor = MidnightNavy
                        )
                    ) {
                        Text("EXPORT", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
