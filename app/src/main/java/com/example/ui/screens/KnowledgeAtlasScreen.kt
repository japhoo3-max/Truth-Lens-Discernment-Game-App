package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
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
import com.example.core.data.CampaignDataProvider
import com.example.core.model.AtlasConcept
import com.example.core.model.RelationType
import com.example.ui.theme.*

@Composable
fun KnowledgeAtlasScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val concepts = CampaignDataProvider.atlasConcepts
    var expandedConceptId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("atlas_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "KNOWLEDGE ATLAS",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 1.sp
                        ),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Concept Mapping & Theological Context",
                        style = MaterialTheme.typography.bodySmall,
                        color = ApertureCyan
                    )
                }
            }
        }

        // "Proximity Is Not Proof" Axiom Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardElevated),
                border = BorderStroke(1.2.dp, AmberIllumination.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Axiom",
                        tint = AmberIllumination,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "ATLAS AXIOM: PROXIMITY IS NOT PROOF",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberIllumination,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "When esoteric or modern teachings borrow biblical words (like 'Christ' or 'Spirit'), superficial similarity does not prove theological identity. Always inspect the underlying definitions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }

        items(concepts) { concept ->
            val isExpanded = expandedConceptId == concept.id

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        expandedConceptId = if (isExpanded) null else concept.id
                    }
                    .testTag("atlas_concept_${concept.id}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isExpanded) LensCardElevated else LensCardBackground
                ),
                border = BorderStroke(
                    1.dp,
                    if (isExpanded) ApertureCyan else LensBorder
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MenuBook,
                                contentDescription = "Concept",
                                tint = if (isExpanded) AmberIllumination else ApertureCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = concept.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ApertureMuted.copy(alpha = 0.3f)
                        ) {
                            Text(
                                text = concept.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = ApertureCyan,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = concept.shortSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    AnimatedVisibility(visible = isExpanded) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = LensBorder, thickness = 0.8.dp)
                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = concept.fullContext,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                lineHeight = 20.sp
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "CONCEPT RELATIONSHIPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberIllumination,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            concept.relations.forEach { rel ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    color = DeepSlate,
                                    border = BorderStroke(0.6.dp, LensBorder)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = rel.targetConcept,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = when (rel.relationType) {
                                                    RelationType.CONTRASTS_WITH -> DiscernmentCoral.copy(alpha = 0.2f)
                                                    RelationType.RELATED -> DiscernmentEmerald.copy(alpha = 0.2f)
                                                    else -> AmberIllumination.copy(alpha = 0.2f)
                                                }
                                            ) {
                                                Text(
                                                    text = rel.relationType.label.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = when (rel.relationType) {
                                                        RelationType.CONTRASTS_WITH -> DiscernmentCoral
                                                        RelationType.RELATED -> DiscernmentEmerald
                                                        else -> AmberIllumination
                                                    },
                                                    fontSize = 9.sp,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = rel.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            fontSize = 11.5.sp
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
