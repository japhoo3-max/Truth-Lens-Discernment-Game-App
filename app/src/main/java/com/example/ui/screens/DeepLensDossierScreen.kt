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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.*
import com.example.ui.components.LensApertureVisual
import com.example.ui.theme.*
import java.io.File

@Composable
fun DeepLensDossierScreen(
    dossier: InvestigationDossier?,
    onUpdateTitle: (String) -> Unit = {},
    onUpdateClaimText: (String) -> Unit,
    onUpdateStatus: (InvestigationStatus) -> Unit = {},
    onUpdateTags: (List<String>) -> Unit = {},
    onUpdateUserNotes: (String) -> Unit = {},
    onUpdateProvisionalConclusion: (String) -> Unit,
    onUpdateUnresolvedQuestion: (String) -> Unit,
    onDuplicate: (() -> Unit)? = null,
    onExportHumanReadableText: () -> String,
    onExportJsonText: () -> String,
    onOpenDeepLensEngine: (() -> Unit)? = null,
    onGenerateMarkdown: ((isComparison: Boolean) -> String?)? = null,
    onGeneratePdf: ((context: Context, isComparison: Boolean, outputFile: File) -> File?)? = null,
    onPreviewMarkdown: ((title: String, markdown: String) -> Unit)? = null,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }
    val context = LocalContext.current

    if (dossier == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MidnightNavy),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = ApertureCyan)
                Text("Preparing Dossier...", color = TextSecondary)
            }
        }
        return
    }

    var isEditingTitle by remember { mutableStateOf(false) }
    var editedTitleText by remember(dossier.title) { mutableStateOf(dossier.effectiveTitle) }

    var isEditingClaim by remember { mutableStateOf(false) }
    var editedClaimText by remember(dossier.originalClaimText) { mutableStateOf(dossier.originalClaimText) }

    var isEditingConclusion by remember { mutableStateOf(false) }
    var editedConclusionText by remember(dossier.provisionalConclusion?.verdictText) {
        mutableStateOf(dossier.provisionalConclusion?.verdictText ?: "")
    }

    var isEditingNotes by remember { mutableStateOf(false) }
    var editedNotesText by remember(dossier.userNotes) { mutableStateOf(dossier.userNotes ?: "") }

    var statusDropdownExpanded by remember { mutableStateOf(false) }
    var showTagsDialog by remember { mutableStateOf(false) }
    var newTagInput by remember { mutableStateOf("") }
    var isHistoryExpanded by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top App Bar / Back Navigation
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dossier_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Return to Game",
                        tint = ApertureCyan
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ApertureCyan.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, ApertureCyan)
                ) {
                    Text(
                        text = "DEEP LENS™ SCHEMA v${dossier.schemaVersion}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Hero Header
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LensApertureVisual(sizeDp = 64.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "DEEP LENS™ INVESTIGATION DOSSIER",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Serif),
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Preserving your discernment work for deeper, structured examination.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    if (onOpenDeepLensEngine != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onOpenDeepLensEngine,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberIllumination,
                                contentColor = MidnightNavy
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dossier_launch_engine_button")
                        ) {
                            Icon(Icons.Default.ManageSearch, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ENTER DEEP LENS™ WORKSPACE", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Educational and Theological Notice Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = DeepSlate),
                border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Educational Disclaimer",
                        tint = AmberIllumination,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = dossier.educationalNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Investigation Identity, Title & Workflow Status Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dossier_title_status_card"),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, ApertureCyan)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Title Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "INVESTIGATION TITLE",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApertureCyan,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (isEditingTitle) {
                                OutlinedTextField(
                                    value = editedTitleText,
                                    onValueChange = { editedTitleText = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .testTag("dossier_title_input"),
                                    singleLine = true
                                )
                            } else {
                                Text(
                                    text = dossier.effectiveTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                if (isEditingTitle) {
                                    onUpdateTitle(editedTitleText)
                                    isEditingTitle = false
                                } else {
                                    isEditingTitle = true
                                }
                            },
                            modifier = Modifier.testTag("dossier_edit_title_button")
                        ) {
                            Icon(
                                imageVector = if (isEditingTitle) Icons.Default.Check else Icons.Default.Edit,
                                contentDescription = if (isEditingTitle) "Save Title" else "Edit Title",
                                tint = if (isEditingTitle) DiscernmentEmerald else ApertureCyan
                            )
                        }
                    }

                    // Workflow Status Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "WORKFLOW STATUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = dossier.status.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Box {
                            OutlinedButton(
                                onClick = { statusDropdownExpanded = true },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, LensBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("dossier_change_status_button")
                            ) {
                                Text("Change Status", style = MaterialTheme.typography.labelSmall)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }

                            DropdownMenu(
                                expanded = statusDropdownExpanded,
                                onDismissRequest = { statusDropdownExpanded = false }
                            ) {
                                InvestigationStatus.entries.forEach { st ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(st.label, fontWeight = FontWeight.Bold)
                                                Text(st.description, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                            }
                                        },
                                        onClick = {
                                            onUpdateStatus(st)
                                            statusDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Tags row
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("TAGS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            TextButton(
                                onClick = { showTagsDialog = true },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.testTag("dossier_add_tag_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = ApertureCyan)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Tag", style = MaterialTheme.typography.labelSmall, color = ApertureCyan)
                            }
                        }

                        if (dossier.tags.isEmpty()) {
                            Text("No tags assigned yet.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(dossier.tags) { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = DeepSlate,
                                        border = BorderStroke(1.dp, LensBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text("#$tag", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Remove tag",
                                                tint = TextMuted,
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clickable {
                                                        onUpdateTags(dossier.tags.filter { it != tag })
                                                    }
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

        // Section 1: Provenance & Identity
        item {
            DossierSectionCard(
                title = "1. PROVENANCE & IDENTIFIER",
                accentColor = ApertureCyan
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Dossier ID: ${dossier.id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Source: ${dossier.sourceCampaignId} (Level ${dossier.sourceLevelNumber}: ${dossier.sourceLevelTitle})",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (dossier.isFromUnfinishedDraft) DeepSlate else DiscernmentEmerald.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, if (dossier.isFromUnfinishedDraft) LensBorder else DiscernmentEmerald)
                        ) {
                            Text(
                                text = if (dossier.isFromUnfinishedDraft) "Incomplete Draft" else "Completed Transfer Investigation",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (dossier.isFromUnfinishedDraft) TextMuted else DiscernmentEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Section 2: Original Claim
        item {
            DossierSectionCard(
                title = "2. ORIGINAL CLAIM (EXACT WORDING)",
                accentColor = AmberIllumination
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isEditingClaim) {
                        OutlinedTextField(
                            value = editedClaimText,
                            onValueChange = { editedClaimText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dossier_claim_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = AmberIllumination,
                                unfocusedBorderColor = LensBorder,
                                focusedContainerColor = DeepSlate,
                                unfocusedContainerColor = DeepSlate
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    onUpdateClaimText(editedClaimText)
                                    isEditingClaim = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Save Claim")
                            }
                            TextButton(
                                onClick = {
                                    editedClaimText = dossier.originalClaimText
                                    isEditingClaim = false
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Cancel", color = TextMuted)
                            }
                        }
                    } else {
                        Text(
                            text = "“${dossier.originalClaimText}”",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif),
                            color = TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                        TextButton(
                            onClick = { isEditingClaim = true },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("dossier_edit_claim_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit claim",
                                tint = AmberIllumination,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Refine Claim Wording", color = AmberIllumination)
                        }
                    }

                    if (dossier.decomposedSubclaims.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Decomposed Subclaims:",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureCyan
                        )
                        dossier.decomposedSubclaims.forEach {
                            Text(text = "• $it", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Section 3: Terms & Definitions
        item {
            DossierSectionCard(
                title = "3. TERMS REQUIRING DEFINITIONS",
                accentColor = ApertureCyan
            ) {
                if (dossier.keyTermsToDefine.isEmpty()) {
                    Text("[No terms supplied by player]", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dossier.keyTermsToDefine.forEach { termItem ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = DeepSlate,
                                    border = BorderStroke(0.8.dp, LensBorder)
                                ) {
                                    Text(
                                        text = termItem.provenance.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ApertureCyan,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = termItem.term + if (termItem.definitionOrDistinction != null) ": ${termItem.definitionOrDistinction}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 4: Evidence to Investigate
        item {
            DossierSectionCard(
                title = "4. EVIDENCE & CRITERIA TO EXAMINE",
                accentColor = ApertureCyan
            ) {
                if (dossier.evidenceToExamine.isEmpty()) {
                    Text("[No evidentiary criteria supplied by player]", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dossier.evidenceToExamine.forEach { item ->
                            Column {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProvenanceBadge(provenance = item.provenance, isVerified = item.isVerified)
                                    Text(
                                        text = item.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                                if (item.contextNote != null) {
                                    Text(
                                        text = "Note: ${item.contextNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 5: Relevant Context
        item {
            DossierSectionCard(
                title = "5. RELEVANT CANONICAL & HISTORICAL CONTEXT",
                accentColor = ApertureCyan
            ) {
                if (dossier.contextualQuestions.isEmpty()) {
                    Text("[No context observations supplied by player]", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dossier.contextualQuestions.forEach { item ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                ProvenanceBadge(provenance = item.provenance, isVerified = item.isVerified)
                                Text(text = item.content, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Section 6: Identified Assumptions
        item {
            DossierSectionCard(
                title = "6. IDENTIFIED ASSUMPTIONS (BRIDGES)",
                accentColor = AmberIllumination
            ) {
                if (dossier.identifiedAssumptions.isEmpty()) {
                    Text("[No unstated assumptions recorded]", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dossier.identifiedAssumptions.forEach { item ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                ProvenanceBadge(provenance = item.provenance, isVerified = item.isVerified)
                                Text(text = item.content, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Section 7: Steelman
        item {
            DossierSectionCard(
                title = "7. STRONGEST SUPPORTING ARGUMENT (STEELMAN)",
                accentColor = ApertureCyan
            ) {
                if (dossier.strongestSupportingArgument == null) {
                    Text("[No steelman representation recorded]", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ProvenanceBadge(provenance = dossier.strongestSupportingArgument.provenance, isVerified = false)
                        Text(
                            text = dossier.strongestSupportingArgument.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Section 8: Countercase
        item {
            DossierSectionCard(
                title = "8. STRONGEST COUNTERARGUMENT (COUNTERCASE)",
                accentColor = ApertureCyan
            ) {
                if (dossier.strongestCounterargument == null) {
                    Text("[No countercase recorded]", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ProvenanceBadge(provenance = dossier.strongestCounterargument.provenance, isVerified = false)
                        Text(
                            text = dossier.strongestCounterargument.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Section 9: Provisional Conclusion & Uncertainty
        item {
            DossierSectionCard(
                title = "9. PROVISIONAL CONCLUSION & UNCERTAINTY",
                accentColor = AmberIllumination
            ) {
                if (dossier.provisionalConclusion == null) {
                    Text("[No conclusion supplied by player]", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    val pc = dossier.provisionalConclusion
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = AmberIllumination.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, AmberIllumination)
                            ) {
                                Text(
                                    text = if (pc.isProvisional) "PROVISIONAL HYPOTHESIS" else "CLAIM VERDICT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberIllumination,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (isEditingConclusion) {
                            OutlinedTextField(
                                value = editedConclusionText,
                                onValueChange = { editedConclusionText = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dossier_conclusion_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedBorderColor = AmberIllumination,
                                    unfocusedBorderColor = LensBorder,
                                    focusedContainerColor = DeepSlate,
                                    unfocusedContainerColor = DeepSlate
                                ),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onUpdateProvisionalConclusion(editedConclusionText)
                                        isEditingConclusion = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Save Verdict")
                                }
                                TextButton(
                                    onClick = {
                                        editedConclusionText = pc.verdictText
                                        isEditingConclusion = false
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Cancel", color = TextMuted)
                                }
                            }
                        } else {
                            Text(
                                text = pc.verdictText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            TextButton(
                                onClick = { isEditingConclusion = true },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("dossier_edit_conclusion_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit conclusion",
                                    tint = AmberIllumination,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Refine Provisional Verdict", color = AmberIllumination)
                            }
                        }

                        if (pc.confidenceRating != null) {
                            Text(
                                text = "Confidence Rating: ${pc.confidenceRating.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApertureCyan
                            )
                        }
                        if (pc.uncertaintyReason != null) {
                            Text(
                                text = "Reason for Uncertainty: ${pc.uncertaintyReason.label} (${pc.uncertaintyReason.explanation})",
                                style = MaterialTheme.typography.bodySmall,
                                color = DiscernmentEmerald
                            )
                        }
                    }
                }
            }
        }

        // Section 10: Next Steps & Unresolved Questions
        item {
            DossierSectionCard(
                title = "10. NEXT STEPS & UNRESOLVED INQUIRIES",
                accentColor = ApertureCyan
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (dossier.nextInvestigativeSteps.isNotEmpty()) {
                        Text("Next Steps:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        dossier.nextInvestigativeSteps.forEach {
                            Text("• ${it.content}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                    if (dossier.unresolvedQuestions.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Unresolved Questions:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        dossier.unresolvedQuestions.forEach {
                            Text("• [${it.provenance.label}] ${it.content}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    }
                }
            }
        }

        // Section 11: Game Scoring & Feedback Provenance
        if (dossier.gameGeneratedFeedback != null || dossier.gameScoreMetadata != null) {
            item {
                DossierSectionCard(
                    title = "11. GAME SCORING & EVALUATION PROVENANCE",
                    accentColor = DiscernmentEmerald
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (dossier.gameScoreMetadata != null) {
                            Text(
                                text = "Game Score: ${dossier.gameScoreMetadata.scoreEarned}/${dossier.gameScoreMetadata.maxScore} (Mastered: ${dossier.gameScoreMetadata.isMastered})",
                                style = MaterialTheme.typography.titleSmall,
                                color = DiscernmentEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (dossier.gameGeneratedFeedback != null) {
                            val gf = dossier.gameGeneratedFeedback
                            Text(
                                text = "Structural Completeness: ${gf.structuralCompleteness}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            if (gf.observableIndicators.isNotEmpty()) {
                                Text("Observable Indicators:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                gf.observableIndicators.forEach {
                                    Text("• $it", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                            if (gf.calibrationMessage != null) {
                                Text("Calibration Note: ${gf.calibrationMessage}", style = MaterialTheme.typography.bodySmall, color = ApertureCyan)
                            }
                            Text(
                                text = "Scope: ${gf.limitationsNotice}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // Section: Personal Research Notes
        item {
            DossierSectionCard(
                title = "PERSONAL RESEARCH NOTES [Player Input - Unverified]",
                accentColor = TextSecondary
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Personal study notes remain strictly separate from source citations and game evaluations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        fontSize = 11.sp
                    )

                    if (isEditingNotes) {
                        OutlinedTextField(
                            value = editedNotesText,
                            onValueChange = { editedNotesText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .testTag("dossier_notes_input"),
                            placeholder = { Text("Record personal notes, queries, or ideas to research...") }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onUpdateUserNotes(editedNotesText)
                                    isEditingNotes = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy),
                                modifier = Modifier.testTag("dossier_save_notes_button")
                            ) {
                                Text("Save Notes", fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { isEditingNotes = false }) {
                                Text("Cancel", color = TextSecondary)
                            }
                        }
                    } else {
                        Text(
                            text = if (dossier.userNotes.isNullOrBlank()) "[No personal research notes recorded]" else dossier.userNotes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        OutlinedButton(
                            onClick = { isEditingNotes = true },
                            modifier = Modifier.testTag("dossier_edit_notes_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Notes")
                        }
                    }
                }
            }
        }

        // Section: Audit Trail & Revision History
        item {
            DossierSectionCard(
                title = "INVESTIGATION AUDIT TRAIL (${dossier.revisionHistory.size} changes)",
                accentColor = ApertureCyan
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "This history records changes made to your investigation over time. It is not an objective statement of external truth.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        fontSize = 11.sp
                    )

                    if (dossier.revisionHistory.isEmpty()) {
                        Text("[No recorded modifications yet]", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    } else {
                        TextButton(
                            onClick = { isHistoryExpanded = !isHistoryExpanded },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.testTag("dossier_toggle_history_button")
                        ) {
                            Text(if (isHistoryExpanded) "Collapse History" else "View All ${dossier.revisionHistory.size} Entries", color = ApertureCyan)
                        }

                        if (isHistoryExpanded) {
                            val histDateFormat = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                dossier.revisionHistory.reversed().forEach { entry ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = DeepSlate,
                                        border = BorderStroke(0.5.dp, LensBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(entry.fieldChanged, style = MaterialTheme.typography.labelSmall, color = AmberIllumination, fontWeight = FontWeight.Bold)
                                                Text(histDateFormat.format(Date(entry.timestampEpochMs)), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            }
                                            if (entry.previousValue != null) {
                                                Text("From: ${entry.previousValue}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                            }
                                            if (entry.newValue != null) {
                                                Text("To: ${entry.newValue}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                            }
                                            Text("Origin: ${entry.changeOrigin}", style = MaterialTheme.typography.labelSmall, color = ApertureCyan, fontSize = 9.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Export and Action Buttons
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Copy to Clipboard
                Button(
                    onClick = {
                        val text = onExportHumanReadableText()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Truth Lens Dossier", text)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Dossier copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("dossier_copy_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberIllumination,
                        contentColor = MidnightNavy
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "Copy")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy Investigation Dossier", fontWeight = FontWeight.Bold)
                }

                // Share via Native Android ShareSheet
                OutlinedButton(
                    onClick = {
                        val text = onExportHumanReadableText()
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, text)
                            putExtra(Intent.EXTRA_TITLE, "Truth Lens Investigation Dossier: ${dossier.id}")
                            type = "text/plain"
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "Share Investigation Dossier")
                        context.startActivity(shareIntent)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("dossier_share_button"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = ApertureCyan
                    ),
                    border = BorderStroke(1.dp, ApertureCyan),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = "Share", tint = ApertureCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share via Android ShareSheet", color = ApertureCyan, fontWeight = FontWeight.SemiBold)
                }

                // Generate Research Report (PDF / Markdown)
                if (onGenerateMarkdown != null && onGeneratePdf != null && onPreviewMarkdown != null) {
                    OutlinedButton(
                        onClick = { showExportDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("dossier_export_report_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AmberIllumination.copy(alpha = 0.1f),
                            contentColor = AmberIllumination
                        ),
                        border = BorderStroke(1.dp, AmberIllumination),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = "Generate Research Report", tint = AmberIllumination)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate Research Report (PDF / MD)", color = AmberIllumination, fontWeight = FontWeight.Bold)
                    }
                }

                // Duplicate Button
                if (onDuplicate != null) {
                    OutlinedButton(
                        onClick = onDuplicate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dossier_duplicate_button"),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = TextPrimary
                        ),
                        border = BorderStroke(1.dp, LensBorder),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = TextPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Duplicate Investigation", color = TextPrimary)
                    }
                }

                // Return to game/notebook
                OutlinedButton(
                    onClick = onClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dossier_return_button"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.Transparent,
                        contentColor = TextSecondary
                    ),
                    border = BorderStroke(1.dp, LensBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Return")
                }
            }
        }
    }

    if (showTagsDialog) {
        AlertDialog(
            onDismissRequest = { showTagsDialog = false },
            title = { Text("Add Tag", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = newTagInput,
                    onValueChange = { newTagInput = it },
                    label = { Text("Tag Name") },
                    placeholder = { Text("e.g. Scripture, Manuscripts, Doctrine") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newTagInput.trim().removePrefix("#")
                        if (clean.isNotEmpty() && !dossier.tags.contains(clean)) {
                            onUpdateTags(dossier.tags + clean)
                        }
                        newTagInput = ""
                        showTagsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ApertureCyan, contentColor = MidnightNavy)
                ) {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTagsDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DeepSlate
        )
    }

    if (showExportDialog && onGenerateMarkdown != null && onGeneratePdf != null && onPreviewMarkdown != null) {
        ResearchDocumentExportDialog(
            dossier = dossier,
            onDismiss = { showExportDialog = false },
            onGenerateMarkdown = onGenerateMarkdown,
            onGeneratePdf = onGeneratePdf,
            onPreviewMarkdown = onPreviewMarkdown
        )
    }
}

@Composable
fun DossierSectionCard(
    title: String,
    accentColor: Color,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = LensCardBackground),
        border = BorderStroke(1.dp, LensBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
fun ProvenanceBadge(
    provenance: DossierProvenanceType,
    isVerified: Boolean
) {
    val badgeColor = when (provenance) {
        DossierProvenanceType.PLAYER_INPUT -> ApertureCyan
        DossierProvenanceType.GAME_FEEDBACK -> AmberIllumination
        DossierProvenanceType.VERIFIED_SOURCE -> DiscernmentEmerald
        DossierProvenanceType.UNVERIFIED_CLAIM -> DiscernmentCoral
        DossierProvenanceType.INTERPRETATION -> AmberGlow
        DossierProvenanceType.INFERENCE -> TextSecondary
        DossierProvenanceType.OPEN_QUESTION -> TextMuted
    }

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = badgeColor.copy(alpha = 0.15f),
        border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.6f))
    ) {
        Text(
            text = provenance.label + if (isVerified) " (Verified)" else "",
            style = MaterialTheme.typography.labelSmall,
            color = badgeColor,
            fontSize = 9.5.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
