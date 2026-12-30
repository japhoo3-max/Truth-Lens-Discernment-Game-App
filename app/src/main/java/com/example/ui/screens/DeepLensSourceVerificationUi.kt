package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.model.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

/**
 * Phase 9: Source Verification & Citation Integrity Components.
 *
 * Core Principle:
 * "A citation is a trail to evidence, not proof that the evidence establishes the claim."
 * "TRUTH LENS™ must never confuse a recorded source with verified evidence,
 * or verified evidence with an established conclusion."
 *
 * Strictly offline-first. Never imply automated certification of user-provided sources.
 */

@Composable
fun EvidenceReviewSummaryCard(
    summary: EvidenceReviewSummary,
    modifier: Modifier = Modifier,
    onViewEvidence: (() -> Unit)? = null,
    onViewDiscrepancies: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("evidence_review_summary_card"),
        colors = CardDefaults.cardColors(containerColor = LensCardBackground),
        border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Analytics,
                        contentDescription = null,
                        tint = ApertureCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "EVIDENCE REVIEW SUMMARY",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = DeepSlate,
                    border = BorderStroke(0.5.dp, ApertureCyan)
                ) {
                    Text(
                        text = "NEUTRAL STATUS",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = "Objective inventory of user-recorded verification actions. This summary does not compute a composite credibility percentage or assert theological authority.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            HorizontalDivider(color = LensBorder, thickness = 0.5.dp)

            // Grid of counts
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ReviewMetricColumn(
                    label = "Total Sources",
                    value = summary.totalEvidenceCount.toString(),
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                ReviewMetricColumn(
                    label = "Unexamined",
                    value = summary.unexaminedDetailsCount.toString(),
                    color = if (summary.unexaminedDetailsCount > 0) AmberIllumination else TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                ReviewMetricColumn(
                    label = "Wording Checked",
                    value = summary.contentCheckedCount.toString(),
                    color = if (summary.contentCheckedCount > 0) Color(0xFF81C784) else TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                ReviewMetricColumn(
                    label = "Context Examined",
                    value = summary.contextExaminedCount.toString(),
                    color = if (summary.contextExaminedCount > 0) ApertureCyan else TextSecondary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                ReviewMetricColumn(
                    label = "Discrepancies",
                    value = summary.unresolvedDiscrepanciesCount.toString(),
                    color = if (summary.unresolvedDiscrepanciesCount > 0) Color(0xFFFF8A65) else TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                ReviewMetricColumn(
                    label = "Uncertain Rel.",
                    value = summary.uncertainRelevanceCount.toString(),
                    color = if (summary.uncertainRelevanceCount > 0) AmberIllumination else TextSecondary,
                    modifier = Modifier.weight(1f)
                )
                ReviewMetricColumn(
                    label = "Supporting",
                    value = summary.supportingCount.toString(),
                    color = ApertureCyan,
                    modifier = Modifier.weight(1f)
                )
                ReviewMetricColumn(
                    label = "Challenging",
                    value = summary.challengingCount.toString(),
                    color = if (summary.challengingCount > 0) Color(0xFFEF5350) else TextSecondary,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = DeepSlate,
                border = BorderStroke(0.5.dp, LensBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Open Follow-Up Tasks: ${summary.openResearchTasksCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Contextual/Inconclusive: ${summary.inconclusiveCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewMetricColumn(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

/**
 * Section for recording and resolving Source Discrepancies.
 */
@Composable
fun DiscrepanciesSection(
    dossier: InvestigationDossier,
    onUpdateSourceDiscrepancies: (List<SourceDiscrepancyItem>) -> Unit,
    onAddSourceDiscrepancy: (SourceDiscrepancyItem) -> Unit,
    onResolveSourceDiscrepancy: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val discrepancies = dossier.sourceDiscrepancies
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf("ALL") }

    val filteredList = when (selectedFilter) {
        "OPEN" -> discrepancies.filter { !it.isResolved }
        "RESOLVED" -> discrepancies.filter { it.isResolved }
        else -> discrepancies
    }

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "SOURCE DISCREPANCIES",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Record divergences between what a source was claimed or expected to say versus what direct examination showed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Caution Banner
        item {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = DeepSlate,
                border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = AmberIllumination,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "A discrepancy does not prove deception. Sources frequently express nuanced distinctions, contextual constraints, or translation variations.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            }
        }

        // Action and Filters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberIllumination,
                        contentColor = MidnightNavy
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_discrepancy_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Log Discrepancy", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "ALL" to "All (${discrepancies.size})",
                    "OPEN" to "Open (${discrepancies.count { !it.isResolved }})",
                    "RESOLVED" to "Resolved (${discrepancies.count { it.isResolved }})"
                ).forEach { (key, label) ->
                    val isSelected = selectedFilter == key
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedFilter = key },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ApertureCyan,
                            selectedLabelColor = MidnightNavy,
                            containerColor = DeepSlate,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        if (filteredList.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LensCardBackground,
                    border = BorderStroke(0.5.dp, LensBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircleOutline,
                            contentDescription = null,
                            tint = Color(0xFF81C784),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (discrepancies.isEmpty()) "No source discrepancies recorded." else "No discrepancies match the active filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(filteredList, key = { it.id }) { disc ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                    border = BorderStroke(1.dp, if (!disc.isResolved) Color(0xFFFF8A65).copy(alpha = 0.6f) else Color(0xFF81C784).copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (disc.isResolved) Color(0xFF2E7D32).copy(alpha = 0.2f) else Color(0xFFE65100).copy(alpha = 0.2f),
                                border = BorderStroke(0.5.dp, if (disc.isResolved) Color(0xFF81C784) else Color(0xFFFF8A65))
                            ) {
                                Text(
                                    text = if (disc.isResolved) "RESOLVED" else "OPEN DISCREPANCY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (disc.isResolved) Color(0xFF81C784) else Color(0xFFFF8A65),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { onResolveSourceDiscrepancy(disc.id, !disc.isResolved) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("toggle_resolve_${disc.id}")
                                ) {
                                    Icon(
                                        imageVector = if (disc.isResolved) Icons.Default.Replay else Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (disc.isResolved) AmberIllumination else Color(0xFF81C784),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (disc.isResolved) "Reopen" else "Mark Resolved",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (disc.isResolved) AmberIllumination else Color(0xFF81C784)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        val updated = discrepancies.filter { it.id != disc.id }
                                        onUpdateSourceDiscrepancies(updated)
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                                }
                            }
                        }

                        Text(
                            text = disc.sourceTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ApertureCyan
                        )

                        Text(
                            text = disc.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )

                        if (disc.expected.isNotBlank() || disc.actuallyObserved.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = DeepSlate,
                                border = BorderStroke(0.5.dp, LensBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (disc.expected.isNotBlank()) {
                                        Text(
                                            text = "Claimed / Expected: ${disc.expected}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AmberIllumination
                                        )
                                    }
                                    if (disc.actuallyObserved.isNotBlank()) {
                                        Text(
                                            text = "Actually Observed: ${disc.actuallyObserved}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (disc.furtherExaminationNeeded.isNotBlank()) {
                            Text(
                                text = "Further study needed: ${disc.furtherExaminationNeeded}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }

                        if (disc.notes.isNotBlank()) {
                            Text(
                                text = "Notes: ${disc.notes}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        LogDiscrepancyDialog(
            onDismiss = { showAddDialog = false },
            onSave = { newItem ->
                onAddSourceDiscrepancy(newItem)
                showAddDialog = false
            }
        )
    }
}

/**
 * Dialog to log a new Source Discrepancy.
 */
@Composable
fun LogDiscrepancyDialog(
    initialEvidenceId: String? = null,
    initialSourceTitle: String = "",
    onDismiss: () -> Unit,
    onSave: (SourceDiscrepancyItem) -> Unit
) {
    var sourceTitle by remember { mutableStateOf(initialSourceTitle) }
    var description by remember { mutableStateOf("") }
    var expected by remember { mutableStateOf("") }
    var actuallyObserved by remember { mutableStateOf("") }
    var furtherNeeded by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = LensCardBackground,
            border = BorderStroke(1.dp, LensBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Log Source Discrepancy",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Record what was claimed versus what you observed upon direct examination.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = sourceTitle,
                    onValueChange = { sourceTitle = it },
                    label = { Text("Source Title / Document") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description of Discrepancy") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = expected,
                    onValueChange = { expected = it },
                    label = { Text("What was claimed / expected") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = actuallyObserved,
                    onValueChange = { actuallyObserved = it },
                    label = { Text("What you actually observed in the source") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = furtherNeeded,
                    onValueChange = { furtherNeeded = it },
                    label = { Text("Further study needed / open question") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Personal research notes") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (sourceTitle.isNotBlank() && description.isNotBlank()) {
                                onSave(
                                    SourceDiscrepancyItem(
                                        evidenceId = initialEvidenceId,
                                        sourceTitle = sourceTitle.trim(),
                                        description = description.trim(),
                                        expected = expected.trim(),
                                        actuallyObserved = actuallyObserved.trim(),
                                        furtherExaminationNeeded = furtherNeeded.trim(),
                                        notes = notes.trim()
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberIllumination,
                            contentColor = MidnightNavy
                        )
                    ) {
                        Text("Log Discrepancy", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Dialog to inspect and edit all 5 verification dimensions of an Evidence Item.
 */
@Composable
fun EditEvidenceVerificationDialog(
    evidenceItem: EvidenceLedgerItem,
    subclaims: List<DecomposedSubclaimItem>,
    onDismiss: () -> Unit,
    onSave: (EvidenceLedgerItem) -> Unit
) {
    var description by remember { mutableStateOf(evidenceItem.description) }
    var sourceTitle by remember { mutableStateOf(evidenceItem.sourceTitle ?: "") }
    var author by remember { mutableStateOf(evidenceItem.authorOrInstitution ?: "") }
    var publisher by remember { mutableStateOf(evidenceItem.publisherOrInstitution ?: "") }
    var edition by remember { mutableStateOf(evidenceItem.editionOrVersion ?: "") }
    var datePub by remember { mutableStateOf(evidenceItem.publicationOrCompositionDate ?: "") }
    var location by remember { mutableStateOf(evidenceItem.passageOrPageLocation ?: "") }
    var dateAccessed by remember { mutableStateOf(evidenceItem.dateAccessedOrExamined ?: "") }
    var biblioNotes by remember { mutableStateOf(evidenceItem.bibliographicNotes) }

    var category by remember { mutableStateOf(evidenceItem.category) }
    var sourceClassification by remember { mutableStateOf(evidenceItem.sourceClassification) }
    var accessMethod by remember { mutableStateOf(evidenceItem.sourceAccessMethod) }
    var quotationCheck by remember { mutableStateOf(evidenceItem.quotationContentCheck) }
    var examinedQuotation by remember { mutableStateOf(evidenceItem.actualQuotationOrPassageExamined ?: "") }
    var quotationDiffs by remember { mutableStateOf(evidenceItem.quotationDifferencesNotes) }
    var contextCheck by remember { mutableStateOf(evidenceItem.contextCheck) }
    var contextFindings by remember { mutableStateOf(evidenceItem.contextFindingsNotes) }
    var claimRelevance by remember { mutableStateOf(evidenceItem.claimRelevance) }
    var relevanceExplanation by remember { mutableStateOf(evidenceItem.relevanceExplanation) }

    var isUserChecked by remember { mutableStateOf(evidenceItem.isUserReportedCheck) }
    var selectedSubclaimId by remember { mutableStateOf(evidenceItem.linkedSubclaimId) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = LensCardBackground,
            border = BorderStroke(1.dp, LensBorder),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Source Verification & Citation Details",
                    style = MaterialTheme.typography.titleSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )

                // Educational Disclaimer Banner
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = DeepSlate,
                    border = BorderStroke(0.5.dp, AmberIllumination)
                ) {
                    Text(
                        text = "Notice: TRUTH LENS™ never independently authenticates sources. All verification states recorded here reflect your direct examination.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(8.dp)
                    )
                }

                Text("DIMENSION 1: SOURCE IDENTITY & CITATION", style = MaterialTheme.typography.labelSmall, color = TextMuted, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Evidence Description") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = sourceTitle,
                    onValueChange = { sourceTitle = it },
                    label = { Text("Source Title") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text("Author / Attributed Source") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Location / Verse / Page") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = publisher,
                        onValueChange = { publisher = it },
                        label = { Text("Publisher / Periodical") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = edition,
                        onValueChange = { edition = it },
                        label = { Text("Edition / Version / MS") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = datePub,
                        onValueChange = { datePub = it },
                        label = { Text("Date of Publication") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dateAccessed,
                        onValueChange = { dateAccessed = it },
                        label = { Text("Date Accessed") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = biblioNotes,
                    onValueChange = { biblioNotes = it },
                    label = { Text("Bibliographic / Provenance Notes") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Source Classification", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SourceClassificationType.values()) { sc ->
                        FilterChip(
                            selected = sourceClassification == sc,
                            onClick = { sourceClassification = sc },
                            label = { Text(sc.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                HorizontalDivider(color = LensBorder, thickness = 0.5.dp)

                Text("DIMENSION 2: SOURCE ACCESS METHOD", style = MaterialTheme.typography.labelSmall, color = TextMuted, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SourceAccessMethod.values()) { am ->
                        FilterChip(
                            selected = accessMethod == am,
                            onClick = { accessMethod = am },
                            label = { Text(am.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                HorizontalDivider(color = LensBorder, thickness = 0.5.dp)

                Text("DIMENSION 3: QUOTATION & CONTENT CHECK", style = MaterialTheme.typography.labelSmall, color = TextMuted, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(QuotationContentCheckStatus.values()) { qc ->
                        FilterChip(
                            selected = quotationCheck == qc,
                            onClick = { quotationCheck = qc },
                            label = { Text(qc.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = examinedQuotation,
                    onValueChange = { examinedQuotation = it },
                    label = { Text("Exact Examined Passage / Quotation") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = quotationDiffs,
                    onValueChange = { quotationDiffs = it },
                    label = { Text("Differences from claim (omissions, shifts, etc.)") },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = LensBorder, thickness = 0.5.dp)

                Text("DIMENSION 4: CONTEXT CHECK", style = MaterialTheme.typography.labelSmall, color = TextMuted, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ContextCheckStatus.values()) { cc ->
                        FilterChip(
                            selected = contextCheck == cc,
                            onClick = { contextCheck = cc },
                            label = { Text(cc.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = contextFindings,
                    onValueChange = { contextFindings = it },
                    label = { Text("Context Findings (immediate, literary, historical)") },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = LensBorder, thickness = 0.5.dp)

                Text("DIMENSION 5: RELEVANCE TO CLAIM", style = MaterialTheme.typography.labelSmall, color = TextMuted, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ClaimRelevanceLevel.values()) { cr ->
                        FilterChip(
                            selected = claimRelevance == cr,
                            onClick = { claimRelevance = cr },
                            label = { Text(cr.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = relevanceExplanation,
                    onValueChange = { relevanceExplanation = it },
                    label = { Text("Explanation of Relevance or Tension") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (subclaims.isNotEmpty()) {
                    Text("Linked Subclaim", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedSubclaimId == null,
                                onClick = { selectedSubclaimId = null },
                                label = { Text("None (Central Claim)", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        items(subclaims) { sc ->
                            FilterChip(
                                selected = selectedSubclaimId == sc.id,
                                onClick = { selectedSubclaimId = sc.id },
                                label = { Text(sc.wording.take(25) + "...", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                HorizontalDivider(color = LensBorder, thickness = 0.5.dp)

                // User-Reported Check Checkbox
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isUserChecked = !isUserChecked }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isUserChecked,
                        onCheckedChange = { isUserChecked = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "I have personally examined this source (User-Reported Check)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val updatedItem = evidenceItem.copy(
                                description = description.trim(),
                                sourceTitle = sourceTitle.trim().ifEmpty { null },
                                authorOrInstitution = author.trim().ifEmpty { null },
                                publisherOrInstitution = publisher.trim().ifEmpty { null },
                                editionOrVersion = edition.trim().ifEmpty { null },
                                publicationOrCompositionDate = datePub.trim().ifEmpty { null },
                                passageOrPageLocation = location.trim().ifEmpty { null },
                                dateAccessedOrExamined = dateAccessed.trim().ifEmpty { null },
                                bibliographicNotes = biblioNotes.trim(),
                                category = category,
                                sourceClassification = sourceClassification,
                                sourceAccessMethod = accessMethod,
                                quotationContentCheck = quotationCheck,
                                actualQuotationOrPassageExamined = examinedQuotation.trim().ifEmpty { null },
                                quotationDifferencesNotes = quotationDiffs.trim(),
                                contextCheck = contextCheck,
                                contextFindingsNotes = contextFindings.trim(),
                                claimRelevance = claimRelevance,
                                relevanceExplanation = relevanceExplanation.trim(),
                                isUserReportedCheck = isUserChecked,
                                verificationStatus = if (isUserChecked) EvidenceVerificationStatus.VERIFIED else evidenceItem.verificationStatus,
                                linkedSubclaimId = selectedSubclaimId
                            )
                            onSave(updatedItem)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberIllumination,
                            contentColor = MidnightNavy
                        )
                    ) {
                        Text("Save Verification Details", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
