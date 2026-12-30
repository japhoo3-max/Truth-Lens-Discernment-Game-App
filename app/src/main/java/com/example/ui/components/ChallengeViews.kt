package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import com.example.core.model.*
import com.example.ui.theme.*

// ---------------------------------------------------------
// Level 1: Multiple Choice View
// ---------------------------------------------------------
@Composable
fun MultipleChoiceChallengeView(
    options: List<ChallengeOption>,
    selectedOptionId: String?,
    onSelectOption: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Which option best identifies the central claim?",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )

        options.forEach { option ->
            val isSelected = selectedOptionId == option.id
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectOption(option.id) }
                    .testTag("option_${option.id}"),
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) LensCardElevated else LensCardBackground,
                border = BorderStroke(
                    1.2.dp,
                    if (isSelected) AmberIllumination else LensBorder.copy(alpha = 0.6f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) AmberIllumination else ChipUnselected,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = option.id,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) MidnightNavy else AmberIllumination,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = option.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isSelected) TextPrimary else TextSecondary,
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )

                    RadioButton(
                        selected = isSelected,
                        onClick = { onSelectOption(option.id) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = AmberIllumination,
                            unselectedColor = TextMuted
                        )
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------
// Level 2: Claim Classification View
// ---------------------------------------------------------
@Composable
fun ClaimClassificationChallengeView(
    statements: List<StatementItem>,
    userClassifications: Map<String, StatementClassification>,
    onClassifyStatement: (statementId: String, classification: StatementClassification) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Classify Each Statement by Its Epistemic Nature:",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )

        statements.forEachIndexed { index, item ->
            val userSelected = userClassifications[item.id]

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("statement_card_${item.id}"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "STATEMENT ${index + 1} OF ${statements.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureCyan,
                            fontWeight = FontWeight.Bold
                        )

                        if (userSelected != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = ApertureMuted.copy(alpha = 0.4f),
                                border = BorderStroke(0.6.dp, ApertureCyan)
                            ) {
                                Text(
                                    text = userSelected.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApertureCyan,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "“${item.statement}”",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Classification Chips Grid
                    val categories = listOf(
                        StatementClassification.CLAIM,
                        StatementClassification.OPINION,
                        StatementClassification.OBSERVATION,
                        StatementClassification.QUESTION,
                        StatementClassification.INFERENCE,
                        StatementClassification.UNKNOWN
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.chunked(3).forEach { rowList ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowList.forEach { classification ->
                                    val isCurrent = userSelected == classification
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                onClassifyStatement(item.id, classification)
                                            }
                                            .testTag("${item.id}_chip_${classification.name}"),
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isCurrent) AmberIllumination.copy(alpha = 0.25f) else ChipUnselected,
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (isCurrent) AmberIllumination else LensBorder.copy(alpha = 0.4f)
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = classification.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isCurrent) AmberIllumination else TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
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
    }
}

// ---------------------------------------------------------
// Level 3: Claim Peel View
// ---------------------------------------------------------
@Composable
fun ClaimPeelChallengeView(
    peelItems: List<ClaimPeelItem>,
    selectedBridgeId: String?,
    onSelectBridge: (String) -> Unit,
    revealedLayers: Set<String>,
    onToggleRevealLayer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardElevated),
            border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Peel",
                        tint = ApertureCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "PEEL THE COMPOSITE ARGUMENT",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap layers to deconstruct the claim. Then identify which layer represents the crucial unstated bridge assumption.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        peelItems.forEachIndexed { index, item ->
            val isBridge = selectedBridgeId == item.id
            val isRevealed = revealedLayers.contains(item.id)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleRevealLayer(item.id) }
                    .testTag("peel_layer_${item.id}"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isBridge) LensCardElevated else LensCardBackground
                ),
                border = BorderStroke(
                    1.2.dp,
                    if (isBridge) AmberIllumination else LensBorder
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isBridge) AmberIllumination else ChipUnselected,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isBridge) MidnightNavy else TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Text(
                                text = "Layer ${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isBridge) AmberIllumination else TextMuted,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Select as Bridge Button
                        OutlinedButton(
                            onClick = { onSelectBridge(item.id) },
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("select_bridge_${item.id}"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isBridge) AmberIllumination.copy(alpha = 0.2f) else Color.Transparent
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isBridge) AmberIllumination else LensBorder
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = if (isBridge) "Selected Bridge" else "Mark as Bridge",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isBridge) AmberIllumination else TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        fontWeight = if (isBridge) FontWeight.SemiBold else FontWeight.Normal
                    )

                    AnimatedVisibility(visible = isRevealed) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = LensBorder.copy(alpha = 0.5f), thickness = 0.8.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.isBridgeAssumption) AmberGlow else TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------
// Level 4: Words Matter View (Term Highlighting & Clarification)
// ---------------------------------------------------------
@Composable
fun WordsMatterChallengeView(
    data: WordsMatterData,
    highlightedTermIds: Set<String>,
    termClarifications: Map<String, TermClarificationCategory>,
    selectedCompetingMeanings: Set<String>,
    followUpOptionId: String?,
    onToggleHighlightTerm: (String) -> Unit,
    onSetTermClarification: (String, TermClarificationCategory) -> Unit,
    onToggleCompetingMeaning: (String) -> Unit,
    onSelectFollowUpOption: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Step 1: Term Highlighting Instruction Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardElevated),
            border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Highlight,
                        contentDescription = "Highlight Terms",
                        tint = AmberIllumination,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "STEP 1: IDENTIFY AMBIGUOUS TERMS",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap words or expressions carrying heavy theological weight to highlight them for clarification:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Accessible Term Selection Chips Flow
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Claim Terminology Explorer:",
                    style = MaterialTheme.typography.labelMedium,
                    color = ApertureCyan,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Interactive term chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    data.selectableTerms.forEach { item ->
                        val isHighlighted = highlightedTermIds.contains(item.id)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleHighlightTerm(item.id) }
                                .testTag("term_chip_${item.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isHighlighted) LensCardElevated else ChipUnselected,
                            border = BorderStroke(
                                1.2.dp,
                                if (isHighlighted) AmberIllumination else LensBorder.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isHighlighted) Icons.Default.Check else Icons.Default.Highlight,
                                        contentDescription = if (isHighlighted) "Highlighted" else "Not highlighted",
                                        tint = if (isHighlighted) AmberIllumination else TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "“${item.term}”",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isHighlighted) AmberIllumination else TextPrimary,
                                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isHighlighted) AmberIllumination.copy(alpha = 0.2f) else Color.Transparent
                                ) {
                                    Text(
                                        text = if (isHighlighted) "Examining" else "Tap to examine",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isHighlighted) AmberGlow else TextMuted,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // If highlighted, show clarification category question
                        if (isHighlighted) {
                            val selectedCat = termClarifications[item.id]
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, bottom = 4.dp)
                                    .testTag("clarification_box_${item.id}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = DeepSlate),
                                border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "What would you need to clarify about “${item.term}”?",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))

                                    TermClarificationCategory.entries.forEach { cat ->
                                        val isCatSelected = selectedCat == cat
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 3.dp)
                                                .clickable { onSetTermClarification(item.id, cat) }
                                                .testTag("clarification_${item.id}_${cat.name}"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = isCatSelected,
                                                onClick = { onSetTermClarification(item.id, cat) },
                                                colors = RadioButtonDefaults.colors(
                                                    selectedColor = ApertureCyan,
                                                    unselectedColor = TextMuted
                                                ),
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = cat.label,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isCatSelected) ApertureCyan else TextSecondary,
                                                fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = item.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Step 2: Competing Meanings of "Divine Nature"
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
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "Competing Interpretations",
                        tint = ApertureCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "STEP 2: COMPETING MEANINGS OF “DIVINE NATURE”",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Notice how one phrase can represent four completely different theological worldviews:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                data.competingMeaningsOfDivineNature.forEach { meaning ->
                    val isMeaningSelected = selectedCompetingMeanings.contains(meaning.id)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onToggleCompetingMeaning(meaning.id) }
                            .testTag("meaning_card_${meaning.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isMeaningSelected) LensCardElevated else DeepSlate,
                        border = BorderStroke(
                            1.dp,
                            if (isMeaningSelected) ApertureCyan else LensBorder.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = meaning.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isMeaningSelected) ApertureCyan else AmberIllumination,
                                    fontWeight = FontWeight.Bold
                                )
                                Checkbox(
                                    checked = isMeaningSelected,
                                    onCheckedChange = { onToggleCompetingMeaning(meaning.id) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = ApertureCyan,
                                        uncheckedColor = TextMuted
                                    ),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = meaning.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Context: ${meaning.traditionOrContext}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // Step 3: Follow-Up Discernment Question
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.2.dp, AmberIllumination.copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "STEP 3: DISCERNMENT CONCLUSION",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = data.followUpQuestion,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                data.followUpOptions.forEach { opt ->
                    val isOptSelected = followUpOptionId == opt.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onSelectFollowUpOption(opt.id) }
                            .testTag("follow_up_option_${opt.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isOptSelected) LensCardElevated else DeepSlate,
                        border = BorderStroke(
                            1.dp,
                            if (isOptSelected) AmberIllumination else LensBorder.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isOptSelected,
                                onClick = { onSelectFollowUpOption(opt.id) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = AmberIllumination,
                                    unselectedColor = TextMuted
                                )
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = opt.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isOptSelected) TextPrimary else TextSecondary,
                                fontWeight = if (isOptSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------
// Level 5: Evidence or Assertion View (Card Sorting)
// ---------------------------------------------------------
@Composable
fun EvidenceOrAssertionChallengeView(
    data: EvidenceOrAssertionData,
    cardCategoryMap: Map<String, EvidenceCardCategory>,
    followUpAnswers: Map<String, String>,
    onCategorizeCard: (cardId: String, category: EvidenceCardCategory) -> Unit,
    onAnswerFollowUp: (questionId: String, optionId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Instructions
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardElevated),
            border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Sort Cards",
                        tint = ApertureCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "SORT STATEMENTS: EVIDENCE VS. ASSERTION",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap category pills on each card to sort. Distinguish checkable textual evidence from conclusions or broad assertions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Cards A through F
        data.cards.forEach { card ->
            val selectedCategory = cardCategoryMap[card.id]

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("evidence_card_${card.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(
                    1.2.dp,
                    if (selectedCategory != null) AmberIllumination.copy(alpha = 0.8f) else LensBorder
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = card.cardCode,
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberIllumination,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        if (card.scriptureReference != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ApertureMuted.copy(alpha = 0.35f),
                                border = BorderStroke(0.8.dp, ApertureCyan.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = card.scriptureReference,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApertureCyan,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "“${card.statement}”",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Select Category:",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // 5 Category Selector Pills
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        EvidenceCardCategory.entries.chunked(2).forEach { rowList ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowList.forEach { category ->
                                    val isSelected = selectedCategory == category
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onCategorizeCard(card.id, category) }
                                            .testTag("cat_pill_${card.id}_${category.name}"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) AmberIllumination.copy(alpha = 0.25f) else ChipUnselected,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) AmberIllumination else LensBorder.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = category.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) AmberIllumination else TextSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                                if (rowList.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Follow-Up Evidence Strength Questions
        data.followUpQuestions.forEach { followUp ->
            val selectedOption = followUpAnswers[followUp.id]

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("follow_up_card_${followUp.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "EVIDENCE EVALUATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = followUp.question,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    followUp.options.forEach { opt ->
                        val isSelected = selectedOption == opt.id
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onAnswerFollowUp(followUp.id, opt.id) }
                                .testTag("opt_${followUp.id}_${opt.id}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) LensCardElevated else DeepSlate,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) AmberIllumination else LensBorder.copy(alpha = 0.5f)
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
                                    onClick = { onAnswerFollowUp(followUp.id, opt.id) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = AmberIllumination,
                                        unselectedColor = TextMuted
                                    )
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = opt.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------
// Level 6: Context Matters View (4 Context Layers)
// ---------------------------------------------------------
@Composable
fun ContextMattersChallengeView(
    data: ContextMattersData,
    currentLayer: ContextLayerType,
    inspectedLayers: Set<ContextLayerType>,
    selectedDetailIds: Set<String>,
    selectedComparisonId: String?,
    onSelectLayer: (ContextLayerType) -> Unit,
    onToggleDetail: (String) -> Unit,
    onSelectComparison: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeLayerInfo = data.layers.find { it.layerType == currentLayer } ?: data.layers.first()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Central Question Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardElevated),
            border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "TARGET PASSAGE: ${data.scriptureCitation}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = data.centralQuestion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // 4 Context Layer Selector Tabs
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "EXPLORE THE 4 CONTEXT LAYERS:",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ContextLayerType.entries.forEach { layer ->
                        val isSelected = currentLayer == layer
                        val isInspected = inspectedLayers.contains(layer)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectLayer(layer) }
                                .testTag("context_tab_${layer.name}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) AmberIllumination else if (isInspected) LensCardElevated else ChipUnselected,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) AmberGlow else LensBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = layer.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) MidnightNavy else if (isInspected) ApertureCyan else TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = LensBorder, thickness = 0.8.dp)
                Spacer(modifier = Modifier.height(14.dp))

                // Active Layer Inspector Display
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = activeLayerInfo.reference,
                        style = MaterialTheme.typography.titleMedium,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = DeepSlate,
                        border = BorderStroke(0.6.dp, LensBorder)
                    ) {
                        Text(
                            text = activeLayerInfo.sourceAttribution,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DeepSlate,
                    border = BorderStroke(0.8.dp, LensBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = activeLayerInfo.textOrSummary,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                lineHeight = 22.sp
                            ),
                            color = TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "LITERARY & THEOLOGICAL INSIGHT",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = activeLayerInfo.literaryInsight,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    lineHeight = 20.sp
                )
            }
        }

        // Section: Context Details Identification
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "WHICH CONTEXTUAL DETAILS HELP INTERPRET THE COMMAND?",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Select all observations that are grounded in the actual context:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(12.dp))

                data.contextualDetails.forEach { detail ->
                    val isChecked = selectedDetailIds.contains(detail.id)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onToggleDetail(detail.id) }
                            .testTag("detail_item_${detail.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isChecked) LensCardElevated else DeepSlate,
                        border = BorderStroke(
                            1.dp,
                            if (isChecked) ApertureCyan else LensBorder.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { onToggleDetail(detail.id) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = ApertureCyan,
                                    uncheckedColor = TextMuted
                                )
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = detail.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isChecked) TextPrimary else TextSecondary,
                                fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Section: Context Comparison
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.2.dp, AmberIllumination.copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "CONTEXT COMPARISON",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = data.comparisonPrompt,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                data.comparisonOptions.forEach { opt ->
                    val isSelected = selectedComparisonId == opt.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onSelectComparison(opt.id) }
                            .testTag("comparison_opt_${opt.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) LensCardElevated else DeepSlate,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) AmberIllumination else LensBorder.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onSelectComparison(opt.id) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = AmberIllumination,
                                        unselectedColor = TextMuted
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = opt.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) AmberIllumination else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = opt.statement,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(start = 32.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

