package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.data.DossierImportResult
import com.example.core.data.DuplicateResolutionMode
import com.example.core.model.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BereanNotebookScreen(
    summaries: List<DossierArchiveSummary>,
    searchQuery: String,
    activeFilter: NotebookFilter,
    activeSort: NotebookSort,
    hasDeletedDossierToRestore: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (NotebookFilter) -> Unit,
    onSortChange: (NotebookSort) -> Unit,
    onOpenDossier: (String) -> Unit,
    onCreateNewInvestigation: (title: String, claim: String, status: InvestigationStatus, tags: List<String>) -> Unit,
    onCreateFromTransferDraft: () -> Unit,
    onRenameDossier: (id: String, newTitle: String) -> Unit,
    onDuplicateDossier: (id: String) -> Unit,
    onDeleteDossier: (id: String) -> Unit,
    onUndoDelete: () -> Unit,
    onImportDossierJson: (json: String, mode: DuplicateResolutionMode) -> DossierImportResult,
    onGetDossierTextForExport: (String) -> String,
    onGetDossierJsonForExport: (String) -> String,
    onOpenDeepLens: (String) -> Unit = {},
    onOpenKnowledgeGraph: () -> Unit = {},
    allTags: List<String> = emptyList(),
    selectedTag: String? = null,
    onSelectTag: (String?) -> Unit = {},
    onRenameTag: (oldTag: String, newTag: String) -> Unit = { _, _ -> },
    onDeleteTag: (tag: String) -> Unit = {},
    onGenerateMarkdown: (id: String, isComp: Boolean) -> String? = { _, _ -> null },
    onGeneratePdf: (context: Context, id: String, isComp: Boolean, file: java.io.File) -> java.io.File? = { _, _, _, _ -> null },
    onPreviewMarkdown: (title: String, markdown: String) -> Unit = { _, _ -> },
    onGetDossier: (String) -> InvestigationDossier? = { null },
    startupRecoveryWarnings: List<String> = emptyList(),
    onDismissStartupWarnings: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showTagManagerDialog by remember { mutableStateOf(false) }
    var dossierToExport by remember { mutableStateOf<InvestigationDossier?>(null) }
    var dossierToDelete by remember { mutableStateOf<DossierArchiveSummary?>(null) }
    var dossierToRename by remember { mutableStateOf<DossierArchiveSummary?>(null) }
    var renameInputText by remember { mutableStateOf("") }
    var importErrorText by remember { mutableStateOf<String?>(null) }
    var visibleLimit by remember(summaries.size, searchQuery, activeFilter, activeSort, selectedTag) {
        mutableIntStateOf(30)
    }
    val displayedSummaries = remember(summaries, visibleLimit) {
        summaries.take(visibleLimit)
    }

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MidnightNavy,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "BEREAN NOTEBOOK",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = FontFamily.Serif,
                                letterSpacing = 1.sp
                            ),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${summaries.size} saved investigation(s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureCyan
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("notebook_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenKnowledgeGraph,
                        modifier = Modifier.testTag("notebook_knowledge_graph_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = "Knowledge Map",
                            tint = ApertureCyan
                        )
                    }
                    IconButton(
                        onClick = { showTagManagerDialog = true },
                        modifier = Modifier.testTag("notebook_tag_manager_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sell,
                            contentDescription = "Tag Manager",
                            tint = AmberIllumination
                        )
                    }
                    IconButton(
                        onClick = onOpenBackupRestore,
                        modifier = Modifier.testTag("notebook_backup_restore_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Archive,
                            contentDescription = "Backup and Restore",
                            tint = AmberIllumination
                        )
                    }
                    IconButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier.testTag("notebook_import_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileUpload,
                            contentDescription = "Import Dossier",
                            tint = ApertureCyan
                        )
                    }
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("notebook_create_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New Investigation",
                            tint = AmberIllumination
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = LensCardBackground,
                    titleContentColor = TextPrimary
                )
            )
        },
        bottomBar = {
            if (hasDeletedDossierToRestore) {
                Surface(
                    color = LensCardElevated,
                    border = BorderStroke(1.dp, AmberIllumination),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Investigation deleted.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Button(
                            onClick = onUndoDelete,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberIllumination,
                                contentColor = MidnightNavy
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("notebook_undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Undo,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("UNDO", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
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
            // Startup Recovery Warnings (if any interrupted writes/restores were cleaned up)
            if (startupRecoveryWarnings.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notebook_recovery_warning_card"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = LensCardElevated),
                        border = BorderStroke(1.dp, AmberIllumination)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ARCHIVE RECOVERY NOTICE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberIllumination,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = onDismissStartupWarnings) {
                                    Text("DISMISS", color = ApertureCyan, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            startupRecoveryWarnings.forEach { warning ->
                                Text(
                                    text = "• $warning",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Explanatory Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoStories,
                                contentDescription = null,
                                tint = AmberIllumination,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Personal Investigation Archive",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Your growing collection of claims examined, evidence considered, and questions still open.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onOpenBackupRestore,
                            border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("notebook_backup_banner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = ApertureCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Backup & Restore Notebook (.truthlensbackup)",
                                color = ApertureCyan,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notebook_search_input"),
                    placeholder = {
                        Text("Search claims, titles, questions, or tags...", color = TextMuted)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = ApertureCyan
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = TextMuted
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ApertureCyan,
                        unfocusedBorderColor = LensBorder,
                        focusedContainerColor = LensCardBackground,
                        unfocusedContainerColor = LensCardBackground,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }

            // Filter Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "WORKFLOW FILTER",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        letterSpacing = 1.sp
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(NotebookFilter.entries) { filter ->
                            val isSelected = activeFilter == filter
                            FilterChip(
                                selected = isSelected,
                                onClick = { onFilterChange(filter) },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ApertureCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = ApertureCyan,
                                    containerColor = LensCardBackground,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = LensBorder,
                                    selectedBorderColor = ApertureCyan
                                )
                            )
                        }
                    }
                }
            }

            // Tag Filter Chips
            if (allTags.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "THEMATIC TAGS",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                letterSpacing = 1.sp
                            )
                            if (selectedTag != null) {
                                TextButton(onClick = { onSelectTag(null) }) {
                                    Text("Clear Tag Filter", color = AmberIllumination, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().testTag("notebook_tags_row")
                        ) {
                            items(allTags) { tag ->
                                val isSelected = selectedTag.equals(tag, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected) onSelectTag(null) else onSelectTag(tag)
                                    },
                                    label = { Text("#$tag") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmberIllumination.copy(alpha = 0.2f),
                                        selectedLabelColor = AmberIllumination,
                                        containerColor = LensCardBackground,
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = LensBorder,
                                        selectedBorderColor = AmberIllumination
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Sort & Action Toolbar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    var sortExpanded by remember { mutableStateOf(false) }

                    Box {
                        OutlinedButton(
                            onClick = { sortExpanded = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, LensBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = LensCardBackground,
                                contentColor = TextPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sort,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = ApertureCyan
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sort: ${activeSort.label}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        DropdownMenu(
                            expanded = sortExpanded,
                            onDismissRequest = { sortExpanded = false }
                        ) {
                            NotebookSort.entries.forEach { sort ->
                                DropdownMenuItem(
                                    text = { Text(sort.label) },
                                    onClick = {
                                        onSortChange(sort)
                                        sortExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Button: From Level 12 Draft
                    TextButton(
                        onClick = onCreateFromTransferDraft,
                        modifier = Modifier.testTag("notebook_from_draft_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = null,
                            tint = AmberIllumination,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Save L12 Draft",
                            color = AmberIllumination,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Empty State
            if (summaries.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp)
                            .testTag("notebook_empty_state_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                        border = BorderStroke(1.dp, LensBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AmberIllumination.copy(alpha = 0.15f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.MenuBook,
                                        contentDescription = null,
                                        tint = AmberIllumination,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }

                            Text(
                                text = "“Every careful investigation begins with a question. Save a claim, examine what supports it, and return as your understanding develops.”",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    lineHeight = 22.sp
                                ),
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = if (searchQuery.isNotEmpty()) {
                                    "No investigations matched '$searchQuery'."
                                } else {
                                    "No investigations saved in this filter yet."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberIllumination,
                                    contentColor = MidnightNavy
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("notebook_empty_create_button")
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Create New Investigation", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = onCreateFromTransferDraft,
                                border = BorderStroke(1.dp, ApertureCyan),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SaveAlt,
                                    contentDescription = null,
                                    tint = ApertureCyan
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Import from Transfer Test Draft", color = ApertureCyan)
                            }
                        }
                    }
                }
            }

            // Dossier Cards (Progressively Paginated for Large Archives)
            items(displayedSummaries, key = { it.id }) { summary ->
                InvestigationArchiveCard(
                    summary = summary,
                    dateFormat = dateFormat,
                    onOpen = { onOpenDossier(summary.id) },
                    onOpenDeepLens = { onOpenDeepLens(summary.id) },
                    onOpenExportDialog = { dossierToExport = onGetDossier(summary.id) },
                    onRename = {
                        dossierToRename = summary
                        renameInputText = summary.title
                    },
                    onDuplicate = { onDuplicateDossier(summary.id) },
                    onExportText = {
                        val text = onGetDossierTextForExport(summary.id)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Truth Lens Dossier", text))
                        Toast.makeText(context, "Dossier copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    onExportJson = {
                        val json = onGetDossierJsonForExport(summary.id)
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_TEXT, json)
                            putExtra(Intent.EXTRA_SUBJECT, "Truth Lens Dossier - ${summary.title}")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Export Dossier JSON"))
                    },
                    onDelete = { dossierToDelete = summary }
                )
            }

            if (summaries.size > displayedSummaries.size) {
                item {
                    OutlinedButton(
                        onClick = { visibleLimit += 30 },
                        border = BorderStroke(1.dp, AmberIllumination),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("notebook_load_more_button")
                    ) {
                        Text(
                            text = "SHOW MORE (${displayedSummaries.size} OF ${summaries.size} LOADED)",
                            color = AmberIllumination,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Dialog: Create New Investigation
    if (showCreateDialog) {
        CreateInvestigationDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, claim, status, tags ->
                onCreateNewInvestigation(title, claim, status, tags)
                showCreateDialog = false
            }
        )
    }

    // Dialog: Rename Investigation
    if (dossierToRename != null) {
        AlertDialog(
            onDismissRequest = { dossierToRename = null },
            title = { Text("Rename Investigation", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameInputText,
                    onValueChange = { renameInputText = it },
                    label = { Text("Investigation Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        dossierToRename?.let { onRenameDossier(it.id, renameInputText) }
                        dossierToRename = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { dossierToRename = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DeepSlate
        )
    }

    // Dialog: Delete Confirmation
    if (dossierToDelete != null) {
        val target = dossierToDelete!!
        AlertDialog(
            onDismissRequest = { dossierToDelete = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = AmberIllumination)
                    Text("Delete Investigation?", color = TextPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Are you sure you want to delete this investigation?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "“${target.title}”",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Claim: “${target.claimPreview}”",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Text(
                        text = "Note: Deleting an investigation does not affect your game progression, XP, or completed levels. You can undo this deletion immediately from the bottom bar.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDossier(target.id)
                        dossierToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD32F2F),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { dossierToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DeepSlate
        )
    }

    // Dialog: Import JSON
    if (showImportDialog) {
        ImportDossierDialog(
            errorText = importErrorText,
            onDismiss = {
                showImportDialog = false
                importErrorText = null
            },
            onConfirmImport = { json, mode ->
                when (val result = onImportDossierJson(json, mode)) {
                    is DossierImportResult.Success -> {
                        showImportDialog = false
                        importErrorText = null
                    }
                    is DossierImportResult.Error -> {
                        importErrorText = result.reason
                    }
                }
            }
        )
    }

    // Dialog: Export Document (Markdown / PDF)
    if (dossierToExport != null) {
        ResearchDocumentExportDialog(
            dossier = dossierToExport!!,
            onDismiss = { dossierToExport = null },
            onGenerateMarkdown = { isComp -> onGenerateMarkdown(dossierToExport!!.id, isComp) },
            onGeneratePdf = { ctx, isComp, file -> onGeneratePdf(ctx, dossierToExport!!.id, isComp, file) },
            onPreviewMarkdown = { title, md -> onPreviewMarkdown(title, md) }
        )
    }

    // Dialog: Tag Manager
    if (showTagManagerDialog) {
        TagManagerDialog(
            allTags = allTags,
            onDismiss = { showTagManagerDialog = false },
            onRenameTag = onRenameTag,
            onDeleteTag = onDeleteTag
        )
    }
}

@Composable
private fun TagManagerDialog(
    allTags: List<String>,
    onDismiss: () -> Unit,
    onRenameTag: (oldTag: String, newTag: String) -> Unit,
    onDeleteTag: (tag: String) -> Unit
) {
    var tagToRename by remember { mutableStateOf<String?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var tagToDelete by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .testTag("tag_manager_dialog"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, AmberIllumination)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Sell, contentDescription = null, tint = AmberIllumination)
                    Text(
                        text = "THEMATIC TAG MANAGER",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Manage and curate research tags across your Berean Notebook archive. Renaming or deleting updates all linked dossiers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                if (tagToRename != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = LensCardElevated),
                        border = BorderStroke(1.dp, ApertureCyan)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Rename tag '#${tagToRename}'", style = MaterialTheme.typography.bodySmall, color = ApertureCyan)
                            OutlinedTextField(
                                value = renameInput,
                                onValueChange = { renameInput = it },
                                label = { Text("New Tag Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("tag_rename_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (renameInput.isNotBlank()) {
                                            onRenameTag(tagToRename!!, renameInput.trim().uppercase())
                                        }
                                        tagToRename = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy),
                                    modifier = Modifier.testTag("tag_rename_confirm_button")
                                ) {
                                    Text("Rename Tag", fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = { tagToRename = null }) {
                                    Text("Cancel", color = TextSecondary)
                                }
                            }
                        }
                    }
                }

                if (tagToDelete != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = LensCardElevated),
                        border = BorderStroke(1.dp, Color(0xFFEF4444))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Delete tag '#${tagToDelete}' from all dossiers?", style = MaterialTheme.typography.bodySmall, color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onDeleteTag(tagToDelete!!)
                                        tagToDelete = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444), contentColor = Color.White),
                                    modifier = Modifier.testTag("tag_delete_confirm_button")
                                ) {
                                    Text("Delete Everywhere")
                                }
                                TextButton(onClick = { tagToDelete = null }) {
                                    Text("Cancel", color = TextSecondary)
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(allTags) { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LensCardElevated,
                            border = BorderStroke(1.dp, LensBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row {
                                    IconButton(
                                        onClick = {
                                            tagToRename = tag
                                            renameInput = tag
                                        },
                                        modifier = Modifier.size(32.dp).testTag("rename_tag_$tag")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Rename", tint = ApertureCyan, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { tagToDelete = tag },
                                        modifier = Modifier.size(32.dp).testTag("delete_tag_$tag")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().testTag("close_tag_manager_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy)
                ) {
                    Text("DONE", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun InvestigationArchiveCard(
    summary: DossierArchiveSummary,
    dateFormat: SimpleDateFormat,
    onOpen: () -> Unit,
    onOpenDeepLens: () -> Unit = {},
    onOpenExportDialog: () -> Unit = {},
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExportText: () -> Unit,
    onExportJson: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
            .testTag("dossier_card_${summary.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = LensCardBackground),
        border = BorderStroke(1.dp, LensBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Title & Overflow Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Modified ${dateFormat.format(Date(summary.lastModifiedEpochMs))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = TextMuted
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Deep Lens Workspace", color = AmberIllumination, fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.ManageSearch, contentDescription = null, tint = AmberIllumination) },
                            onClick = {
                                menuExpanded = false
                                onOpenDeepLens()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Open Dossier Overview") },
                            leadingIcon = { Icon(Icons.Default.Visibility, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpen()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Rename") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy Readable Text") },
                            leadingIcon = { Icon(Icons.Default.ContentPaste, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onExportText()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Export JSON via Share") },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onExportJson()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Generate Research Report (PDF/MD)", color = AmberIllumination) },
                            leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = AmberIllumination) },
                            onClick = {
                                menuExpanded = false
                                onOpenExportDialog()
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Delete Investigation", color = Color(0xFFFF6B6B)) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFF6B6B)) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            // Claim Preview
            Text(
                text = "“${summary.claimPreview}”",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Serif),
                color = TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            // Status Badge & Indicators Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Workflow Status Badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ApertureCyan.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = summary.status.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (summary.isProvisional) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AmberIllumination.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "PROVISIONAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberIllumination,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (summary.isFromUnfinishedDraft) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFF9800).copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "UNFINISHED DRAFT",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFF9800),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Tags row (if present)
            if (summary.tags.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(summary.tags) { tag ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = DeepSlate,
                            border = BorderStroke(0.5.dp, LensBorder)
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Metrics Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MetricItem(label = "Terms", count = summary.keyTermsCount)
                MetricItem(label = "Evidence", count = summary.evidenceCount)
                MetricItem(label = "Questions", count = summary.unresolvedQuestionsCount)
            }

            // Primary Deep Lens Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenDeepLens,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberIllumination,
                        contentColor = MidnightNavy
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_deep_lens_button_${summary.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.ManageSearch,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DEEP LENS WORKSPACE",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                OutlinedButton(
                    onClick = onOpen,
                    border = BorderStroke(1.dp, ApertureCyan),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("open_dossier_button_${summary.id}")
                ) {
                    Text(
                        text = "DOSSIER",
                        color = ApertureCyan,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricItem(label: String, count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}

@Composable
private fun CreateInvestigationDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, claim: String, status: InvestigationStatus, tags: List<String>) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var claim by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(InvestigationStatus.QUESTION_CAPTURED) }
    var tagInput by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("create_investigation_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DeepSlate),
            border = BorderStroke(1.2.dp, AmberIllumination)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "New Investigation",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (Optional)") },
                    placeholder = { Text("e.g., Spiritual Impressions vs Revelation") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_title_input"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = claim,
                    onValueChange = { claim = it },
                    label = { Text("Central Claim or Proposition *") },
                    placeholder = { Text("Enter the exact claim you wish to examine...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .testTag("create_claim_input"),
                    maxLines = 4
                )

                OutlinedTextField(
                    value = tagInput,
                    onValueChange = { tagInput = it },
                    label = { Text("Tags (comma-separated)") },
                    placeholder = { Text("e.g., Scripture, Doctrine, Experience") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (claim.isNotBlank()) {
                                val tagsList = tagInput.split(",")
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                onConfirm(title, claim, status, tagsList)
                            }
                        },
                        enabled = claim.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberIllumination,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier.testTag("create_save_button")
                    ) {
                        Text("Save to Notebook", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportDossierDialog(
    errorText: String?,
    onDismiss: () -> Unit,
    onConfirmImport: (json: String, mode: DuplicateResolutionMode) -> Unit
) {
    var jsonText by remember { mutableStateOf("") }
    var duplicateMode by remember { mutableStateOf(DuplicateResolutionMode.NEW_COPY) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("import_dossier_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = DeepSlate),
            border = BorderStroke(1.2.dp, ApertureCyan)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Import Investigation JSON",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Paste a valid Truth Lens canonical dossier JSON (Schema v1.0.0).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    label = { Text("JSON Payload") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .testTag("import_json_input"),
                    placeholder = { Text("{\"id\": \"...\", \"schemaVersion\": \"1.0.0\", ...}") }
                )

                Text(
                    text = "If ID already exists in your Notebook:",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = duplicateMode == DuplicateResolutionMode.NEW_COPY,
                        onClick = { duplicateMode = DuplicateResolutionMode.NEW_COPY }
                    )
                    Text("Import as New Copy (Generates new ID)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = duplicateMode == DuplicateResolutionMode.REJECT_DUPLICATE,
                        onClick = { duplicateMode = DuplicateResolutionMode.REJECT_DUPLICATE }
                    )
                    Text("Reject if ID Exists", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                }

                if (errorText != null) {
                    Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFF6B6B)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirmImport(jsonText, duplicateMode) },
                        enabled = jsonText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ApertureCyan,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier.testTag("confirm_import_button")
                    ) {
                        Text("Validate & Import", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
