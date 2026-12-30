package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.data.CampaignDataProvider
import com.example.core.model.PlayerProgress
import com.example.ui.theme.*

@Composable
fun CampaignScreen(
    progress: PlayerProgress,
    onSelectLevel: (Int) -> Unit,
    onViewCompletionSummary: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val levels = CampaignDataProvider.campaignLevels
    val isCampaignCompleted = progress.completedLevelNumbers.size >= 12

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top App Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("campaign_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Home",
                        tint = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column {
                    Text(
                        text = "LEARN TO SEE",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 1.sp
                        ),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isCampaignCompleted) "Campaign One Complete • Berean Tier" else "Campaign One • 12 Levels of Discernment",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberIllumination
                    )
                }
            }
        }

        // Completion Celebratory Banner
        if (isCampaignCompleted) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onViewCompletionSummary() }
                        .testTag("campaign_completed_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                    border = BorderStroke(1.2.dp, DiscernmentEmerald)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = DiscernmentEmerald,
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    text = "YOU COMPLETED LEARN TO SEE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DiscernmentEmerald,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Tap to view Campaign Summary",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = DiscernmentEmerald
                        )
                    }
                }
            }
        }

        // Subtitle Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Foundations of Careful Discernment",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Move progressively from isolating the proposition to testing evidence, peeling assumptions, and transferring independent discernment.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // 12 Levels
        items(levels) { level ->
            val isUnlocked = level.levelNumber <= progress.highestUnlockedLevel || level.isAvailableByDefault
            val isCompleted = progress.completedLevelNumbers.contains(level.levelNumber)
            val isMastered = progress.masteredLevelNumbers.contains(level.levelNumber)
            val score = progress.levelScores[level.levelNumber]

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = isUnlocked) { onSelectLevel(level.levelNumber) }
                    .testTag("campaign_level_${level.levelNumber}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        isMastered -> LensCardElevated
                        isUnlocked -> LensCardBackground
                        else -> ChipUnselected.copy(alpha = 0.4f)
                    }
                ),
                border = BorderStroke(
                    1.dp,
                    when {
                        isMastered -> AmberIllumination
                        isCompleted -> DiscernmentEmerald.copy(alpha = 0.7f)
                        isUnlocked -> LensBorder
                        else -> LensBorder.copy(alpha = 0.3f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Level Number Lens Badge
                    Surface(
                        modifier = Modifier.size(46.dp),
                        shape = CircleShape,
                        color = when {
                            isMastered -> AmberIllumination
                            isCompleted -> DiscernmentEmerald
                            isUnlocked -> LensCardElevated
                            else -> ChipUnselected
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isMastered -> AmberGlow
                                isCompleted -> DiscernmentEmerald
                                isUnlocked -> ApertureCyan.copy(alpha = 0.5f)
                                else -> TextMuted.copy(alpha = 0.3f)
                            }
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (!isUnlocked) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Locked",
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else if (isMastered) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "Mastered",
                                    tint = MidnightNavy,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else if (isCompleted) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Completed",
                                    tint = MidnightNavy,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = "${level.levelNumber}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "LEVEL ${level.levelNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isUnlocked) AmberIllumination else TextMuted,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isUnlocked) ApertureMuted.copy(alpha = 0.3f) else Color.Transparent
                            ) {
                                Text(
                                    text = level.skill.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUnlocked) ApertureCyan else TextMuted,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = level.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isUnlocked) TextPrimary else TextMuted,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = level.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isUnlocked) TextSecondary else TextMuted,
                            fontSize = 12.sp
                        )
                    }

                    if (isCompleted && score != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LensCardElevated
                        ) {
                            Text(
                                text = "$score XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMastered) AmberIllumination else DiscernmentEmerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
