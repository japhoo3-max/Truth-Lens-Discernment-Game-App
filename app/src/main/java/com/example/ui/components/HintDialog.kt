package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.model.HintDefinition
import com.example.ui.theme.*

@Composable
fun HintDialog(
    hints: HintDefinition,
    unlockedHintTier: Int, // 0 = none unlocked, 1 = hint 1, 2 = hint 2, 3 = hint 3
    onUnlockNextHint: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("hint_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DeepSlate),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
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
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = "Hint",
                            tint = AmberIllumination,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Discernment Hints",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("close_hint_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = TextMuted
                        )
                    }
                }

                Text(
                    text = "Hints guide your observation without substituting for independent reasoning.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )

                // Hint 1: Question
                HintTierCard(
                    tierNumber = 1,
                    title = "Hint 1: Guiding Question",
                    description = hints.level1Question,
                    isUnlocked = unlockedHintTier >= 1,
                    tag = "hint_tier_1"
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Hint 2: Direction
                HintTierCard(
                    tierNumber = 2,
                    title = "Hint 2: Skill Direction",
                    description = hints.level2Direction,
                    isUnlocked = unlockedHintTier >= 2,
                    tag = "hint_tier_2"
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Hint 3: Teaching
                HintTierCard(
                    tierNumber = 3,
                    title = "Hint 3: Core Teaching",
                    description = hints.level3Teaching,
                    isUnlocked = unlockedHintTier >= 3,
                    tag = "hint_tier_3"
                )

                Spacer(modifier = Modifier.height(18.dp))

                if (unlockedHintTier < 3) {
                    Button(
                        onClick = onUnlockNextHint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("unlock_hint_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LensCardElevated,
                            contentColor = AmberIllumination
                        ),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Reveal Hint ${unlockedHintTier + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("got_it_hint_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, LensBorder)
                    ) {
                        Text("Return to Investigation", color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun HintTierCard(
    tierNumber: Int,
    title: String,
    description: String,
    isUnlocked: Boolean,
    tag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
        shape = RoundedCornerShape(12.dp),
        color = if (isUnlocked) LensCardBackground else ChipUnselected.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (isUnlocked) AmberIllumination.copy(alpha = 0.4f) else LensBorder.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isUnlocked) AmberIllumination else TextMuted,
                    fontWeight = FontWeight.SemiBold
                )

                if (!isUnlocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Locked",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (isUnlocked) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    lineHeight = 20.sp
                )
            } else {
                Text(
                    text = "Unlock this hint to view deeper guidance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
    }
}
