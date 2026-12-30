package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.DiscernmentSkill
import com.example.core.model.PlayerProgress
import com.example.core.model.ProgressionTier
import com.example.ui.components.LensApertureVisual
import com.example.ui.theme.*

@Composable
fun CampaignCompletedScreen(
    progress: PlayerProgress,
    onOpenAtlas: () -> Unit,
    onRevisitCampaign: () -> Unit,
    onStartDailyBerean: () -> Unit,
    onBackHome: () -> Unit,
    onOpenDeepLensDossier: () -> Unit = {},
    onOpenNotebook: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBackHome() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Aperture Visual & Celebration
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                LensApertureVisual(sizeDp = 110.dp)
                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = AmberIllumination.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, AmberIllumination)
                ) {
                    Text(
                        text = "CAMPAIGN ONE COMPLETE",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "YOU HAVE COMPLETED\nLEARN TO SEE",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FontFamily.Serif,
                        lineHeight = 34.sp
                    ),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "You have advanced through all 12 discernment levels and tested propositions across text, context, assumption, and evidence.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Berean Tier Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, DiscernmentEmerald.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DiscernmentEmerald.copy(alpha = 0.15f),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = DiscernmentEmerald,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Column {
                        Text(
                            text = "STATUS ATTAINED",
                            style = MaterialTheme.typography.labelSmall,
                            color = DiscernmentEmerald,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Berean Discerner",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "“They examined the Scriptures daily to see if these things were so.” (Acts 17:11)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        // Summary Statistics Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = LensCardElevated),
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "12 / 12",
                            style = MaterialTheme.typography.headlineSmall,
                            color = AmberIllumination,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Levels Completed",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = LensCardElevated),
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "10",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ApertureCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Core Skills Mastered",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = LensCardElevated),
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${progress.totalDiscernmentXP} XP",
                            style = MaterialTheme.typography.headlineSmall,
                            color = DiscernmentEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Discernment Points",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Core Takeaway Quote Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, AmberIllumination)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = AmberIllumination,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "THE GOAL IS NOT TO ALWAYS HAVE AN ANSWER. THE GOAL IS TO KNOW HOW TO TEST ONE.",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Serif,
                            lineHeight = 24.sp
                        ),
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "True discernment pairs unshakeable biblical conviction with profound intellectual humility.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Skills Recap Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "DISCERNMENT SKILLS MASTERED",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val skills = listOf(
                        "1. Claim Clarity" to "Isolating the exact proposition being argued.",
                        "2. Statement Sorting" to "Distinguishing claims, opinions, observations, and inferences.",
                        "3. Claim Peeling" to "Unpacking multi-layered compound assertions.",
                        "4. Words Matter" to "Clarifying ambiguous definitions and theological vocabulary.",
                        "5. Evidence or Assertion" to "Inspecting verifiable data versus unsupported assertions.",
                        "6. Context Matters" to "Examining verse, paragraph, discourse, and canon.",
                        "7. Find the Assumption" to "Uncovering unstated logical bridges.",
                        "8. Build the Argument" to "Testing structural validity and premise soundness.",
                        "9. Steelman Fairness" to "Representing opposing positions fairly before challenging.",
                        "10. Countercase" to "Addressing the actual argument rather than attacking persons.",
                        "11. Reverse the Lens" to "Testing claims against expected historical evidence.",
                        "12. Independent Transfer" to "Applying the full loop without scaffolding in the wild."
                    )

                    skills.forEach { (title, desc) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = DiscernmentEmerald,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(top = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Next Action Buttons
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Deep Lens Handoff Card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("completion_deep_lens_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                    border = BorderStroke(1.dp, ApertureCyan)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ApertureCyan.copy(alpha = 0.15f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.TravelExplore,
                                        contentDescription = null,
                                        tint = ApertureCyan,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "DEEP LENS INVESTIGATION",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApertureCyan,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Continue Examining Your Claim",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = "Review and export your Level 12 claim investigation as a portable, provenance-tracked dossier for scholarly study or personal research.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        Button(
                            onClick = onOpenDeepLensDossier,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("completion_deep_lens_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ApertureCyan,
                                contentColor = MidnightNavy
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TravelExplore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "INVESTIGATE MORE DEEPLY",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenNotebook,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("completion_berean_notebook_button"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = AmberIllumination
                    ),
                    border = BorderStroke(1.dp, AmberIllumination),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CollectionsBookmark,
                        contentDescription = null,
                        tint = AmberIllumination,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Berean Notebook Archive", color = AmberIllumination, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onStartDailyBerean,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("completion_daily_berean_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberIllumination,
                        contentColor = MidnightNavy
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Practice Daily Berean", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenAtlas,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("completion_open_atlas_button"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = TextPrimary
                    ),
                    border = BorderStroke(1.dp, ApertureCyan),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoStories,
                        contentDescription = null,
                        tint = ApertureCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Explore Knowledge Atlas", color = ApertureCyan)
                }

                OutlinedButton(
                    onClick = onRevisitCampaign,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("completion_revisit_campaign_button"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = TextSecondary
                    ),
                    border = BorderStroke(1.dp, LensBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Revisit Any Level")
                }

                TextButton(
                    onClick = onBackHome,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("completion_back_home_button")
                ) {
                    Text("Return to Home Screen", color = TextMuted)
                }
            }
        }
    }
}
