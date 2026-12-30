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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.FeedbackResult
import com.example.core.model.TransferTestEvaluationBreakdown
import com.example.ui.theme.*

@Composable
fun FeedbackDisplay(
    feedback: FeedbackResult,
    levelNumber: Int,
    onSaveFeedbackFeeling: (String) -> Unit,
    onFlagConcern: (type: String, desc: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFeeling by remember { mutableStateOf<String?>(null) }
    var showFlagDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header with Score and Calibration
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (feedback.isMastered) "DISCERNMENT MASTERED" else "INVESTIGATION COMPLETE",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (feedback.isMastered) AmberIllumination else ApertureCyan,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Level $levelNumber Evaluation",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (feedback.isMastered) AmberIllumination.copy(alpha = 0.2f) else ApertureMuted.copy(alpha = 0.3f),
                        border = BorderStroke(1.dp, if (feedback.isMastered) AmberIllumination else ApertureCyan)
                    ) {
                        Text(
                            text = "${feedback.scoreEarned} XP",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (feedback.isMastered) AmberIllumination else ApertureCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                if (feedback.confidenceFeedback != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = DeepSlate,
                        border = BorderStroke(0.8.dp, LensBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = "Calibration",
                                tint = ApertureCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = feedback.confidenceFeedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Multi-dimensional Transfer Test Breakdown (when present)
        if (feedback.transferBreakdown != null) {
            TransferTestBreakdownCard(breakdown = feedback.transferBreakdown)
        }

        // Section 1: WHAT YOU SAW
        FeedbackSectionCard(
            title = "WHAT YOU SAW",
            content = feedback.whatYouSaw,
            icon = Icons.Default.CheckCircle,
            accentColor = DiscernmentEmerald,
            tag = "feedback_what_you_saw"
        )

        // Section 2: WHAT YOU MISSED
        FeedbackSectionCard(
            title = "WHAT YOU MISSED",
            content = feedback.whatYouMissed,
            icon = Icons.Default.Search,
            accentColor = AmberIllumination,
            tag = "feedback_what_you_missed"
        )

        // Section 3: WHY IT MATTERS
        FeedbackSectionCard(
            title = "WHY IT MATTERS",
            content = feedback.whyItMatters,
            icon = Icons.Default.Psychology,
            accentColor = ApertureCyan,
            tag = "feedback_why_it_matters"
        )

        // Section 4: TRY THIS NEXT
        FeedbackSectionCard(
            title = "TRY THIS NEXT",
            content = feedback.tryThisNext,
            icon = Icons.Default.ArrowForward,
            accentColor = AmberGlow,
            tag = "feedback_try_this_next"
        )

        // Learning Point Banner
        if (feedback.learningPoint.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardElevated),
                border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = "Core Learning Point",
                        tint = AmberIllumination,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "CORE DISCERNMENT PRINCIPLE",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberIllumination,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = feedback.learningPoint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // "HOW DID THIS FEEL?" Feedback Selector
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DeepSlate),
            border = BorderStroke(0.8.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "HOW DID THIS FEEL?",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                val feelings = listOf(
                    "Helpful", "Unclear", "Too Easy", "Too Difficult",
                    "Incomplete", "Possibly Incorrect", "Biased", "I Disagree", "Needs Source"
                )

                // Render in wrapping rows
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    feelings.chunked(3).forEach { rowFeelings ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowFeelings.forEach { feeling ->
                                val isSelected = selectedFeeling == feeling
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            selectedFeeling = feeling
                                            onSaveFeedbackFeeling(feeling)
                                        }
                                        .testTag("feeling_$feeling"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) AmberIllumination.copy(alpha = 0.25f) else ChipUnselected,
                                    border = BorderStroke(0.8.dp, if (isSelected) AmberIllumination else LensBorder.copy(alpha = 0.4f))
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = feeling,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) AmberIllumination else TextSecondary,
                                            fontSize = 10.5.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Flag content button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { showFlagDialog = true },
                        modifier = Modifier.testTag("flag_content_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Flag,
                            contentDescription = "Flag concern",
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Flag Content Concern",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }
    }

    if (showFlagDialog) {
        FlagConcernDialog(
            levelNumber = levelNumber,
            onFlag = { type, note ->
                onFlagConcern(type, note)
                showFlagDialog = false
            },
            onDismiss = { showFlagDialog = false }
        )
    }
}

@Composable
private fun FeedbackSectionCard(
    title: String,
    content: String,
    icon: ImageVector,
    accentColor: Color,
    tag: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = LensCardBackground),
        border = BorderStroke(1.dp, LensBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
private fun FlagConcernDialog(
    levelNumber: Int,
    onFlag: (type: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedConcern by remember { mutableStateOf("Scripture Concern") }
    var note by remember { mutableStateOf("") }

    val concerns = listOf(
        "Scripture Concern",
        "Source Concern",
        "Theological Concern",
        "Bias Concern",
        "Technical Error",
        "Other"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Flag Content for Review",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Truth Lens holds itself to rigorous biblical and scholarly standards. Select concern type:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                concerns.forEach { concern ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedConcern = concern },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedConcern == concern,
                            onClick = { selectedConcern = concern },
                            colors = RadioButtonDefaults.colors(selectedColor = AmberIllumination)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = concern, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Details (optional)", color = TextMuted) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AmberIllumination,
                        unfocusedBorderColor = LensBorder
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onFlag(selectedConcern, note) },
                colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy)
            ) {
                Text("Submit Flag")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextMuted)
            }
        },
        containerColor = DeepSlate
    )
}

@Composable
fun TransferTestBreakdownCard(breakdown: TransferTestEvaluationBreakdown) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("transfer_test_breakdown_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = LensCardBackground),
        border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FactCheck,
                    contentDescription = "Independent Assessment Breakdown",
                    tint = ApertureCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "TRANSFER TEST MULTI-DIMENSIONAL EVALUATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            // 1. Structural Completeness
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DeepSlate,
                border = BorderStroke(0.8.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "1. Structural Completeness",
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberIllumination,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${breakdown.completedSectionsCount}/8 Sections",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (breakdown.completedSectionsCount >= 7) DiscernmentEmerald else AmberIllumination,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = breakdown.structuralCompletionSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // 2. Reasoning Indicators
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DeepSlate,
                border = BorderStroke(0.8.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "2. Observable Discernment Indicators",
                        style = MaterialTheme.typography.titleSmall,
                        color = DiscernmentEmerald,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (breakdown.reasoningIndicators.isEmpty()) {
                        Text(
                            text = "No observable reasoning indicators identified in input.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    } else {
                        breakdown.reasoningIndicators.forEach { indicator ->
                            Row(
                                modifier = Modifier.padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Identified",
                                    tint = DiscernmentEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = indicator,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // 3. Evaluation Limitations Disclaimer
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = LensCardElevated,
                border = BorderStroke(0.8.dp, LensBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Transparent Limitations",
                        tint = ApertureCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "3. Evaluation Scope & Limitations",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = breakdown.evaluationLimitationsDisclaimer,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // 4. Self-Calibration
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DeepSlate,
                border = BorderStroke(0.8.dp, LensBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = "Self-Calibration Feedback",
                        tint = AmberGlow,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "4. Epistemic Humility & Calibration",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGlow,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = breakdown.selfCalibrationFeedback,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
