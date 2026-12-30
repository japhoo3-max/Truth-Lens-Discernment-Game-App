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
 * Phase 11: Multi-Tradition Comparison Matrix & Steelman Integration
 *
 * Implements:
 * - Section 4: Interpretation Comparison Matrix (A through L)
 * - Section 5: Fair Representation & Steelman Integration
 * - Section 6: Historical & Theological Tradition Comparison with Provenance Safeguards
 */
@Composable
fun MultiTraditionComparisonSection(
    dossier: InvestigationDossier,
    onUpdateComparisons: (List<InterpretationComparisonRecord>) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<InterpretationComparisonRecord?>(null) }
    var selectedRecordForDetail by remember { mutableStateOf<InterpretationComparisonRecord?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(16.dp)
            .testTag("multi_tradition_comparison_section")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "INTERPRETATION COMPARISON MATRIX",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 1.sp
                    ),
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Compare interpretations side-by-side on evidence, assumptions, scope, and difficulties—without automatic consensus ranking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = ApertureBlue),
                modifier = Modifier.testTag("add_comparison_interpretation_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Reading", style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(Modifier.height(12.dp))

        if (dossier.interpretationComparisons.isEmpty()) {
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
                    Icon(Icons.Default.CompareArrows, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("No comparative interpretations added yet.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Add two or more readings of the claim or passage to compare their textual observations, contextual arguments, explanatory scope, and difficulties.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                items(dossier.interpretationComparisons) { item ->
                    ComparisonCard(
                        record = item,
                        onEdit = { editingRecord = item },
                        onDelete = {
                            val updated = dossier.interpretationComparisons.filter { it.id != item.id }
                            onUpdateComparisons(updated)
                        }
                    )
                }
            }
        }
    }

    if (showAddDialog || editingRecord != null) {
        ComparisonEditDialog(
            existing = editingRecord,
            onDismiss = {
                showAddDialog = false
                editingRecord = null
            },
            onSave = { saved ->
                val current = dossier.interpretationComparisons
                val updated = if (editingRecord != null) {
                    current.map { if (it.id == saved.id) saved else it }
                } else {
                    current + saved
                }
                onUpdateComparisons(updated)
                showAddDialog = false
                editingRecord = null
            }
        )
    }
}

@Composable
private fun ComparisonCard(
    record: InterpretationComparisonRecord,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("comparison_card_${record.id}"),
        colors = CardDefaults.cardColors(containerColor = LensCardBackground),
        border = BorderStroke(1.dp, LensBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (record.historicalAttribution != null) {
                        val ha = record.historicalAttribution
                        Text(
                            text = "Tradition: ${ha.traditionCategory.label} (${ha.attributedInterpreterOrCommunity.ifBlank { "Unspecified author" }})",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberIllumination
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

            Spacer(Modifier.height(8.dp))
            Text(
                text = "A. Central Interpretation:",
                style = MaterialTheme.typography.labelSmall,
                color = ApertureCyan,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = record.centralInterpretation.ifBlank { "NOT YET EXAMINED" },
                style = MaterialTheme.typography.bodyMedium,
                color = if (record.centralInterpretation.isBlank()) TextMuted else TextPrimary
            )

            Spacer(Modifier.height(8.dp))
            Text(
                text = "C. Contextual Argument:",
                style = MaterialTheme.typography.labelSmall,
                color = ApertureCyan,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = record.contextualArgument.ifBlank { "NOT YET EXAMINED" },
                style = MaterialTheme.typography.bodySmall,
                color = if (record.contextualArgument.isBlank()) TextMuted else TextSecondary
            )

            if (!expanded) {
                TextButton(
                    onClick = { expanded = true },
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(Icons.Default.ExpandMore, contentDescription = null, tint = ApertureCyan)
                    Spacer(Modifier.width(4.dp))
                    Text("Show Matrix Details, Steelman & Difficulties", color = ApertureCyan, style = MaterialTheme.typography.labelSmall)
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Divider(color = LensBorder, thickness = 0.5.dp)
                Spacer(Modifier.height(8.dp))

                if (record.textualObservations.isNotEmpty()) {
                    Text("B. Textual Observations Cited:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    record.textualObservations.forEach {
                        Text("  • $it", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                    Spacer(Modifier.height(6.dp))
                }

                if (record.assumptions.isNotEmpty()) {
                    Text("E. Required Assumptions:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    record.assumptions.forEach {
                        Text("  • $it", style = MaterialTheme.typography.bodySmall, color = AmberMuted)
                    }
                    Spacer(Modifier.height(6.dp))
                }

                if (record.supportingEvidence.isNotEmpty()) {
                    Text("F. Supporting Evidence:", style = MaterialTheme.typography.labelSmall, color = DiscernmentEmerald)
                    record.supportingEvidence.forEach {
                        Text("  • $it", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Spacer(Modifier.height(6.dp))
                }

                if (record.challengingEvidence.isNotEmpty()) {
                    Text("G. Challenging Difficulties:", style = MaterialTheme.typography.labelSmall, color = DiscernmentCoral)
                    record.challengingEvidence.forEach {
                        Text("  • $it", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Spacer(Modifier.height(6.dp))
                }

                if (record.explanatoryScope.isNotBlank()) {
                    Text("H. Explanatory Scope (What it explains well):", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(record.explanatoryScope, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                }

                if (record.explanatoryLimitations.isNotBlank()) {
                    Text("I. Explanatory Limitations (Details difficult to explain):", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(record.explanatoryLimitations, style = MaterialTheme.typography.bodySmall, color = AmberMuted)
                    Spacer(Modifier.height(6.dp))
                }

                if (record.remainingUncertainty.isNotBlank()) {
                    Text("L. Remaining Uncertainty:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(record.remainingUncertainty, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                }

                if (record.fairSummarySteelman.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = MidnightNavy,
                        border = BorderStroke(0.5.dp, ApertureBlue.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Steelman & Fair Representation", style = MaterialTheme.typography.labelSmall, color = ApertureCyan, fontWeight = FontWeight.Bold)
                            Text(record.fairSummarySteelman, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            if (record.defenderStrongestEvidence.isNotBlank()) {
                                Text("Defender's Strongest Evidence: ${record.defenderStrongestEvidence}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            if (record.unfairRepresentationCaveat.isNotBlank()) {
                                Text("Unfair Representation Caveat: ${record.unfairRepresentationCaveat}", style = MaterialTheme.typography.labelSmall, color = AmberMuted)
                            }
                        }
                    }
                }

                if (record.historicalAttribution != null) {
                    val ha = record.historicalAttribution
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = MidnightNavy,
                        border = BorderStroke(0.5.dp, LensBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Historical Attribution Safeguard", style = MaterialTheme.typography.labelSmall, color = AmberIllumination, fontWeight = FontWeight.Bold)
                            Text("Document/Work: ${ha.relevantWorkOrDocument.ifBlank { "Unspecified" }} (${ha.dateOrPeriod ?: "Date not established"})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("Source Examined: ${ha.sourceExaminationStatus.label}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            if (ha.isAttributionDisputed) {
                                Text("Attribution Disputed: ${ha.disputeNotes}", style = MaterialTheme.typography.labelSmall, color = DiscernmentCoral)
                            }
                            Text("Caveat: ${ha.unverifiedAspects}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }

                TextButton(
                    onClick = { expanded = false },
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(Icons.Default.ExpandLess, contentDescription = null, tint = ApertureCyan)
                    Spacer(Modifier.width(4.dp))
                    Text("Collapse Details", color = ApertureCyan, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun ComparisonEditDialog(
    existing: InterpretationComparisonRecord?,
    onDismiss: () -> Unit,
    onSave: (InterpretationComparisonRecord) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var centralClaim by remember { mutableStateOf(existing?.centralInterpretation ?: "") }
    var contextualArg by remember { mutableStateOf(existing?.contextualArgument ?: "") }
    var scope by remember { mutableStateOf(existing?.explanatoryScope ?: "") }
    var limitations by remember { mutableStateOf(existing?.explanatoryLimitations ?: "") }
    var uncertainty by remember { mutableStateOf(existing?.remainingUncertainty ?: "") }
    var steelman by remember { mutableStateOf(existing?.fairSummarySteelman ?: "") }
    var defenderEvidence by remember { mutableStateOf(existing?.defenderStrongestEvidence ?: "") }
    var unfairCaveat by remember { mutableStateOf(existing?.unfairRepresentationCaveat ?: "") }

    // Historical tradition attribution
    var includeTradition by remember { mutableStateOf(existing?.historicalAttribution != null) }
    var traditionCategory by remember { mutableStateOf(existing?.historicalAttribution?.traditionCategory ?: HistoricalTraditionCategory.OTHER_OR_UNCLASSIFIED) }
    var interpreterName by remember { mutableStateOf(existing?.historicalAttribution?.attributedInterpreterOrCommunity ?: "") }
    var documentWork by remember { mutableStateOf(existing?.historicalAttribution?.relevantWorkOrDocument ?: "") }
    var datePeriod by remember { mutableStateOf(existing?.historicalAttribution?.dateOrPeriod ?: "") }
    var isDisputed by remember { mutableStateOf(existing?.historicalAttribution?.isAttributionDisputed ?: false) }
    var disputeNotes by remember { mutableStateOf(existing?.historicalAttribution?.disputeNotes ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            shape = RoundedCornerShape(12.dp),
            color = LensCardElevated,
            border = BorderStroke(1.dp, LensBorder)
        ) {
            LazyColumn(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = if (existing == null) "Add Comparative Interpretation" else "Edit Interpretation",
                        style = MaterialTheme.typography.titleSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Interpretation Title (e.g. Grammatical-Historical, Patristic)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = centralClaim,
                        onValueChange = { centralClaim = it },
                        label = { Text("A. Central Claim: What does this reading claim the text means?") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = contextualArg,
                        onValueChange = { contextualArg = it },
                        label = { Text("C. Contextual Argument (Literary context & setting)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = scope,
                        onValueChange = { scope = it },
                        label = { Text("H. Explanatory Scope (What it explains well)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = limitations,
                        onValueChange = { limitations = it },
                        label = { Text("I. Explanatory Limitations (Details hard to explain)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = uncertainty,
                        onValueChange = { uncertainty = it },
                        label = { Text("L. Remaining Uncertainty (What is unresolved)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Divider(color = LensBorder, thickness = 0.5.dp)
                    Text("Fair Representation & Steelman Integration", style = MaterialTheme.typography.labelSmall, color = AmberIllumination, fontWeight = FontWeight.Bold)
                }

                item {
                    OutlinedTextField(
                        value = steelman,
                        onValueChange = { steelman = it },
                        label = { Text("Charitable Summary (What would an informed defender say?)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = defenderEvidence,
                        onValueChange = { defenderEvidence = it },
                        label = { Text("Defender's Strongest Evidence") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = unfairCaveat,
                        onValueChange = { unfairCaveat = it },
                        label = { Text("What would they consider an unfair representation?") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Divider(color = LensBorder, thickness = 0.5.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = includeTradition,
                            onCheckedChange = { includeTradition = it }
                        )
                        Text("Associate with Historical / Theological Tradition", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }

                if (includeTradition) {
                    item {
                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedButton(
                                onClick = { expanded = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(traditionCategory.label, color = TextPrimary)
                            }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                HistoricalTraditionCategory.values().forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat.label) },
                                        onClick = {
                                            traditionCategory = cat
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = interpreterName,
                            onValueChange = { interpreterName = it },
                            label = { Text("Specific Interpreter / Community (e.g. Chrysostom, Calvin)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = documentWork,
                            onValueChange = { documentWork = it },
                            label = { Text("Relevant Work / Document (e.g. Commentary on Romans)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = datePeriod,
                            onValueChange = { datePeriod = it },
                            label = { Text("Date or Period (e.g. c. 390 AD, 1559)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isDisputed, onCheckedChange = { isDisputed = it })
                            Text("Historical Attribution is Disputed", style = MaterialTheme.typography.bodySmall, color = AmberIllumination)
                        }
                        if (isDisputed) {
                            OutlinedTextField(
                                value = disputeNotes,
                                onValueChange = { disputeNotes = it },
                                label = { Text("Dispute Notes") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val ha = if (includeTradition) {
                                    HistoricalTraditionAttribution(
                                        traditionCategory = traditionCategory,
                                        attributedInterpreterOrCommunity = interpreterName.trim(),
                                        relevantWorkOrDocument = documentWork.trim(),
                                        dateOrPeriod = datePeriod.trim().ifEmpty { null },
                                        exactInterpretiveClaim = centralClaim.trim(),
                                        isAttributionDisputed = isDisputed,
                                        disputeNotes = disputeNotes.trim()
                                    )
                                } else null

                                val record = InterpretationComparisonRecord(
                                    id = existing?.id ?: UUID.randomUUID().toString(),
                                    title = title.trim().ifBlank { "Reading ${existing?.id?.take(4) ?: "New"}" },
                                    centralInterpretation = centralClaim.trim(),
                                    contextualArgument = contextualArg.trim(),
                                    explanatoryScope = scope.trim(),
                                    explanatoryLimitations = limitations.trim(),
                                    remainingUncertainty = uncertainty.trim(),
                                    fairSummarySteelman = steelman.trim(),
                                    defenderStrongestEvidence = defenderEvidence.trim(),
                                    unfairRepresentationCaveat = unfairCaveat.trim(),
                                    historicalAttribution = ha
                                )
                                onSave(record)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ApertureBlue),
                            modifier = Modifier.testTag("save_comparison_button")
                        ) {
                            Text("Save Interpretation")
                        }
                    }
                }
            }
        }
    }
}
