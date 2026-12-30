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
 * Phase 11: Text, Context, and Canonical Synthesis Workspace
 *
 * Implements Section 7:
 * Strictly separates:
 * 1. Passage wording
 * 2. Immediate literary context
 * 3. Argument of the biblical book
 * 4. Historical and cultural setting
 * 5. Genre and literary features
 * 6. Explicit quotations vs proposed allusions / thematic parallels
 * 7. Theological synthesis
 * 8. Contemporary application
 */
@Composable
fun CanonicalSynthesisSection(
    dossier: InvestigationDossier,
    onUpdateSynthesis: (CanonicalSynthesisWorkspace) -> Unit,
    modifier: Modifier = Modifier
) {
    val synthesis = dossier.canonicalSynthesis
    var showAddConnectionDialog by remember { mutableStateOf(false) }

    var wording by remember(synthesis) { mutableStateOf(synthesis.passageWording) }
    var literaryContext by remember(synthesis) { mutableStateOf(synthesis.immediateLiteraryContext) }
    var bookArgument by remember(synthesis) { mutableStateOf(synthesis.argumentOfBiblicalBook) }
    var historicalSetting by remember(synthesis) { mutableStateOf(synthesis.historicalCulturalSetting) }
    var genreFeatures by remember(synthesis) { mutableStateOf(synthesis.genreAndLiteraryFeatures) }
    var theologicalSynthesis by remember(synthesis) { mutableStateOf(synthesis.theologicalSynthesis) }
    var contemporaryApp by remember(synthesis) { mutableStateOf(synthesis.contemporaryApplication) }

    fun saveChanges() {
        val updated = synthesis.copy(
            passageWording = wording.trim(),
            immediateLiteraryContext = literaryContext.trim(),
            argumentOfBiblicalBook = bookArgument.trim(),
            historicalCulturalSetting = historicalSetting.trim(),
            genreAndLiteraryFeatures = genreFeatures.trim(),
            theologicalSynthesis = theologicalSynthesis.trim(),
            contemporaryApplication = contemporaryApp.trim()
        )
        onUpdateSynthesis(updated)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(16.dp)
            .testTag("canonical_synthesis_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item {
            Text(
                text = "CANONICAL & CONTEXTUAL SYNTHESIS",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 1.sp
                ),
                color = ApertureCyan,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Distinguish the actual wording of the text from contextual observations, literary genre, intertextual echoes, and systematic application.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )

            // Transparency disclaimer
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                color = LensCardBackground,
                border = BorderStroke(0.5.dp, AmberIllumination.copy(alpha = 0.5f))
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = AmberIllumination, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = synthesis.limitationsNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // 1. Passage Wording
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("1. Textual Wording & Translation", style = MaterialTheme.typography.labelMedium, color = ApertureCyan, fontWeight = FontWeight.Bold)
                    Text("Record the exact words examined. Do not assume translation choices settle theological meaning.", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = wording,
                        onValueChange = {
                            wording = it
                            saveChanges()
                        },
                        placeholder = { Text("Enter the recorded biblical text or wording examined...") },
                        modifier = Modifier.fillMaxWidth().testTag("synthesis_passage_wording_input")
                    )
                }
            }
        }

        // 2 & 3. Literary Context & Book Argument
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2 & 3. Literary Context & Book Flow", style = MaterialTheme.typography.labelMedium, color = ApertureCyan, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = literaryContext,
                        onValueChange = {
                            literaryContext = it
                            saveChanges()
                        },
                        label = { Text("Immediate Literary Context (Preceding & Following Verses)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = bookArgument,
                        onValueChange = {
                            bookArgument = it
                            saveChanges()
                        },
                        label = { Text("Argument of the Biblical Book (Macro-structure & Purpose)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 4 & 5. Historical Setting & Genre Features
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("4 & 5. Historical Setting & Genre Conventions", style = MaterialTheme.typography.labelMedium, color = ApertureCyan, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = historicalSetting,
                        onValueChange = {
                            historicalSetting = it
                            saveChanges()
                        },
                        label = { Text("Historical & Cultural Setting (Recipients, Geopolitics, Occasion)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = genreFeatures,
                        onValueChange = {
                            genreFeatures = it
                            saveChanges()
                        },
                        label = { Text("Genre & Literary Features (Narrative, Epistle, Poetry, Apocalyptic)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 6. Explicit Intertextual Connections
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("6. Intertextual Connections", style = MaterialTheme.typography.labelMedium, color = ApertureCyan, fontWeight = FontWeight.Bold)
                            Text("Distinguish explicit quotations from thematic parallels.", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Button(
                            onClick = { showAddConnectionDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ApertureBlue),
                            modifier = Modifier.testTag("add_intertextual_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Parallel", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (synthesis.intertextualConnections.isEmpty()) {
                        Text(
                            "No intertextual connections recorded. Add explicit quotations, allusions, or thematic echoes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    } else {
                        Spacer(Modifier.height(8.dp))
                        synthesis.intertextualConnections.forEach { conn ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                shape = RoundedCornerShape(6.dp),
                                color = MidnightNavy,
                                border = BorderStroke(0.5.dp, LensBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${conn.targetPassage} [${conn.connectionType.label}]",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = conn.relationshipExplanation,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = if (conn.isLiteraryDependenceDemonstrated) "Literary dependence demonstrated" else "Thematic similarity only (no dependence proved)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (conn.isLiteraryDependenceDemonstrated) DiscernmentEmerald else AmberMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val updatedList = synthesis.intertextualConnections.filter { it.id != conn.id }
                                            onUpdateSynthesis(synthesis.copy(intertextualConnections = updatedList))
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DiscernmentCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7 & 8. Theological Synthesis & Application
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("7 & 8. Theological Synthesis & Pastoral Application", style = MaterialTheme.typography.labelMedium, color = ApertureCyan, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = theologicalSynthesis,
                        onValueChange = {
                            theologicalSynthesis = it
                            saveChanges()
                        },
                        label = { Text("Theological Synthesis (Integration into Whole-Bible Theology)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = contemporaryApp,
                        onValueChange = {
                            contemporaryApp = it
                            saveChanges()
                        },
                        label = { Text("Contemporary Application (Ethical & Pastoral Implications)") },
                        supportingText = { Text("Do not confuse the modern application with the original meaning of the text.") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showAddConnectionDialog) {
        AddIntertextualDialog(
            onDismiss = { showAddConnectionDialog = false },
            onSave = { newConn ->
                val updated = synthesis.copy(
                    intertextualConnections = synthesis.intertextualConnections + newConn
                )
                onUpdateSynthesis(updated)
                showAddConnectionDialog = false
            }
        )
    }
}

@Composable
private fun AddIntertextualDialog(
    onDismiss: () -> Unit,
    onSave: (IntertextualConnection) -> Unit
) {
    var targetPassage by remember { mutableStateOf("") }
    var connectionType by remember { mutableStateOf(IntertextualConnectionType.THEMATIC_PARALLEL) }
    var explanation by remember { mutableStateOf("") }
    var dependenceDemonstrated by remember { mutableStateOf(false) }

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
                Text("Record Intertextual Connection", style = MaterialTheme.typography.titleSmall, color = ApertureCyan, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = targetPassage,
                    onValueChange = { targetPassage = it },
                    label = { Text("Connected Passage (e.g. Genesis 15:6, Isaiah 53:5)") },
                    modifier = Modifier.fillMaxWidth()
                )

                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(connectionType.label, color = TextPrimary)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        IntertextualConnectionType.values().forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.label) },
                                onClick = {
                                    connectionType = type
                                    if (type == IntertextualConnectionType.EXPLICIT_QUOTATION) {
                                        dependenceDemonstrated = true
                                    }
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = explanation,
                    onValueChange = { explanation = it },
                    label = { Text("Explanation of the Relationship") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = dependenceDemonstrated,
                        onCheckedChange = { dependenceDemonstrated = it }
                    )
                    Text("Direct literary dependence demonstrated (not mere thematic echo)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val conn = IntertextualConnection(
                                targetPassage = targetPassage.trim(),
                                connectionType = connectionType,
                                relationshipExplanation = explanation.trim(),
                                isLiteraryDependenceDemonstrated = dependenceDemonstrated,
                                examinationStatus = "EXAMINED"
                            )
                            onSave(conn)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ApertureBlue)
                    ) {
                        Text("Add Connection")
                    }
                }
            }
        }
    }
}
