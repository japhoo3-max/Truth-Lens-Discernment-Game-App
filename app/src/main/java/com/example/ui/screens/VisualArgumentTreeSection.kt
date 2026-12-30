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
import androidx.compose.ui.graphics.Color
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
 * Phase 11: Visual Argument Tree Section
 *
 * Implements Section 8:
 * - Represents evidence, premises, bridge assumptions, intermediate conclusions, main conclusions, counterarguments.
 * - Highlights missing premises and disputed bridge assumptions.
 * - Displays prominent warning: "A visually connected argument diagram demonstrates structural reasoning; it does not prove logical validity or factual truth."
 */
@Composable
fun VisualArgumentTreeSection(
    dossier: InvestigationDossier,
    onUpdateTree: (VisualArgumentTree) -> Unit,
    modifier: Modifier = Modifier
) {
    val tree = dossier.visualArgumentTree
    var showAddNodeDialog by remember { mutableStateOf(false) }
    var editingNode by remember { mutableStateOf<ArgumentTreeNode?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(16.dp)
            .testTag("visual_argument_tree_section")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "VISUAL ARGUMENT TREE",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 1.sp
                    ),
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Inspect how observations, premises, and bridge assumptions connect to form the conclusion.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Button(
                onClick = { showAddNodeDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = ApertureBlue),
                modifier = Modifier.testTag("add_tree_node_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Node", style = MaterialTheme.typography.labelSmall)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Logical Validity Warning
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(6.dp),
            color = LensCardBackground,
            border = BorderStroke(0.5.dp, AmberIllumination.copy(alpha = 0.5f))
        ) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = AmberIllumination, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tree.logicalValidityNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (tree.nodes.isEmpty()) {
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
                    Icon(Icons.Default.AccountTree, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("No argument tree nodes created yet.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Add nodes representing Evidence, Premises, Bridge Assumptions, and Conclusions to trace the reasoning chain.",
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
                items(tree.nodes) { node ->
                    ArgumentNodeCard(
                        node = node,
                        allNodes = tree.nodes,
                        onEdit = { editingNode = node },
                        onDelete = {
                            val updatedNodes = tree.nodes.filter { it.id != node.id }
                            onUpdateTree(tree.copy(nodes = updatedNodes))
                        }
                    )
                }
            }
        }
    }

    if (showAddNodeDialog || editingNode != null) {
        AddEditNodeDialog(
            existing = editingNode,
            allNodes = tree.nodes,
            onDismiss = {
                showAddNodeDialog = false
                editingNode = null
            },
            onSave = { savedNode ->
                val current = tree.nodes
                val updated = if (editingNode != null) {
                    current.map { if (it.id == savedNode.id) savedNode else it }
                } else {
                    current + savedNode
                }
                onUpdateTree(tree.copy(nodes = updated))
                showAddNodeDialog = false
                editingNode = null
            }
        )
    }
}

@Composable
private fun ArgumentNodeCard(
    node: ArgumentTreeNode,
    allNodes: List<ArgumentTreeNode>,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val borderColor = when (node.nodeType) {
        ArgumentNodeType.EVIDENCE_OR_OBSERVATION -> ApertureCyan
        ArgumentNodeType.PREMISE -> AmberIllumination
        ArgumentNodeType.BRIDGE_ASSUMPTION -> if (node.isBridgeDisputed) DiscernmentCoral else AmberMuted
        ArgumentNodeType.INTERMEDIATE_CONCLUSION -> ApertureBlue
        ArgumentNodeType.MAIN_CONCLUSION -> DiscernmentEmerald
        ArgumentNodeType.COUNTERARGUMENT -> DiscernmentCoral
        ArgumentNodeType.ALTERNATIVE_EXPLANATION -> Color(0xFFB388FF)
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("tree_node_${node.id}"),
        colors = CardDefaults.cardColors(containerColor = LensCardBackground),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = borderColor.copy(alpha = 0.2f),
                        border = BorderStroke(0.5.dp, borderColor)
                    ) {
                        Text(
                            text = node.nodeType.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = borderColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (node.isBridgeDisputed) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = DiscernmentCoral.copy(alpha = 0.2f)
                        ) {
                            Text("DISPUTED BRIDGE", style = MaterialTheme.typography.labelSmall, color = DiscernmentCoral, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                        }
                    }
                    if (node.isPremiseMissingEvidence) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = AmberIllumination.copy(alpha = 0.2f)
                        ) {
                            Text("UNSUPPORTED PREMISE", style = MaterialTheme.typography.labelSmall, color = AmberIllumination, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                        }
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = ApertureCyan)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DiscernmentCoral)
                    }
                }
            }

            if (node.title.isNotBlank()) {
                Text(
                    text = node.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Text(
                text = node.text,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )

            // Parent node connections
            if (node.parentNodeIds.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                val parents = allNodes.filter { node.parentNodeIds.contains(it.id) }
                Text("Relies upon:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                parents.forEach { p ->
                    Text("  ↳ [${p.nodeType.label}] ${p.title.ifBlank { p.text.take(30) }}", style = MaterialTheme.typography.labelSmall, color = ApertureCyan)
                }
            }

            if (node.explanatoryNote.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Note: ${node.explanatoryNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun AddEditNodeDialog(
    existing: ArgumentTreeNode?,
    allNodes: List<ArgumentTreeNode>,
    onDismiss: () -> Unit,
    onSave: (ArgumentTreeNode) -> Unit
) {
    var nodeType by remember { mutableStateOf(existing?.nodeType ?: ArgumentNodeType.PREMISE) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var text by remember { mutableStateOf(existing?.text ?: "") }
    var isBridgeDisputed by remember { mutableStateOf(existing?.isBridgeDisputed ?: false) }
    var isPremiseMissingEvidence by remember { mutableStateOf(existing?.isPremiseMissingEvidence ?: false) }
    var note by remember { mutableStateOf(existing?.explanatoryNote ?: "") }
    var selectedParentIds by remember { mutableStateOf(existing?.parentNodeIds ?: emptyList()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(12.dp),
            color = LensCardElevated,
            border = BorderStroke(1.dp, LensBorder)
        ) {
            LazyColumn(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = if (existing == null) "Add Argument Node" else "Edit Argument Node",
                        style = MaterialTheme.typography.titleSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(
                            onClick = { expanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(nodeType.label, color = TextPrimary)
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            ArgumentNodeType.values().forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type.label) },
                                    onClick = {
                                        nodeType = type
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Node Title (e.g. Premise 1: Audience Context)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Proposition / Argument Statement") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (nodeType == ArgumentNodeType.BRIDGE_ASSUMPTION) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isBridgeDisputed, onCheckedChange = { isBridgeDisputed = it })
                            Text("This bridge assumption is disputed or unproven", style = MaterialTheme.typography.bodySmall, color = DiscernmentCoral)
                        }
                    }
                }

                if (nodeType == ArgumentNodeType.PREMISE) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = isPremiseMissingEvidence, onCheckedChange = { isPremiseMissingEvidence = it })
                            Text("Premise currently lacks corroborating evidence", style = MaterialTheme.typography.bodySmall, color = AmberIllumination)
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Explanatory / Critical Note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Parent Nodes Selection
                val candidateParents = allNodes.filter { it.id != existing?.id }
                if (candidateParents.isNotEmpty()) {
                    item {
                        Text("Connect to Prior Premises / Evidence:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        candidateParents.forEach { p ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = selectedParentIds.contains(p.id),
                                    onCheckedChange = { checked ->
                                        selectedParentIds = if (checked) {
                                            selectedParentIds + p.id
                                        } else {
                                            selectedParentIds - p.id
                                        }
                                    }
                                )
                                Text(
                                    text = "[${p.nodeType.label}] ${p.title.ifBlank { p.text.take(30) }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val node = ArgumentTreeNode(
                                    id = existing?.id ?: UUID.randomUUID().toString(),
                                    nodeType = nodeType,
                                    title = title.trim(),
                                    text = text.trim(),
                                    parentNodeIds = selectedParentIds,
                                    isBridgeDisputed = isBridgeDisputed,
                                    isPremiseMissingEvidence = isPremiseMissingEvidence,
                                    explanatoryNote = note.trim()
                                )
                                onSave(node)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ApertureBlue)
                        ) {
                            Text("Save Node")
                        }
                    }
                }
            }
        }
    }
}
