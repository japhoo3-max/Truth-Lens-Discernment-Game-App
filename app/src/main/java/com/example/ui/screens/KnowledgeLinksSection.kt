package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.window.Dialog
import com.example.core.model.*
import com.example.ui.theme.*
import java.util.UUID

/**
 * Phase 11: Cross-Investigation Knowledge Links Section
 *
 * Implements Section 9:
 * - Allows linking this dossier to other investigations in the Berean Notebook.
 * - Explicit relationship types (Same passage, same theological claim, shared source, etc.).
 * - Displays safe unresolved-link state if target dossier is deleted.
 * - Does not auto-merge or corrupt archive records.
 */
@Composable
fun KnowledgeLinksSection(
    dossier: InvestigationDossier,
    availableDossiers: List<DossierArchiveSummary>,
    onAddLink: (InvestigationKnowledgeLink) -> Unit,
    onRemoveLink: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddLinkDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(16.dp)
            .testTag("knowledge_links_section")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CROSS-INVESTIGATION KNOWLEDGE LINKS",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 1.sp
                    ),
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Connect related investigations across your Berean Notebook without merging records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Button(
                onClick = { showAddLinkDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = ApertureBlue),
                modifier = Modifier.testTag("add_knowledge_link_button")
            ) {
                Icon(Icons.Default.AddLink, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Link", style = MaterialTheme.typography.labelSmall)
            }
        }

        Spacer(Modifier.height(14.dp))

        if (dossier.crossInvestigationLinks.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                shape = RoundedCornerShape(8.dp),
                color = LensCardBackground,
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("No cross-investigation links created yet.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Link this investigation to other dossiers in your Notebook (e.g. shared biblical passage, contradictory claims, shared source, or follow-up studies).",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                items(dossier.crossInvestigationLinks) { link ->
                    val isTargetAvailable = availableDossiers.any { it.id == link.targetDossierId }
                    KnowledgeLinkCard(
                        link = link,
                        isTargetAvailable = isTargetAvailable,
                        onDelete = { onRemoveLink(link.id) }
                    )
                }
            }
        }
    }

    if (showAddLinkDialog) {
        val candidates = availableDossiers.filter { it.id != dossier.id }
        AddLinkDialog(
            candidateDossiers = candidates,
            onDismiss = { showAddLinkDialog = false },
            onSave = { newLink ->
                onAddLink(newLink)
                showAddLinkDialog = false
            }
        )
    }
}

@Composable
private fun KnowledgeLinkCard(
    link: InvestigationKnowledgeLink,
    isTargetAvailable: Boolean,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().testTag("knowledge_link_card_${link.id}"),
        colors = CardDefaults.cardColors(containerColor = LensCardBackground),
        border = BorderStroke(1.dp, LensBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = ApertureCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = link.relationshipType.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove Link", tint = DiscernmentCoral)
                }
            }

            Spacer(Modifier.height(4.dp))
            if (isTargetAvailable) {
                Text(
                    text = "Target: \"${link.targetDossierTitle}\"",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = DiscernmentCoral.copy(alpha = 0.2f),
                    border = BorderStroke(0.5.dp, DiscernmentCoral)
                ) {
                    Text(
                        text = "[Unresolved Link: Target dossier deleted or unavailable]",
                        style = MaterialTheme.typography.labelSmall,
                        color = DiscernmentCoral,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "Original Target: \"${link.targetDossierTitle}\" (ID: ${link.targetDossierId.take(8)}...)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (link.explanation.isNotBlank()) {
                Text(
                    text = "Relationship: ${link.explanation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun AddLinkDialog(
    candidateDossiers: List<DossierArchiveSummary>,
    onDismiss: () -> Unit,
    onSave: (InvestigationKnowledgeLink) -> Unit
) {
    var selectedDossier by remember { mutableStateOf(candidateDossiers.firstOrNull()) }
    var relationshipType by remember { mutableStateOf(InvestigationLinkType.SAME_BIBLICAL_PASSAGE) }
    var explanation by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(12.dp),
            color = LensCardElevated,
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Link to Another Investigation", style = MaterialTheme.typography.titleSmall, color = ApertureCyan, fontWeight = FontWeight.Bold)

                if (candidateDossiers.isEmpty()) {
                    Text(
                        "No other investigations exist in your Berean Notebook yet. Create or duplicate another dossier first to establish cross-investigation links.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) { Text("Close", color = TextSecondary) }
                    }
                } else {
                    Text("Select Target Investigation:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    var expandedDossiers by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(
                            onClick = { expandedDossiers = true },
                            modifier = Modifier.fillMaxWidth().testTag("target_dossier_dropdown")
                        ) {
                            Text(selectedDossier?.title ?: "Select Investigation", color = TextPrimary)
                        }
                        DropdownMenu(expanded = expandedDossiers, onDismissRequest = { expandedDossiers = false }) {
                            candidateDossiers.forEach { d ->
                                DropdownMenuItem(
                                    text = { Text(d.title) },
                                    onClick = {
                                        selectedDossier = d
                                        expandedDossiers = false
                                    }
                                )
                            }
                        }
                    }

                    Text("Relationship Type:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    var expandedType by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(
                            onClick = { expandedType = true },
                            modifier = Modifier.fillMaxWidth().testTag("link_type_dropdown")
                        ) {
                            Text(relationshipType.label, color = TextPrimary)
                        }
                        DropdownMenu(expanded = expandedType, onDismissRequest = { expandedType = false }) {
                            InvestigationLinkType.values().forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type.label) },
                                    onClick = {
                                        relationshipType = type
                                        expandedType = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = explanation,
                        onValueChange = { explanation = it },
                        label = { Text("Explanation of Relationship") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val target = selectedDossier ?: return@Button
                                val link = InvestigationKnowledgeLink(
                                    targetDossierId = target.id,
                                    targetDossierTitle = target.title,
                                    relationshipType = relationshipType,
                                    explanation = explanation.trim()
                                )
                                onSave(link)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ApertureBlue),
                            modifier = Modifier.testTag("save_knowledge_link_button")
                        ) {
                            Text("Create Link")
                        }
                    }
                }
            }
        }
    }
}
