package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.model.*
import com.example.ui.theme.*
import java.util.UUID

/**
 * Phase 11: Hermeneutical Frameworks & Interpretive Method Identification Workspace
 *
 * Implements Section 2 (Framework Model) and Section 3 (Method Operations).
 * Allows recording and evaluating multiple hermeneutical approaches without ranking traditions.
 */
@Composable
fun HermeneuticalFrameworksSection(
    dossier: InvestigationDossier,
    onUpdateFrameworks: (List<HermeneuticalFrameworkItem>) -> Unit,
    onUpdateOperations: (List<InterpretiveOperationRecord>) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddFrameworkDialog by remember { mutableStateOf(false) }
    var editingFramework by remember { mutableStateOf<HermeneuticalFrameworkItem?>(null) }
    var showAddOperationDialog by remember { mutableStateOf(false) }
    var activeSubTab by remember { mutableStateOf(0) } // 0: Frameworks, 1: Interpretive Operations

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(16.dp)
            .testTag("hermeneutical_frameworks_section")
    ) {
        // Section Header
        Text(
            text = "HERMENEUTICAL FRAMEWORKS & METHODS",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = FontFamily.Serif,
                letterSpacing = 1.sp
            ),
            color = ApertureCyan,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Compare interpretive approaches by examining their evidence, methods, assumptions, and limitations—not by counting historical followers.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        // Sub Tab Selector
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeSubTab == 0,
                onClick = { activeSubTab = 0 },
                label = { Text("Interpretive Frameworks (${dossier.hermeneuticalFrameworks.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ApertureBlue.copy(alpha = 0.3f),
                    selectedLabelColor = ApertureCyan
                ),
                border = BorderStroke(1.dp, if (activeSubTab == 0) ApertureCyan else LensBorder),
                modifier = Modifier.testTag("subtab_frameworks")
            )
            FilterChip(
                selected = activeSubTab == 1,
                onClick = { activeSubTab = 1 },
                label = { Text("Method Identification (${dossier.interpretiveOperations.size})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AmberIllumination.copy(alpha = 0.3f),
                    selectedLabelColor = AmberIllumination
                ),
                border = BorderStroke(1.dp, if (activeSubTab == 1) AmberIllumination else LensBorder),
                modifier = Modifier.testTag("subtab_operations")
            )
        }

        if (activeSubTab == 0) {
            // Frameworks List
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECORDED INTERPRETIVE APPROACHES",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { showAddFrameworkDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ApertureBlue),
                    modifier = Modifier.testTag("add_framework_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Approach", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (dossier.hermeneuticalFrameworks.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = LensCardBackground,
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.LibraryBooks, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No interpretive approaches recorded yet.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Record how different traditions or methodologies approach this passage (e.g. Grammatical-Historical, Patristic, Reformational, Literary-Contextual).",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(dossier.hermeneuticalFrameworks) { framework ->
                        FrameworkCard(
                            framework = framework,
                            onEdit = { editingFramework = framework },
                            onDelete = {
                                val updated = dossier.hermeneuticalFrameworks.filter { it.id != framework.id }
                                onUpdateFrameworks(updated)
                            }
                        )
                    }
                }
            }
        } else {
            // Method Identification Operations List
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "IDENTIFIED INTERPRETIVE OPERATIONS",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { showAddOperationDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination),
                    modifier = Modifier.testTag("add_operation_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = MidnightNavy)
                    Spacer(Modifier.width(4.dp))
                    Text("Identify Operation", style = MaterialTheme.typography.labelMedium, color = MidnightNavy)
                }
            }

            if (dossier.interpretiveOperations.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = LensCardBackground,
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Engineering, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No interpretive operations analyzed yet.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Identify specific reasoning moves used in the claim (e.g. ordinary sense in context, genre conventions, parallel passages, typological reading, or theological synthesis).",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(dossier.interpretiveOperations) { operation ->
                        InterpretiveOperationCard(
                            record = operation,
                            onDelete = {
                                val updated = dossier.interpretiveOperations.filter { it.id != operation.id }
                                onUpdateOperations(updated)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddFrameworkDialog || editingFramework != null) {
        FrameworkEditDialog(
            existing = editingFramework,
            onDismiss = {
                showAddFrameworkDialog = false
                editingFramework = null
            },
            onSave = { savedItem ->
                val currentList = dossier.hermeneuticalFrameworks
                val updated = if (editingFramework != null) {
                    currentList.map { if (it.id == savedItem.id) savedItem else it }
                } else {
                    currentList + savedItem
                }
                onUpdateFrameworks(updated)
                showAddFrameworkDialog = false
                editingFramework = null
            }
        )
    }

    if (showAddOperationDialog) {
        OperationAddDialog(
            onDismiss = { showAddOperationDialog = false },
            onSave = { newOp ->
                onUpdateOperations(dossier.interpretiveOperations + newOp)
                showAddOperationDialog = false
            }
        )
    }
}

@Composable
private fun FrameworkCard(
    framework: HermeneuticalFrameworkItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("framework_card_${framework.id}"),
        colors = CardDefaults.cardColors(containerColor = LensCardBackground),
        border = BorderStroke(1.dp, LensBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = framework.effectiveName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (framework.isHistoricalSourceDocumented) DiscernmentEmerald.copy(alpha = 0.2f) else AmberIllumination.copy(alpha = 0.2f),
                        border = BorderStroke(0.5.dp, if (framework.isHistoricalSourceDocumented) DiscernmentEmerald else AmberIllumination)
                    ) {
                        Text(
                            text = if (framework.isHistoricalSourceDocumented) "DOCUMENTED SOURCE" else "USER-SUPPLIED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (framework.isHistoricalSourceDocumented) DiscernmentEmerald else AmberIllumination,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = ApertureCyan)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DiscernmentCoral)
                    }
                }
            }

            if (framework.methodDescription.isNotBlank()) {
                Text(
                    text = framework.methodDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (framework.interpretiveQuestion.isNotBlank()) {
                Text(
                    text = "Question Asked: ${framework.interpretiveQuestion}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ApertureCyan,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (framework.prioritizedEvidence.isNotBlank()) {
                Text(
                    text = "Evidence Prioritized: ${framework.prioritizedEvidence}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (framework.importantLimitations.isNotBlank()) {
                Text(
                    text = "Limitations: ${framework.importantLimitations}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (framework.historicalDevelopmentSource != null) {
                Text(
                    text = "Historical Source: ${framework.historicalDevelopmentSource}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun InterpretiveOperationCard(
    record: InterpretiveOperationRecord,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("operation_card_${record.id}"),
        colors = CardDefaults.cardColors(containerColor = LensCardBackground),
        border = BorderStroke(1.dp, LensBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = record.operation.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = record.operation.stageCategory.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberIllumination
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DiscernmentCoral)
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Question Answered: ${record.userQuestionAnswered.ifBlank { record.operation.standardQuestionAnswered }}",
                style = MaterialTheme.typography.bodySmall,
                color = ApertureCyan
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Evidence Required: ${record.userEvidenceRequired.ifBlank { record.operation.standardEvidenceRequired }}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "What It Can Establish: ${record.userWhatItCanEstablish.ifBlank { record.operation.standardWhatItCanEstablish }}",
                style = MaterialTheme.typography.bodySmall,
                color = DiscernmentEmerald
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "What It Cannot Establish Alone: ${record.userWhatItCannotEstablish.ifBlank { record.operation.standardWhatItCannotEstablish }}",
                style = MaterialTheme.typography.bodySmall,
                color = AmberMuted
            )
        }
    }
}

@Composable
private fun FrameworkEditDialog(
    existing: HermeneuticalFrameworkItem?,
    onDismiss: () -> Unit,
    onSave: (HermeneuticalFrameworkItem) -> Unit
) {
    var selectedType by remember { mutableStateOf(existing?.frameworkType ?: HermeneuticalFrameworkType.GRAMMATICAL_HISTORICAL) }
    var customName by remember { mutableStateOf(existing?.customFrameworkName ?: "") }
    var description by remember { mutableStateOf(existing?.methodDescription ?: selectedType.defaultDescription) }
    var question by remember { mutableStateOf(existing?.interpretiveQuestion ?: "") }
    var evidence by remember { mutableStateOf(existing?.prioritizedEvidence ?: "") }
    var limitations by remember { mutableStateOf(existing?.importantLimitations ?: "") }
    var historicalSource by remember { mutableStateOf(existing?.historicalDevelopmentSource ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(12.dp),
            color = LensCardElevated,
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (existing == null) "Record Interpretive Framework" else "Edit Interpretive Framework",
                    style = MaterialTheme.typography.titleSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )

                Text("Framework Type", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                // Type selection dropdown / chips
                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        modifier = Modifier.fillMaxWidth().testTag("framework_type_dropdown")
                    ) {
                        Text(selectedType.label, color = TextPrimary)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        HermeneuticalFrameworkType.values().forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.label) },
                                onClick = {
                                    selectedType = type
                                    if (description.isBlank() || description == selectedType.defaultDescription) {
                                        description = type.defaultDescription
                                    }
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                if (selectedType == HermeneuticalFrameworkType.USER_DEFINED || selectedType == HermeneuticalFrameworkType.OTHER) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it },
                        label = { Text("Custom Framework Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description of the Method") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Interpretive Question Asked") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = evidence,
                    onValueChange = { evidence = it },
                    label = { Text("Evidence the Method Prioritizes") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = limitations,
                    onValueChange = { limitations = it },
                    label = { Text("Important Limitations") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = historicalSource,
                    onValueChange = { historicalSource = it },
                    label = { Text("Historical Source / Citation (if documented)") },
                    supportingText = { Text("Leave blank if user-supplied or unverified against historical sources.") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val item = HermeneuticalFrameworkItem(
                                id = existing?.id ?: UUID.randomUUID().toString(),
                                frameworkType = selectedType,
                                customFrameworkName = customName.trim().ifEmpty { null },
                                methodDescription = description.trim(),
                                interpretiveQuestion = question.trim(),
                                prioritizedEvidence = evidence.trim(),
                                importantLimitations = limitations.trim(),
                                historicalDevelopmentSource = historicalSource.trim().ifEmpty { null },
                                isHistoricalAttributionVerified = historicalSource.isNotBlank()
                            )
                            onSave(item)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ApertureBlue),
                        modifier = Modifier.testTag("save_framework_button")
                    ) {
                        Text("Save Framework")
                    }
                }
            }
        }
    }
}

@Composable
private fun OperationAddDialog(
    onDismiss: () -> Unit,
    onSave: (InterpretiveOperationRecord) -> Unit
) {
    var selectedOp by remember { mutableStateOf(InterpretiveOperationType.ORDINARY_SENSE_IN_CONTEXT) }
    var question by remember { mutableStateOf(selectedOp.standardQuestionAnswered) }
    var evidence by remember { mutableStateOf(selectedOp.standardEvidenceRequired) }
    var establish by remember { mutableStateOf(selectedOp.standardWhatItCanEstablish) }
    var cannotEstablish by remember { mutableStateOf(selectedOp.standardWhatItCannotEstablish) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(12.dp),
            color = LensCardElevated,
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Identify Interpretive Operation",
                    style = MaterialTheme.typography.titleSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold
                )

                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        modifier = Modifier.fillMaxWidth().testTag("operation_type_dropdown")
                    ) {
                        Text(selectedOp.label, color = TextPrimary)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        InterpretiveOperationType.values().forEach { op ->
                            DropdownMenuItem(
                                text = { Text("${op.label} [${op.stageCategory.label}]") },
                                onClick = {
                                    selectedOp = op
                                    question = op.standardQuestionAnswered
                                    evidence = op.standardEvidenceRequired
                                    establish = op.standardWhatItCanEstablish
                                    cannotEstablish = op.standardWhatItCannotEstablish
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("What question does this method answer?") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = evidence,
                    onValueChange = { evidence = it },
                    label = { Text("What evidence does it require?") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = establish,
                    onValueChange = { establish = it },
                    label = { Text("What can it establish?") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = cannotEstablish,
                    onValueChange = { cannotEstablish = it },
                    label = { Text("What can it not establish by itself?") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val record = InterpretiveOperationRecord(
                                operation = selectedOp,
                                userQuestionAnswered = question.trim(),
                                userEvidenceRequired = evidence.trim(),
                                userWhatItCanEstablish = establish.trim(),
                                userWhatItCannotEstablish = cannotEstablish.trim()
                            )
                            onSave(record)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination),
                        modifier = Modifier.testTag("save_operation_button")
                    ) {
                        Text("Save Operation", color = MidnightNavy)
                    }
                }
            }
        }
    }
}
