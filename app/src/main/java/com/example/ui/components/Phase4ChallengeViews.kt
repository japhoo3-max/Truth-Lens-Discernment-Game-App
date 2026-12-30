package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.*
import com.example.ui.theme.*

// =================================================================
// LEVEL 10: COUNTERCASE CHALLENGE VIEW
// =================================================================
@Composable
fun CountercaseChallengeView(
    data: CountercaseData,
    classifications: Map<String, ObjectionResponseClassification>,
    selectedOptionId: String?,
    onClassifyObjection: (String, ObjectionResponseClassification) -> Unit,
    onSelectOption: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section 1: The 4 Components of a Sound Countercase
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = ApertureCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "THE 4 ANATOMY PILLARS OF A COUNTERCASE",
                        style = MaterialTheme.typography.labelMedium,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "A valid countercase does not attack people or insult motives. It surgically isolates 4 parts: Target, Reason, Support, and Limit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                data.componentCards.forEach { card ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = DeepSlate),
                        border = BorderStroke(1.dp, LensBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = card.componentType.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberIllumination,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = card.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = card.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }

        // Section 2: Classify the Responses
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "STEP 1: CLASSIFY OBJECTIONS",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Distinguish genuine countercases from personal attacks, empty denials, and diversions:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                data.objectionItems.forEach { item ->
                    val userClass = classifications[item.id]
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (userClass != null) DeepSlate else LensCardElevated
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (userClass == item.correctClassification) DiscernmentEmerald.copy(alpha = 0.6f) else LensBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = item.responseText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif),
                                color = TextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Classify this response:",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            // Category buttons
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                ObjectionResponseClassification.values().forEach { cat ->
                                    val isSelected = userClass == cat
                                    OutlinedButton(
                                        onClick = { onClassifyObjection(item.id, cat) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("classify_${item.id}_${cat.name}"),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isSelected) {
                                                if (cat == item.correctClassification) DiscernmentEmerald.copy(alpha = 0.2f)
                                                else LensCardElevated
                                            } else Color.Transparent
                                        ),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) {
                                                if (cat == item.correctClassification) DiscernmentEmerald else AmberIllumination
                                            } else LensBorder
                                        ),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = cat.label,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isSelected) TextPrimary else TextSecondary
                                            )
                                            if (isSelected && cat == item.correctClassification) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = DiscernmentEmerald,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (userClass != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = item.feedbackExplanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (userClass == item.correctClassification) DiscernmentEmerald else TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Primary Countercase Question
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "STEP 2: IDENTIFY THE SUBSTANTIVE OBJECTION",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = data.mainQuestion,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(14.dp))

                data.mainOptions.forEach { option ->
                    val isSelected = selectedOptionId == option.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onSelectOption(option.id) }
                            .testTag("countercase_opt_${option.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) LensCardElevated else DeepSlate
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) AmberIllumination else LensBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectOption(option.id) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = AmberIllumination,
                                    unselectedColor = TextMuted
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = option.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

// =================================================================
// LEVEL 11: REVERSE THE LENS CHALLENGE VIEW
// =================================================================
@Composable
fun ReverseTheLensChallengeView(
    data: ReverseTheLensData,
    selectedCategoryIds: Set<String>,
    findingAnswers: Map<String, String>,
    selectedConclusionOptionId: String?,
    onToggleCategory: (String) -> Unit,
    onAnswerFinding: (String, String) -> Unit,
    onSelectConclusion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section 1: The Principle
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FlipCameraAndroid,
                        contentDescription = null,
                        tint = ApertureCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "REVERSE THE LENS: EXPECTED VS ACTUAL EVIDENCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = data.hypotheticalNotice,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }

        // Section 2: Expected Evidence Categories
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "STEP 1: WHAT EVIDENCE SHOULD EXIST IF TRUE?",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap categories to inspect what they establish versus what they cannot establish:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                data.expectedCategories.forEach { cat ->
                    val isInspected = selectedCategoryIds.contains(cat.id)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onToggleCategory(cat.id) }
                            .testTag("rev_lens_cat_${cat.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isInspected) DeepSlate else LensCardElevated
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isInspected) {
                                if (cat.isExpectedIfClaimTrue) ApertureCyan else DiscernmentCoral
                            } else LensBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cat.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (cat.isExpectedIfClaimTrue) DiscernmentEmerald.copy(alpha = 0.15f) else DiscernmentCoral.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = if (cat.isExpectedIfClaimTrue) "Expected" else "Late/Artifact",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (cat.isExpectedIfClaimTrue) DiscernmentEmerald else DiscernmentCoral,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = cat.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )

                            if (isInspected) {
                                Spacer(modifier = Modifier.height(8.dp))
                                HorizontalDivider(color = LensBorder.copy(alpha = 0.5f))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Establishes: ${cat.whatItEstablishes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DiscernmentEmerald
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Cannot establish: ${cat.whatItCannotEstablish}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Examine the 4 Historical Findings
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "STEP 2: EVALUATE ACTUAL FINDINGS",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "How do these historical findings align with the claim?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                data.findings.forEach { finding ->
                    val currentAnswer = findingAnswers[finding.id]
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = DeepSlate),
                        border = BorderStroke(1.dp, LensBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = finding.findingCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberIllumination,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = finding.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            finding.evaluationOptions.forEach { opt ->
                                val isSelected = currentAnswer == opt.id
                                OutlinedButton(
                                    onClick = { onAnswerFinding(finding.id, opt.id) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .testTag("finding_${finding.id}_${opt.id}"),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isSelected) {
                                            if (opt.isCorrect) DiscernmentEmerald.copy(alpha = 0.2f) else LensCardElevated
                                        } else Color.Transparent
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) {
                                            if (opt.isCorrect) DiscernmentEmerald else AmberIllumination
                                        } else LensBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = opt.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isSelected) TextPrimary else TextSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (isSelected && opt.isCorrect) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = DiscernmentEmerald,
                                                modifier = Modifier.size(16.dp)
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

        // Section 4: Calibrated Conclusion
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "STEP 3: CALIBRATED CONCLUSION",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = data.calibratedConclusionQuestion,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(12.dp))

                data.calibratedConclusionOptions.forEach { opt ->
                    val isSelected = selectedConclusionOptionId == opt.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onSelectConclusion(opt.id) }
                            .testTag("rev_lens_conc_${opt.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) LensCardElevated else DeepSlate
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) AmberIllumination else LensBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectConclusion(opt.id) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = AmberIllumination,
                                    unselectedColor = TextMuted
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = opt.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

// =================================================================
// LEVEL 12: THE TRANSFER TEST WORKSPACE VIEW
// =================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransferTestWorkspaceView(
    data: TransferTestData,
    claimInput: String,
    selectedKeyTerms: Set<String>,
    customTermInput: String,
    evidenceInput: String,
    contextInput: String,
    assumptionsInput: String,
    steelmanInput: String,
    countercaseInput: String,
    conclusionCategory: String,
    nextStepInput: String,
    onUpdateClaimInput: (String) -> Unit,
    onToggleKeyTerm: (String) -> Unit,
    onUpdateCustomTerm: (String) -> Unit,
    onUpdateEvidenceInput: (String) -> Unit,
    onUpdateContextInput: (String) -> Unit,
    onUpdateAssumptionsInput: (String) -> Unit,
    onUpdateSteelmanInput: (String) -> Unit,
    onUpdateCountercaseInput: (String) -> Unit,
    onSelectConclusionCategory: (String) -> Unit,
    onUpdateNextStepInput: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Scaffolding Removed Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, AmberIllumination)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = AmberIllumination,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "SCAFFOLDING REMOVED • INDEPENDENT EXAMINATION",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "In Level 12, guided hints are withheld. You now apply the full discernment loop independently to test this claim across 8 investigation sections.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = data.transparentEvaluationNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        // Section A: What is the Claim?
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "A. WHAT IS THE EXACT CLAIM?",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Isolate the core proposition being argued without emotional distortion:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = claimInput,
                    onValueChange = onUpdateClaimInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_claim_input"),
                    placeholder = {
                        Text(
                            text = "State the central proposition in your own words without exaggeration or caricature...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = ApertureCyan,
                        unfocusedBorderColor = LensBorder,
                        focusedContainerColor = DeepSlate,
                        unfocusedContainerColor = DeepSlate
                    ),
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 4
                )
            }
        }

        // Section B: What Terms Need Defining?
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "B. WHAT TERMS NEED DEFINING?",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Select ambiguous or loaded terms that require precise definitions:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    data.availableKeyTerms.forEach { term ->
                        val isSelected = selectedKeyTerms.contains(term)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onToggleKeyTerm(term) },
                            label = { Text(term, style = MaterialTheme.typography.bodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ApertureMuted,
                                selectedLabelColor = TextPrimary,
                                containerColor = DeepSlate,
                                labelColor = TextSecondary
                            ),
                            border = BorderStroke(1.dp, if (isSelected) ApertureCyan else LensBorder),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("transfer_term_$term")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = customTermInput,
                    onValueChange = onUpdateCustomTerm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_custom_term_input"),
                    placeholder = {
                        Text(
                            text = "Add custom definitions or distinctions requiring clarification...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = ApertureCyan,
                        unfocusedBorderColor = LensBorder,
                        focusedContainerColor = DeepSlate,
                        unfocusedContainerColor = DeepSlate
                    ),
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 2
                )
            }
        }

        // Section C: What Evidence Would You Want?
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "C. WHAT EVIDENCE WOULD YOU WANT?",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "What biblical evidence, apostolic teachings, or empirical checks are needed?",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = evidenceInput,
                    onValueChange = onUpdateEvidenceInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_evidence_input"),
                    placeholder = {
                        Text(
                            text = "What factual observations, apostolic commands, or empirical records are needed to test this?",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = ApertureCyan,
                        unfocusedBorderColor = LensBorder,
                        focusedContainerColor = DeepSlate,
                        unfocusedContainerColor = DeepSlate
                    ),
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 3
                )
            }
        }

        // Section D: Context Matters (Biblical Anchors)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "D. WHAT CONTEXT MATTERS?",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Relevant Biblical Anchors: ${data.contextVerses}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = contextInput,
                    onValueChange = onUpdateContextInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_context_input"),
                    placeholder = {
                        Text(
                            text = "How do the surrounding literary, historical, and biblical contexts inform these anchor passages?",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = ApertureCyan,
                        unfocusedBorderColor = LensBorder,
                        focusedContainerColor = DeepSlate,
                        unfocusedContainerColor = DeepSlate
                    ),
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 3
                )
            }
        }

        // Section E: Assumptions Present
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "E. WHAT ASSUMPTIONS ARE PRESENT?",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "What unstated bridge connects having the Spirit to treating every impression as revelation?",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = assumptionsInput,
                    onValueChange = onUpdateAssumptionsInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_assumptions_input"),
                    placeholder = {
                        Text(
                            text = "What unexamined bridge connects the stated premise to the sweeping conclusion?",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = ApertureCyan,
                        unfocusedBorderColor = LensBorder,
                        focusedContainerColor = DeepSlate,
                        unfocusedContainerColor = DeepSlate
                    ),
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 3
                )
            }
        }

        // Section F: Steelman the Position
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "F. WHAT IS THE STRONGEST CASE FOR IT? (STEELMAN)",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Represent the genuine desire behind the claim without mocking or caricaturing it:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = steelmanInput,
                    onValueChange = onUpdateSteelmanInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_steelman_input"),
                    placeholder = {
                        Text(
                            text = "State the strongest, most charitable expression of the genuine concern or truth motivating this view...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = ApertureCyan,
                        unfocusedBorderColor = LensBorder,
                        focusedContainerColor = DeepSlate,
                        unfocusedContainerColor = DeepSlate
                    ),
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 3
                )
            }
        }

        // Section G: The Countercase
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "G. WHAT IS THE STRONGEST COUNTERCASE AGAINST IT?",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Address the actual argument with biblical and logical boundaries:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = countercaseInput,
                    onValueChange = onUpdateCountercaseInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_countercase_input"),
                    placeholder = {
                        Text(
                            text = "Formulate a reasoned countercase that targets the premise with biblical evidence and defines its limits...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = ApertureCyan,
                        unfocusedBorderColor = LensBorder,
                        focusedContainerColor = DeepSlate,
                        unfocusedContainerColor = DeepSlate
                    ),
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 3
                )
            }
        }

        // Section H: Calibrated Conclusion & Assessment
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "H. CALIBRATED ASSESSMENT & NEXT STEP",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Select your balanced verdict based on evidence and biblical boundaries:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                val conclusions = listOf(
                    "Requires testing against Scripture: The Spirit guides, but subjective impressions are fallible human experiences, not direct inerrant revelation.",
                    "Unconditional acceptance: Every impression felt during prayer must be treated as authoritative divine communication.",
                    "Complete rejection: The Holy Spirit never guides believers or prompts personal prayer today."
                )

                conclusions.forEachIndexed { idx, conc ->
                    val isSelected = conclusionCategory == conc
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(vertical = 4.dp)
                            .clickable { onSelectConclusionCategory(conc) }
                            .testTag("transfer_conc_opt_$idx"),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) LensCardElevated else DeepSlate
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) AmberIllumination else LensBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectConclusionCategory(conc) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = AmberIllumination,
                                    unselectedColor = TextMuted
                                ),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = conc,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Next Investigative Step:",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = nextStepInput,
                    onValueChange = onUpdateNextStepInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transfer_next_step_input"),
                    placeholder = {
                        Text(
                            text = "What is the next investigative question or practice to pursue?",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AmberIllumination,
                        unfocusedBorderColor = LensBorder,
                        focusedContainerColor = DeepSlate,
                        unfocusedContainerColor = DeepSlate
                    ),
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 2
                )
            }
        }
    }
}
