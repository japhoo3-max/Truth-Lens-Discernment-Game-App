package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.model.ConfidenceLevel
import com.example.core.model.IDontKnowReason
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

@Composable
fun ConfidenceCalibrationDialog(
    selectedConfidence: ConfidenceLevel?,
    isDontKnowSelected: Boolean,
    selectedDontKnowReason: IDontKnowReason?,
    onSelectConfidence: (ConfidenceLevel) -> Unit,
    onSelectDontKnow: (IDontKnowReason) -> Unit,
    onSubmitAssessment: () -> Unit,
    onDismiss: () -> Unit
) {
    var showDontKnowReasons by remember { mutableStateOf(isDontKnowSelected) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .testTag("confidence_dialog"),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = DeepSlate),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = "Calibration",
                        tint = ApertureCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Calibrate Your Conviction",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "A discerner tests not only the claim, but their own certainty. How confident are you in your assessment?",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 6.dp, bottom = 16.dp)
                )

                // 5-point confidence scale
                ConfidenceLevel.entries.forEach { level ->
                    val isSelected = !isDontKnowSelected && selectedConfidence == level
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                showDontKnowReasons = false
                                onSelectConfidence(level)
                            }
                            .testTag("confidence_option_${level.score}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) LensCardElevated else LensCardBackground,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) AmberIllumination else LensBorder.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) AmberIllumination else ChipUnselected,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = level.score.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) MidnightNavy else TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Text(
                                    text = level.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) AmberIllumination else TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }

                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    showDontKnowReasons = false
                                    onSelectConfidence(level)
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = AmberIllumination,
                                    unselectedColor = TextMuted
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = LensBorder, thickness = 0.8.dp)
                Spacer(modifier = Modifier.height(14.dp))

                // "I DON'T KNOW YET" Option
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showDontKnowReasons = true
                        }
                        .testTag("dont_know_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDontKnowSelected) LensCardElevated else ChipUnselected,
                    border = BorderStroke(
                        1.dp,
                        if (isDontKnowSelected) DiscernmentEmerald else ApertureCyan.copy(alpha = 0.4f)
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
                                Icon(
                                    imageVector = Icons.Default.HelpOutline,
                                    contentDescription = "I Don't Know Yet",
                                    tint = if (isDontKnowSelected) DiscernmentEmerald else ApertureCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "I DON'T KNOW YET",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isDontKnowSelected) DiscernmentEmerald else ApertureCyan,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            }

                            RadioButton(
                                selected = isDontKnowSelected,
                                onClick = { showDontKnowReasons = true },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = DiscernmentEmerald,
                                    unselectedColor = TextMuted
                                )
                            )
                        }

                        Text(
                            text = "A valid discernment choice when evidence is incomplete or ambiguous. Earns discernment credit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                if (showDontKnowReasons) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Why is a conclusion premature?",
                        style = MaterialTheme.typography.labelMedium,
                        color = DiscernmentEmerald,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    IDontKnowReason.entries.forEach { reason ->
                        val isReasonSelected = isDontKnowSelected && selectedDontKnowReason == reason
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { onSelectDontKnow(reason) }
                                .testTag("reason_${reason.name}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isReasonSelected) LensCardBackground else Color.Transparent,
                            border = BorderStroke(
                                0.8.dp,
                                if (isReasonSelected) DiscernmentEmerald else LensBorder.copy(alpha = 0.4f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isReasonSelected,
                                    onClick = { onSelectDontKnow(reason) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = DiscernmentEmerald,
                                        unselectedColor = TextMuted
                                    ),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = reason.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isReasonSelected) DiscernmentEmerald else TextPrimary,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = reason.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Submit button
                val canSubmit = (selectedConfidence != null && !isDontKnowSelected) ||
                        (isDontKnowSelected && selectedDontKnowReason != null)

                Button(
                    onClick = onSubmitAssessment,
                    enabled = canSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_assessment_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberIllumination,
                        contentColor = MidnightNavy,
                        disabledContainerColor = LensBorder,
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Complete Evaluation",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
