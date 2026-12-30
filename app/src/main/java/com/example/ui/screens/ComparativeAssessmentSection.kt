package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.core.model.*
import com.example.ui.theme.*

/**
 * Phase 11: Comparative Evidential Assessment Section
 *
 * Implements Section 10:
 * - User-directed reasoned comparison without automatic verdicts or popularity rankings.
 * - Supports balanced epistemic options (Both plausible, evidence insufficient, unresolved assumptions, further research needed).
 * - Records principal reasons, key evidence, unresolved objections, and falsifying conditions.
 */
@Composable
fun ComparativeAssessmentSection(
    dossier: InvestigationDossier,
    onUpdateAssessment: (ComparativeAssessmentDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    val initial = dossier.comparativeAssessment ?: ComparativeAssessmentDetails()
    var selectedStatement by remember(dossier.comparativeAssessment) { mutableStateOf(initial.selectedStatement) }
    var interpA by remember(dossier.comparativeAssessment) { mutableStateOf(initial.interpretationAName) }
    var interpB by remember(dossier.comparativeAssessment) { mutableStateOf(initial.interpretationBName) }
    var reason by remember(dossier.comparativeAssessment) { mutableStateOf(initial.principalReason) }
    var keyEvidence by remember(dossier.comparativeAssessment) { mutableStateOf(initial.mostImportantEvidence) }
    var objection by remember(dossier.comparativeAssessment) { mutableStateOf(initial.strongestUnresolvedObjection) }
    var assumptions by remember(dossier.comparativeAssessment) { mutableStateOf(initial.importantMethodologicalAssumptions) }
    var uncertainty by remember(dossier.comparativeAssessment) { mutableStateOf(initial.degreeOfUncertainty) }
    var falsifyingCondition by remember(dossier.comparativeAssessment) { mutableStateOf(initial.whatCouldChangeComparison) }

    fun saveAssessment() {
        val updated = ComparativeAssessmentDetails(
            selectedStatement = selectedStatement,
            interpretationAName = interpA.trim(),
            interpretationBName = interpB.trim(),
            principalReason = reason.trim(),
            mostImportantEvidence = keyEvidence.trim(),
            strongestUnresolvedObjection = objection.trim(),
            importantMethodologicalAssumptions = assumptions.trim(),
            degreeOfUncertainty = uncertainty.trim(),
            whatCouldChangeComparison = falsifyingCondition.trim()
        )
        onUpdateAssessment(updated)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(16.dp)
            .testTag("comparative_assessment_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Text(
                text = "COMPARATIVE EVIDENTIAL ASSESSMENT",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 1.sp
                ),
                color = ApertureCyan,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Record a reasoned comparison between competing interpretations. Truth Lens does not rank traditions by popularity or assign automatic theological scores.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )

            // Anti-prestige safeguard notice
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                color = LensCardBackground,
                border = BorderStroke(0.5.dp, AmberIllumination.copy(alpha = 0.5f))
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Balance, contentDescription = null, tint = AmberIllumination, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = initial.antiPrestigeNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Target Interpretation Names
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Interpretations Under Comparison", style = MaterialTheme.typography.labelMedium, color = ApertureCyan, fontWeight = FontWeight.Bold)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = interpA,
                            onValueChange = {
                                interpA = it
                                saveAssessment()
                            },
                            label = { Text("Interpretation A") },
                            modifier = Modifier.weight(1f).testTag("assessment_interp_a_input")
                        )
                        OutlinedTextField(
                            value = interpB,
                            onValueChange = {
                                interpB = it
                                saveAssessment()
                            },
                            label = { Text("Interpretation B") },
                            modifier = Modifier.weight(1f).testTag("assessment_interp_b_input")
                        )
                    }
                }
            }
        }

        // Assessment Statements Radio / Chips
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Comparative Judgment Statement", style = MaterialTheme.typography.labelMedium, color = ApertureCyan, fontWeight = FontWeight.Bold)
                    Text("Select the statement that best reflects your examination of the recorded evidence:", style = MaterialTheme.typography.labelSmall, color = TextMuted)

                    ComparativeAssessmentStatement.values().forEach { stmt ->
                        val isSelected = selectedStatement == stmt
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("statement_option_${stmt.name.lowercase()}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) ApertureBlue.copy(alpha = 0.25f) else MidnightNavy,
                            border = BorderStroke(1.dp, if (isSelected) ApertureCyan else LensBorder),
                            onClick = {
                                selectedStatement = stmt
                                saveAssessment()
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = stmt.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) ApertureCyan else TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = stmt.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Justification Inputs
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Reasoning & Epistemic Boundaries", style = MaterialTheme.typography.labelMedium, color = ApertureCyan, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = reason,
                        onValueChange = {
                            reason = it
                            saveAssessment()
                        },
                        label = { Text("Principal Reason for the Comparison") },
                        modifier = Modifier.fillMaxWidth().testTag("assessment_principal_reason_input")
                    )

                    OutlinedTextField(
                        value = keyEvidence,
                        onValueChange = {
                            keyEvidence = it
                            saveAssessment()
                        },
                        label = { Text("Most Important Supporting Evidence") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = objection,
                        onValueChange = {
                            objection = it
                            saveAssessment()
                        },
                        label = { Text("Strongest Unresolved Objection") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = assumptions,
                        onValueChange = {
                            assumptions = it
                            saveAssessment()
                        },
                        label = { Text("Important Methodological Assumptions") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uncertainty,
                        onValueChange = {
                            uncertainty = it
                            saveAssessment()
                        },
                        label = { Text("Degree of Remaining Uncertainty") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = falsifyingCondition,
                        onValueChange = {
                            falsifyingCondition = it
                            saveAssessment()
                        },
                        label = { Text("What new evidence or argument could change this comparison?") },
                        supportingText = { Text("A rigorous comparison must identify its falsification conditions.") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
