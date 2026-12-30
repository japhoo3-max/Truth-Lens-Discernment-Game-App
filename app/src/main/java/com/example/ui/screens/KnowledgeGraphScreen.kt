package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KnowledgeGraphScreen(
    graph: InvestigationKnowledgeGraph,
    activeFilter: InvestigationLinkType?,
    onFilterChange: (InvestigationLinkType?) -> Unit,
    onOpenDossier: (String) -> Unit,
    onBack: () -> Unit,
    connectedOnly: Boolean = false,
    onConnectedOnlyChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var selectedNodeId by remember { mutableStateOf<String?>(null) }
    var selectedEdgeId by remember { mutableStateOf<String?>(null) }
    var visibleNodesLimit by remember(graph.nodes.size, activeFilter, connectedOnly) { mutableIntStateOf(40) }
    var visibleEdgesLimit by remember(graph.edges.size, activeFilter, connectedOnly) { mutableIntStateOf(40) }

    val selectedNode = graph.nodes.find { it.id == selectedNodeId }
    val displayedNodes = remember(graph.nodes, visibleNodesLimit) { graph.nodes.take(visibleNodesLimit) }
    val displayedEdges = remember(graph.edges, visibleEdgesLimit) { graph.edges.take(visibleEdgesLimit) }

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("knowledge_graph_screen"),
        containerColor = MidnightNavy,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "INVESTIGATION KNOWLEDGE MAP",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                letterSpacing = 1.sp
                            ),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${graph.nodes.size} nodes · ${graph.edges.size} connections",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureCyan
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("knowledge_graph_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = LensCardBackground,
                    titleContentColor = TextPrimary
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Explanatory Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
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
                                imageVector = Icons.Default.Hub,
                                contentDescription = null,
                                tint = AmberIllumination,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Cross-Investigation Network",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Explore relational webs between claims, shared biblical passages, competing readings, and bridge assumptions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Relationship Type Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FILTER RELATIONSHIP TYPE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            letterSpacing = 1.sp
                        )
                        FilterChip(
                            selected = connectedOnly,
                            onClick = { onConnectedOnlyChange(!connectedOnly) },
                            label = { Text("Connected Only") },
                            modifier = Modifier.testTag("graph_connected_only_chip"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberIllumination.copy(alpha = 0.2f),
                                selectedLabelColor = AmberIllumination,
                                containerColor = LensCardBackground,
                                labelColor = TextSecondary
                            )
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            val isAll = activeFilter == null
                            FilterChip(
                                selected = isAll,
                                onClick = { onFilterChange(null) },
                                label = { Text("ALL (${graph.nodes.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ApertureCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = ApertureCyan,
                                    containerColor = LensCardBackground,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                        items(InvestigationLinkType.entries) { type ->
                            val isSelected = activeFilter == type
                            FilterChip(
                                selected = isSelected,
                                onClick = { onFilterChange(type) },
                                label = { Text(type.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberIllumination.copy(alpha = 0.2f),
                                    selectedLabelColor = AmberIllumination,
                                    containerColor = LensCardBackground,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            // Selected Node / Edge Details Preview
            if (selectedNode != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = LensCardElevated),
                        border = BorderStroke(1.5.dp, if (selectedNode.isMissingOrDeleted) Color(0xFFEF4444) else ApertureCyan)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "SELECTED INVESTIGATION",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedNode.isMissingOrDeleted) Color(0xFFEF4444) else ApertureCyan,
                                    letterSpacing = 1.sp
                                )
                                IconButton(onClick = { selectedNodeId = null }, modifier = Modifier.size(20.dp)) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                                }
                            }
                            Text(
                                text = selectedNode.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (selectedNode.isMissingOrDeleted) {
                                Text(
                                    text = "⚠️ Target dossier was deleted or unavailable. The knowledge link is preserved as an unresolved reference.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFEF4444)
                                )
                            } else {
                                Text(
                                    text = "Status: ${selectedNode.status.label} · ${selectedNode.connectionCount} active link(s)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Button(
                                    onClick = { onOpenDossier(selectedNode.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ApertureCyan,
                                        contentColor = MidnightNavy
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("open_graph_dossier_button")
                                ) {
                                    Icon(imageVector = Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("OPEN DOSSIER", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Nodes List View
            item {
                Text(
                    text = "INVESTIGATION NODES (${graph.nodes.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    letterSpacing = 1.sp
                )
            }

            items(displayedNodes, key = { it.id }) { node ->
                val isSelected = node.id == selectedNodeId
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedNodeId = node.id }
                        .testTag("graph_node_${node.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                    border = BorderStroke(
                        1.dp,
                        when {
                            node.isMissingOrDeleted -> Color(0xFFEF4444).copy(alpha = 0.7f)
                            isSelected -> ApertureCyan
                            else -> LensBorder
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = node.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (node.isMissingOrDeleted) Color(0xFFEF4444) else TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Badge(
                                containerColor = if (node.connectionCount > 0) ApertureCyan.copy(alpha = 0.2f) else LensCardElevated,
                                contentColor = if (node.connectionCount > 0) ApertureCyan else TextMuted
                            ) {
                                Text("${node.connectionCount} links")
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = node.status.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberIllumination
                            )
                            if (node.tags.isNotEmpty()) {
                                Text(
                                    text = "· ${node.tags.take(3).joinToString(" ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }

            if (graph.nodes.size > displayedNodes.size) {
                item {
                    OutlinedButton(
                        onClick = { visibleNodesLimit += 40 },
                        border = BorderStroke(1.dp, ApertureCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("graph_load_more_nodes_button")
                    ) {
                        Text(
                            text = "SHOW MORE NODES (${displayedNodes.size} OF ${graph.nodes.size})",
                            color = ApertureCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Active Connections / Edges
            if (graph.edges.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "CONNECTED RELATIONSHIPS (${graph.edges.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        letterSpacing = 1.sp
                    )
                }

                items(displayedEdges, key = { it.id }) { edge ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedEdgeId = edge.id }
                            .testTag("graph_edge_${edge.id}"),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = LensCardElevated),
                        border = BorderStroke(1.dp, if (edge.isTargetMissing) Color(0xFFEF4444).copy(alpha = 0.5f) else LensBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CompareArrows,
                                    contentDescription = null,
                                    tint = ApertureCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = edge.relationshipType.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ApertureCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${edge.sourceDossierTitle} ➔ ${edge.targetDossierTitle}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (edge.isTargetMissing) Color(0xFFEF4444) else TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (edge.explanation.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = edge.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                if (graph.edges.size > displayedEdges.size) {
                    item {
                        OutlinedButton(
                            onClick = { visibleEdgesLimit += 40 },
                            border = BorderStroke(1.dp, AmberIllumination),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("graph_load_more_edges_button")
                        ) {
                            Text(
                                text = "SHOW MORE CONNECTIONS (${displayedEdges.size} OF ${graph.edges.size})",
                                color = AmberIllumination,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
