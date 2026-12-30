package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.model.*
import com.example.ui.theme.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

enum class EngineWorkspaceTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    OVERVIEW("Overview", Icons.Default.Info),
    DECOMPOSE("Decompose", Icons.Default.AccountTree),
    WORDS("Words", Icons.Default.Translate),
    EVIDENCE("Evidence", Icons.Default.Storage),
    DISCREPANCIES("Discrepancies", Icons.Default.Rule),
    SCRIPTURE("Scripture", Icons.Default.MenuBook),
    CANONICAL("Synthesis", Icons.Default.AccountBalance),
    ARGUMENT("Logic Map", Icons.Default.Hub),
    ARGUMENT_TREE("Visual Tree", Icons.Default.DeviceHub),
    STEELMAN("Steelman", Icons.Default.Shield),
    COUNTERCASE("Countercase", Icons.Default.Balance),
    COMPETING("Matrix & Traditions", Icons.Default.CompareArrows),
    FRAMEWORKS("Frameworks & Methods", Icons.Default.LibraryBooks),
    LINKS("Knowledge Links", Icons.Default.Link),
    ASSESSMENT("Assessment", Icons.Default.Grading),
    COMPARATIVE_ASSESSMENT("Comparative Evaluation", Icons.Default.FactCheck),
    NEXT_STEPS("Next Steps", Icons.Default.Checklist),
    TEACH_IT_BACK("Teach It Back", Icons.Default.RecordVoiceOver)
}

/**
 * Deep Lens Investigation Engine — Core Workspace
 *
 * Implements the 12 structured research sections:
 * A. Investigation Overview (Original claim preserved, working claim refined)
 * B. Claim Decomposition (Subclaims with classification & validation criteria)
 * C. Words and Definitions (Contextual semantics, alternatives, distinction provenance)
 * D. Evidence Ledger (Classified items, UNVERIFIED default, provenance audit)
 * E. Scripture and Context Workspace (Literary, canonical, historical context)
 * F. Assumptions and Argument Structure (Premises, leaps, "Check the Bridge")
 * G. Strongest Supporting Case (Steelman)
 * H. Strongest Countercase (Central objections, alternative models)
 * I. Competing Interpretations (Multi-perspective breakdown)
 * J. Assessment and Uncertainty (Evidential calibration categories)
 * K. Next Investigative Steps (Actionable research tasks)
 * L. Teach It Back (6-prompt synthesis + self-review checklist)
 *
 * Fully offline-first. Zero automated claims of theological authority.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeepLensEngineScreen(
    dossier: InvestigationDossier?,
    onUpdateWorkingClaim: (String) -> Unit,
    onUpdateSubclaims: (List<DecomposedSubclaimItem>) -> Unit,
    onUpdateDefinedTerms: (List<DefinedTermItem>) -> Unit,
    onUpdateEvidenceLedger: (List<EvidenceLedgerItem>) -> Unit,
    onUpdateScriptureContexts: (List<ScriptureContextItem>) -> Unit,
    onUpdateArgumentMap: (ArgumentStructureMap) -> Unit,
    onUpdateSteelmanDetails: (SteelmanCaseDetails) -> Unit,
    onUpdateCountercaseDetails: (CountercaseDetails) -> Unit,
    onUpdateCompetingInterpretations: (List<CompetingInterpretationEntry>) -> Unit,
    onUpdateEvidentialAssessment: (EvidentialAssessmentDetails) -> Unit,
    onUpdateFollowUpSteps: (List<InvestigativeFollowUpStep>) -> Unit,
    onUpdateTeachItBack: (TeachItBackSynthesis) -> Unit,
    onUpdateStatus: (InvestigationStatus) -> Unit,
    onExportHumanReadableText: () -> String,
    onExportJsonText: () -> String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onUpdateSourceDiscrepancies: (List<SourceDiscrepancyItem>) -> Unit = {},
    onAddSourceDiscrepancy: (SourceDiscrepancyItem) -> Unit = {},
    onResolveSourceDiscrepancy: (String, Boolean) -> Unit = { _, _ -> },
    onUpdateEvidenceItem: (EvidenceLedgerItem) -> Unit = {},
    onUpdateHermeneuticalFrameworks: (List<HermeneuticalFrameworkItem>) -> Unit = {},
    onUpdateInterpretiveOperations: (List<InterpretiveOperationRecord>) -> Unit = {},
    onUpdateInterpretationComparisons: (List<InterpretationComparisonRecord>) -> Unit = {},
    onUpdateCanonicalSynthesis: (CanonicalSynthesisWorkspace) -> Unit = {},
    onUpdateVisualArgumentTree: (VisualArgumentTree) -> Unit = {},
    onUpdateCrossInvestigationLinks: (List<InvestigationKnowledgeLink>) -> Unit = {},
    onAddCrossInvestigationLink: (InvestigationKnowledgeLink) -> Unit = {},
    onRemoveCrossInvestigationLink: (String) -> Unit = {},
    onUpdateComparativeAssessment: (ComparativeAssessmentDetails) -> Unit = {},
    availableDossiers: List<DossierArchiveSummary> = emptyList(),
    onGenerateMarkdown: ((isComparison: Boolean) -> String?)? = null,
    onGeneratePdf: ((context: Context, isComparison: Boolean, outputFile: File) -> File?)? = null,
    onPreviewMarkdown: ((title: String, markdown: String) -> Unit)? = null,
    isAiBackendConfigured: Boolean = false,
    isAiRequestInProgress: Boolean = false,
    pendingAiDisclosure: AiTransmissionDisclosure? = null,
    aiStatusMessage: String? = null,
    aiErrorMessage: String? = null,
    aiErrorIssues: List<String> = emptyList(),
    pendingClarificationFocusPrompt: String? = null,
    onPrepareAiClaimDecomposition: (focusQuestion: String?) -> Unit = {},
    onConfirmAiTransmission: () -> Unit = {},
    onCancelAiRequest: () -> Unit = {},
    onDismissAiDisclosure: () -> Unit = {},
    onDismissAiMessages: () -> Unit = {},
    onAcceptAiProposal: (
        envelopeId: String,
        selectedSubclaims: List<AiProposedSubclaim>,
        selectedTerms: List<AiProposedTerm>,
        selectedAssumptions: List<AiProposedAssumption>,
        selectedQuestions: List<AiProposedClarificationQuestion>,
        selectedCitations: List<AiProposedCitation>,
        editedNotes: String,
        wasEdited: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onRejectAiProposal: (envelopeId: String, reasonNote: String) -> Unit = { _, _ -> },
    onRequestAiClarification: (envelopeId: String, questionText: String) -> Unit = { _, _ -> },
    onMarkAiProposalUnverified: (envelopeId: String) -> Unit = {},
    onSaveAiQuestionsAsOpenQuestions: (envelopeId: String, questions: List<String>) -> Unit = { _, _ -> }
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
                Text("Loading Deep Lens Investigation Engine...", color = TextSecondary)
            }
        }
        return
    }

    var selectedTab by remember { mutableStateOf(EngineWorkspaceTab.OVERVIEW) }
    var showExportDialog by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("deep_lens_engine_screen"),
        containerColor = MidnightNavy,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "DEEP LENS™ ENGINE",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Serif,
                                    letterSpacing = 1.sp
                                ),
                                color = ApertureCyan,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = AmberIllumination.copy(alpha = 0.2f),
                                border = BorderStroke(0.5.dp, AmberIllumination)
                            ) {
                                Text(
                                    text = "OFFLINE RESEARCH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberIllumination,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = dossier.effectiveTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("deep_lens_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Return to Notebook",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    if (onGenerateMarkdown != null && onGeneratePdf != null && onPreviewMarkdown != null) {
                        IconButton(
                            onClick = { showExportDialog = true },
                            modifier = Modifier.testTag("engine_export_report_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "Generate Research Report",
                                tint = AmberIllumination
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val text = onExportHumanReadableText()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Investigation Report", text))
                            Toast.makeText(context, "Investigation Report copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("export_investigation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = "Copy Report",
                            tint = ApertureCyan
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
            Surface(
                color = LensCardBackground,
                border = BorderStroke(0.5.dp, LensBorder)
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(EngineWorkspaceTab.values()) { tab ->
                        val isSelected = selectedTab == tab
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedTab = tab },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) MidnightNavy else ApertureCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (tab == EngineWorkspaceTab.ARGUMENT) AmberIllumination else ApertureCyan,
                                selectedLabelColor = MidnightNavy,
                                containerColor = DeepSlate,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (isSelected) ApertureCyan else LensBorder
                            ),
                            modifier = Modifier.testTag("deep_lens_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                EngineWorkspaceTab.OVERVIEW -> OverviewSection(
                    dossier = dossier,
                    dateFormat = dateFormat,
                    isAiBackendConfigured = isAiBackendConfigured,
                    onUpdateWorkingClaim = onUpdateWorkingClaim,
                    onUpdateStatus = onUpdateStatus,
                    onSelectTab = { selectedTab = it }
                )
                EngineWorkspaceTab.DECOMPOSE -> SubclaimsDecompositionSection(
                    dossier = dossier,
                    onUpdateSubclaims = onUpdateSubclaims,
                    isAiBackendConfigured = isAiBackendConfigured,
                    isAiRequestInProgress = isAiRequestInProgress,
                    aiStatusMessage = aiStatusMessage,
                    aiErrorMessage = aiErrorMessage,
                    aiErrorIssues = aiErrorIssues,
                    pendingClarificationFocusPrompt = pendingClarificationFocusPrompt,
                    onPrepareAiClaimDecomposition = onPrepareAiClaimDecomposition,
                    onCancelAiRequest = onCancelAiRequest,
                    onDismissAiMessages = onDismissAiMessages,
                    onAcceptAiProposal = onAcceptAiProposal,
                    onRejectAiProposal = onRejectAiProposal,
                    onRequestAiClarification = onRequestAiClarification,
                    onCompareInterpretation = { selectedTab = EngineWorkspaceTab.COMPETING },
                    onAskForEvidence = { selectedTab = EngineWorkspaceTab.EVIDENCE },
                    onMarkAiProposalUnverified = onMarkAiProposalUnverified,
                    onSaveAiQuestionsAsOpenQuestions = onSaveAiQuestionsAsOpenQuestions
                )
                EngineWorkspaceTab.WORDS -> WordsAndDefinitionsSection(
                    dossier = dossier,
                    onUpdateDefinedTerms = onUpdateDefinedTerms
                )
                EngineWorkspaceTab.EVIDENCE -> EvidenceLedgerSection(
                    dossier = dossier,
                    onUpdateEvidenceLedger = onUpdateEvidenceLedger,
                    onUpdateEvidenceItem = onUpdateEvidenceItem,
                    onAddSourceDiscrepancy = onAddSourceDiscrepancy
                )
                EngineWorkspaceTab.DISCREPANCIES -> DiscrepanciesSection(
                    dossier = dossier,
                    onUpdateSourceDiscrepancies = onUpdateSourceDiscrepancies,
                    onAddSourceDiscrepancy = onAddSourceDiscrepancy,
                    onResolveSourceDiscrepancy = onResolveSourceDiscrepancy
                )
                EngineWorkspaceTab.SCRIPTURE -> ScriptureContextSection(
                    dossier = dossier,
                    onUpdateScriptureContexts = onUpdateScriptureContexts
                )
                EngineWorkspaceTab.CANONICAL -> CanonicalSynthesisSection(
                    dossier = dossier,
                    onUpdateSynthesis = onUpdateCanonicalSynthesis
                )
                EngineWorkspaceTab.ARGUMENT -> ArgumentStructureSection(
                    dossier = dossier,
                    onUpdateArgumentMap = onUpdateArgumentMap
                )
                EngineWorkspaceTab.ARGUMENT_TREE -> VisualArgumentTreeSection(
                    dossier = dossier,
                    onUpdateTree = onUpdateVisualArgumentTree
                )
                EngineWorkspaceTab.STEELMAN -> SteelmanSection(
                    dossier = dossier,
                    onUpdateSteelmanDetails = onUpdateSteelmanDetails
                )
                EngineWorkspaceTab.COUNTERCASE -> CountercaseSection(
                    dossier = dossier,
                    onUpdateCountercaseDetails = onUpdateCountercaseDetails
                )
                EngineWorkspaceTab.COMPETING -> MultiTraditionComparisonSection(
                    dossier = dossier,
                    onUpdateComparisons = onUpdateInterpretationComparisons
                )
                EngineWorkspaceTab.FRAMEWORKS -> HermeneuticalFrameworksSection(
                    dossier = dossier,
                    onUpdateFrameworks = onUpdateHermeneuticalFrameworks,
                    onUpdateOperations = onUpdateInterpretiveOperations
                )
                EngineWorkspaceTab.LINKS -> KnowledgeLinksSection(
                    dossier = dossier,
                    availableDossiers = availableDossiers,
                    onAddLink = onAddCrossInvestigationLink,
                    onRemoveLink = onRemoveCrossInvestigationLink
                )
                EngineWorkspaceTab.ASSESSMENT -> AssessmentSection(
                    dossier = dossier,
                    onUpdateEvidentialAssessment = onUpdateEvidentialAssessment
                )
                EngineWorkspaceTab.COMPARATIVE_ASSESSMENT -> ComparativeAssessmentSection(
                    dossier = dossier,
                    onUpdateAssessment = onUpdateComparativeAssessment
                )
                EngineWorkspaceTab.NEXT_STEPS -> NextStepsSection(
                    dossier = dossier,
                    onUpdateFollowUpSteps = onUpdateFollowUpSteps
                )
                EngineWorkspaceTab.TEACH_IT_BACK -> TeachItBackSection(
                    dossier = dossier,
                    onUpdateTeachItBack = onUpdateTeachItBack
                )
            }
        }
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

    if (pendingAiDisclosure != null) {
        AiTransmissionDisclosureDialog(
            disclosure = pendingAiDisclosure,
            onConfirmSend = onConfirmAiTransmission,
            onDismiss = onDismissAiDisclosure
        )
    }
}

// =========================================================================
// SECTION A: INVESTIGATION OVERVIEW
// =========================================================================

@Composable
private fun OverviewSection(
    dossier: InvestigationDossier,
    dateFormat: SimpleDateFormat,
    isAiBackendConfigured: Boolean,
    onUpdateWorkingClaim: (String) -> Unit,
    onUpdateStatus: (InvestigationStatus) -> Unit,
    onSelectTab: (EngineWorkspaceTab) -> Unit
) {
    var isEditingWorkingClaim by remember { mutableStateOf(false) }
    var workingClaimInput by remember(dossier.workingClaimText) {
        mutableStateOf(dossier.effectiveWorkingClaim)
    }
    var showStatusDropdown by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepSlate),
                border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = AmberIllumination,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "INVESTIGATION PRINCIPLE",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberIllumination,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "“Truth Lens helps you distinguish what a claim asserts, what the evidence establishes, what interpretation adds, what remains uncertain, and what could justify changing your mind.”",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Serif,
                            lineHeight = 20.sp
                        ),
                        color = TextPrimary
                    )
                    Text(
                        text = "THE GOAL IS NOT TO ALWAYS HAVE AN ANSWER. THE GOAL IS TO KNOW HOW TO TEST ONE.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Original Claim vs Working Claim
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "CLAIM EVOLUTION",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DeepSlate,
                        border = BorderStroke(0.5.dp, TextMuted.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ORIGINAL CLAIM (HISTORICAL PRESERVATION)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Preserved",
                                    tint = TextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "“${dossier.originalClaimText}”",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif),
                                color = TextSecondary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DeepSlate,
                        border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "WORKING CLAIM (REFINED PROPOSITION)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberIllumination,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = { isEditingWorkingClaim = !isEditingWorkingClaim },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(
                                        text = if (isEditingWorkingClaim) "Cancel" else "Refine",
                                        color = AmberIllumination,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }

                            if (isEditingWorkingClaim) {
                                OutlinedTextField(
                                    value = workingClaimInput,
                                    onValueChange = { workingClaimInput = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("working_claim_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AmberIllumination,
                                        unfocusedBorderColor = LensBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        onUpdateWorkingClaim(workingClaimInput)
                                        isEditingWorkingClaim = false
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AmberIllumination,
                                        contentColor = MidnightNavy
                                    ),
                                    modifier = Modifier.testTag("save_working_claim_button")
                                ) {
                                    Text("Save Working Claim", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Text(
                                    text = "“${dossier.effectiveWorkingClaim}”",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Status & Metadata Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "INVESTIGATION STATUS",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureCyan,
                            fontWeight = FontWeight.Bold
                        )

                        Box {
                            OutlinedButton(
                                onClick = { showStatusDropdown = true },
                                border = BorderStroke(1.dp, ApertureCyan)
                            ) {
                                Text(dossier.status.label, color = ApertureCyan)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = ApertureCyan)
                            }

                            DropdownMenu(
                                expanded = showStatusDropdown,
                                onDismissRequest = { showStatusDropdown = false }
                            ) {
                                InvestigationStatus.values().forEach { status ->
                                    DropdownMenuItem(
                                        text = { Text(status.label) },
                                        onClick = {
                                            onUpdateStatus(status)
                                            showStatusDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = LensBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Created", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                dateFormat.format(Date(dossier.createdAtEpochMs)),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Last Modified", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                dateFormat.format(Date(dossier.lastModifiedEpochMs)),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        item {
            EvidenceReviewSummaryCard(
                summary = dossier.evidenceReviewSummary,
                onViewEvidence = { onSelectTab(EngineWorkspaceTab.EVIDENCE) },
                onViewDiscrepancies = { onSelectTab(EngineWorkspaceTab.DISCREPANCIES) }
            )
        }

        item {
            AiOverviewStatusCard(
                dossier = dossier,
                isBackendConfigured = isAiBackendConfigured,
                onOpenDecomposeTab = { onSelectTab(EngineWorkspaceTab.DECOMPOSE) }
            )
        }

        item {
            Text(
                text = "WORKSPACE SECTIONS",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkspaceShortcutRow(
                    title = "B. Claim Decomposition",
                    subtitle = "${dossier.effectiveSubclaims.size} subclaim(s) identified",
                    badge = if (dossier.effectiveSubclaims.isEmpty()) "NEEDS WORK" else "ACTIVE",
                    onClick = { onSelectTab(EngineWorkspaceTab.DECOMPOSE) }
                )
                WorkspaceShortcutRow(
                    title = "C. Words & Definitions",
                    subtitle = "${dossier.effectiveDefinedTerms.size} term(s) defined",
                    badge = if (dossier.effectiveDefinedTerms.isEmpty()) "PENDING" else "DEFINED",
                    onClick = { onSelectTab(EngineWorkspaceTab.WORDS) }
                )
                WorkspaceShortcutRow(
                    title = "D. Evidence Ledger",
                    subtitle = "${dossier.effectiveEvidenceLedger.size} item(s) logged (Defaults to UNVERIFIED)",
                    badge = "${dossier.effectiveEvidenceLedger.size} ITEMS",
                    onClick = { onSelectTab(EngineWorkspaceTab.EVIDENCE) }
                )
                val unresolvedDiscCount = dossier.sourceDiscrepancies.count { !it.isResolved }
                WorkspaceShortcutRow(
                    title = "Source Discrepancies",
                    subtitle = if (unresolvedDiscCount > 0) "$unresolvedDiscCount unresolved discrepancy/ies" else "No open discrepancies",
                    badge = if (unresolvedDiscCount > 0) "OPEN ($unresolvedDiscCount)" else "CLEAR",
                    onClick = { onSelectTab(EngineWorkspaceTab.DISCREPANCIES) }
                )
                WorkspaceShortcutRow(
                    title = "E. Scripture & Context",
                    subtitle = "${dossier.scriptureContexts.size} passage(s) examined",
                    badge = "${dossier.scriptureContexts.size} PASSAGES",
                    onClick = { onSelectTab(EngineWorkspaceTab.SCRIPTURE) }
                )
                val bridgeCount = dossier.argumentMap.premises.count { it.isBridgeAssumption }
                WorkspaceShortcutRow(
                    title = "F. Assumptions & Logic Map",
                    subtitle = "${dossier.argumentMap.premises.size} premises · $bridgeCount bridge assumptions",
                    badge = if (bridgeCount > 0) "BRIDGED" else "UNMAPPED",
                    onClick = { onSelectTab(EngineWorkspaceTab.ARGUMENT) }
                )
                WorkspaceShortcutRow(
                    title = "G & H. Steelman & Countercase",
                    subtitle = "Fair defense vs rigorous substantive objection",
                    badge = if (dossier.steelmanDetails.mainArgument.isNotBlank()) "MAPPED" else "EMPTY",
                    onClick = { onSelectTab(EngineWorkspaceTab.STEELMAN) }
                )
                WorkspaceShortcutRow(
                    title = "J. Assessment & Uncertainty",
                    subtitle = dossier.evidentialAssessment?.category?.label ?: "Provisional Assessment Needed",
                    badge = dossier.evidentialAssessment?.category?.name ?: "PROVISIONAL",
                    onClick = { onSelectTab(EngineWorkspaceTab.ASSESSMENT) }
                )
                WorkspaceShortcutRow(
                    title = "L. Teach It Back",
                    subtitle = "6 synthesis prompts & transparent self-review",
                    badge = if (dossier.teachItBack.selfChecklistFairRepresentation) "CHECKED" else "PENDING",
                    onClick = { onSelectTab(EngineWorkspaceTab.TEACH_IT_BACK) }
                )
            }
        }
    }
}

@Composable
private fun WorkspaceShortcutRow(
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = LensCardBackground,
        border = BorderStroke(0.5.dp, LensBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = DeepSlate,
                border = BorderStroke(0.5.dp, ApertureCyan.copy(alpha = 0.4f))
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// =========================================================================
// SECTION B: CLAIM DECOMPOSITION
// =========================================================================

@Composable
private fun SubclaimsDecompositionSection(
    dossier: InvestigationDossier,
    onUpdateSubclaims: (List<DecomposedSubclaimItem>) -> Unit,
    isAiBackendConfigured: Boolean = false,
    isAiRequestInProgress: Boolean = false,
    aiStatusMessage: String? = null,
    aiErrorMessage: String? = null,
    aiErrorIssues: List<String> = emptyList(),
    pendingClarificationFocusPrompt: String? = null,
    onPrepareAiClaimDecomposition: (focusQuestion: String?) -> Unit = {},
    onCancelAiRequest: () -> Unit = {},
    onDismissAiMessages: () -> Unit = {},
    onAcceptAiProposal: (
        envelopeId: String,
        selectedSubclaims: List<AiProposedSubclaim>,
        selectedTerms: List<AiProposedTerm>,
        selectedAssumptions: List<AiProposedAssumption>,
        selectedQuestions: List<AiProposedClarificationQuestion>,
        selectedCitations: List<AiProposedCitation>,
        editedNotes: String,
        wasEdited: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onRejectAiProposal: (envelopeId: String, reasonNote: String) -> Unit = { _, _ -> },
    onRequestAiClarification: (envelopeId: String, questionText: String) -> Unit = { _, _ -> },
    onCompareInterpretation: () -> Unit = {},
    onAskForEvidence: () -> Unit = {},
    onMarkAiProposalUnverified: (envelopeId: String) -> Unit = {},
    onSaveAiQuestionsAsOpenQuestions: (envelopeId: String, questions: List<String>) -> Unit = { _, _ -> }
) {
    val subclaims = remember(dossier.richSubclaims, dossier.decomposedSubclaims) {
        dossier.effectiveSubclaims.toMutableList()
    }
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "CLAIM DECOMPOSITION",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Break complex claims into separate, verifiable assertions. A claim is only as strong as its required subclaims.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            AiClaimDecompositionAssistantCard(
                dossier = dossier,
                isBackendConfigured = isAiBackendConfigured,
                isRequestInProgress = isAiRequestInProgress,
                aiStatusMessage = aiStatusMessage,
                aiErrorMessage = aiErrorMessage,
                aiErrorIssues = aiErrorIssues,
                initialFocusPrompt = pendingClarificationFocusPrompt,
                onRequestDecomposition = onPrepareAiClaimDecomposition,
                onCancelRequest = onCancelAiRequest,
                onDismissMessages = onDismissAiMessages
            )
        }

        if (dossier.aiProposals.isNotEmpty()) {
            item {
                Text(
                    text = "AI PROPOSAL REVIEW QUEUE (${dossier.aiProposals.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
            items(dossier.aiProposals.reversed(), key = { "ai_prop_${it.id}" }) { envelope ->
                AiProposalReviewCard(
                    envelope = envelope,
                    onAcceptSelected = { subclaimsSel, termsSel, assumptionsSel, questionsSel, citationsSel, notes, wasEdited ->
                        onAcceptAiProposal(
                            envelope.id,
                            subclaimsSel,
                            termsSel,
                            assumptionsSel,
                            questionsSel,
                            citationsSel,
                            notes,
                            wasEdited
                        )
                    },
                    onReject = { reason -> onRejectAiProposal(envelope.id, reason) },
                    onRequestClarification = { q -> onRequestAiClarification(envelope.id, q) },
                    onCompareInterpretation = onCompareInterpretation,
                    onAskForEvidence = onAskForEvidence,
                    onMarkUnverified = { onMarkAiProposalUnverified(envelope.id) },
                    onSaveQuestionsAsOpenQuestions = { qs -> onSaveAiQuestionsAsOpenQuestions(envelope.id, qs) }
                )
            }
        }

        item {
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberIllumination,
                    contentColor = MidnightNavy
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_subclaim_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Decomposed Subclaim", fontWeight = FontWeight.Bold)
            }
        }

        if (subclaims.isEmpty()) {
            item {
                EmptySectionPlaceholder(
                    text = "No subclaims decomposed yet. Break the working claim down into distinct factual, interpretive, inferential, or evaluative propositions."
                )
            }
        } else {
            items(subclaims, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                    border = BorderStroke(1.dp, LensBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ApertureCyan.copy(alpha = 0.15f),
                                    border = BorderStroke(0.5.dp, ApertureCyan)
                                ) {
                                    Text(
                                        text = item.classification.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ApertureCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (item.isAiAssistedOrigin) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = AmberIllumination.copy(alpha = 0.15f),
                                        border = BorderStroke(0.5.dp, AmberIllumination)
                                    ) {
                                        Text(
                                            text = "AI PROPOSAL · ${item.provenance.label.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberIllumination,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    val updated = subclaims.filter { it.id != item.id }
                                    onUpdateSubclaims(updated)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                            }
                        }

                        Text(
                            text = item.wording,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        if (item.whyItMatters.isNotBlank()) {
                            Text(
                                text = "Why it matters: ${item.whyItMatters}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        if (item.evidenceNeeded.isNotBlank()) {
                            Text(
                                text = "Evidence needed: ${item.evidenceNeeded}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberIllumination
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var wordingInput by remember { mutableStateOf("") }
        var whyInput by remember { mutableStateOf("") }
        var classificationInput by remember { mutableStateOf(SubclaimClassification.INTERPRETIVE) }
        var evidenceInput by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LensCardBackground,
                border = BorderStroke(1.dp, LensBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Add Decomposed Subclaim",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = wordingInput,
                        onValueChange = { wordingInput = it },
                        label = { Text("Subclaim Statement") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = whyInput,
                        onValueChange = { whyInput = it },
                        label = { Text("Why this matters to the main claim") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Classification", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SubclaimClassification.values()) { cls ->
                            FilterChip(
                                selected = classificationInput == cls,
                                onClick = { classificationInput = cls },
                                label = { Text(cls.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = evidenceInput,
                        onValueChange = { evidenceInput = it },
                        label = { Text("Evidence needed to establish") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddDialog = false }) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (wordingInput.isNotBlank()) {
                                    val newItem = DecomposedSubclaimItem(
                                        wording = wordingInput.trim(),
                                        whyItMatters = whyInput.trim(),
                                        classification = classificationInput,
                                        evidenceNeeded = evidenceInput.trim()
                                    )
                                    val updated = subclaims + newItem
                                    onUpdateSubclaims(updated)
                                    showAddDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy)
                        ) {
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION C: WORDS AND DEFINITIONS
// =========================================================================

@Composable
private fun WordsAndDefinitionsSection(
    dossier: InvestigationDossier,
    onUpdateDefinedTerms: (List<DefinedTermItem>) -> Unit
) {
    val terms = remember(dossier.richDefinedTerms, dossier.keyTermsToDefine) {
        dossier.effectiveDefinedTerms.toMutableList()
    }
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "WORDS & DEFINITIONS",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Identify ambiguities, differing historical definitions, and semantic shifts. Clarity of terms prevents talking past evidence.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberIllumination,
                    contentColor = MidnightNavy
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_defined_term_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Define Key Term", fontWeight = FontWeight.Bold)
            }
        }

        if (terms.isEmpty()) {
            item {
                EmptySectionPlaceholder(
                    text = "No key terms defined yet. Select or input the crucial terms in the claim and note how their meanings change the argument."
                )
            }
        } else {
            items(terms, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                    border = BorderStroke(1.dp, LensBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "“${item.term}”",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AmberIllumination
                            )
                            IconButton(
                                onClick = {
                                    val updated = terms.filter { it.id != item.id }
                                    onUpdateDefinedTerms(updated)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                            }
                        }

                        Text(
                            text = "Proposed Meaning: ${item.proposedMeaning}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )

                        if (item.alternativeMeanings.isNotEmpty()) {
                            Text(
                                text = "Alternative Meanings: ${item.alternativeMeanings.joinToString("; ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }

                        if (item.whyDistinctionMatters.isNotBlank()) {
                            Text(
                                text = "Why distinction matters: ${item.whyDistinctionMatters}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApertureCyan
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var termText by remember { mutableStateOf("") }
        var proposedMeaning by remember { mutableStateOf("") }
        var alternatives by remember { mutableStateOf("") }
        var whyDistinction by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LensCardBackground,
                border = BorderStroke(1.dp, LensBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Define Key Term",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = termText,
                        onValueChange = { termText = it },
                        label = { Text("Term or Phrase") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = proposedMeaning,
                        onValueChange = { proposedMeaning = it },
                        label = { Text("Proposed Meaning in Context") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = alternatives,
                        onValueChange = { alternatives = it },
                        label = { Text("Alternative Meanings (comma-separated)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = whyDistinction,
                        onValueChange = { whyDistinction = it },
                        label = { Text("Why distinction matters") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddDialog = false }) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (termText.isNotBlank() && proposedMeaning.isNotBlank()) {
                                    val altList = alternatives.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                    val newItem = DefinedTermItem(
                                        term = termText.trim(),
                                        proposedMeaning = proposedMeaning.trim(),
                                        alternativeMeanings = altList,
                                        whyDistinctionMatters = whyDistinction.trim()
                                    )
                                    onUpdateDefinedTerms(terms + newItem)
                                    showAddDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy)
                        ) {
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION D: EVIDENCE LEDGER
// =========================================================================

@Composable
private fun EvidenceLedgerSection(
    dossier: InvestigationDossier,
    onUpdateEvidenceLedger: (List<EvidenceLedgerItem>) -> Unit,
    onUpdateEvidenceItem: (EvidenceLedgerItem) -> Unit = {},
    onAddSourceDiscrepancy: (SourceDiscrepancyItem) -> Unit = {}
) {
    val ledger = remember(dossier.evidenceLedger, dossier.evidenceToExamine) {
        dossier.effectiveEvidenceLedger.toMutableList()
    }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<EvidenceLedgerItem?>(null) }
    var discrepancyForEvidence by remember { mutableStateOf<EvidenceLedgerItem?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "EVIDENCE LEDGER",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Catalog sources, data, and citations. Keep evidence distinct from interpretation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Critical Verification Rule Warning Banner
        item {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = DeepSlate,
                border = BorderStroke(1.dp, Color(0xFFFF9800))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFFFF9800),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Source verification defaults to UNVERIFIED. An assertion that a source exists does not establish its content, context, or credibility.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            }
        }

        item {
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberIllumination,
                    contentColor = MidnightNavy
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_evidence_item_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log Evidence Item", fontWeight = FontWeight.Bold)
            }
        }

        if (ledger.isEmpty()) {
            item {
                EmptySectionPlaceholder(
                    text = "No evidence logged yet. Record specific scripture passages, historical records, archaeological artifacts, or scholarly references."
                )
            }
        } else {
            items(ledger, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                    border = BorderStroke(1.dp, LensBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = when (item.category) {
                                        EvidenceCategory.DIRECT -> Color(0xFF2E7D32).copy(alpha = 0.2f)
                                        EvidenceCategory.CHALLENGING -> Color(0xFFC62828).copy(alpha = 0.2f)
                                        else -> ApertureCyan.copy(alpha = 0.2f)
                                    },
                                    border = BorderStroke(0.5.dp, ApertureCyan)
                                ) {
                                    Text(
                                        text = item.category.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ApertureCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (item.verificationStatus == EvidenceVerificationStatus.UNVERIFIED) Color(0xFFFF9800).copy(alpha = 0.2f) else DeepSlate,
                                    border = BorderStroke(0.5.dp, if (item.verificationStatus == EvidenceVerificationStatus.UNVERIFIED) Color(0xFFFF9800) else TextMuted)
                                ) {
                                    Text(
                                        text = item.verificationStatus.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.verificationStatus == EvidenceVerificationStatus.UNVERIFIED) Color(0xFFFF9800) else TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    val updated = ledger.filter { it.id != item.id }
                                    onUpdateEvidenceLedger(updated)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                            }
                        }

                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        if (!item.sourceTitle.isNullOrBlank()) {
                            Text(
                                text = "Source: ${item.sourceTitle}${if (!item.passageOrPageLocation.isNullOrBlank()) " (${item.passageOrPageLocation})" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberIllumination
                            )
                        }

                        // Dimension Badges: Access, Content, Context, Relevance
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = DeepSlate,
                                border = BorderStroke(0.5.dp, ApertureCyan.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = item.sourceAccessMethod.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApertureCyan,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = DeepSlate,
                                border = BorderStroke(0.5.dp, if (item.isUserReportedCheck) Color(0xFF81C784) else AmberIllumination)
                            ) {
                                Text(
                                    text = if (item.isUserReportedCheck) "User-Reported Check" else "Unverified by User",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.isUserReportedCheck) Color(0xFF81C784) else AmberIllumination,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "Content: ${item.quotationContentCheck.label} · Context: ${item.contextCheck.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )

                        Text(
                            text = "Relevance: ${item.claimRelevance.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureCyan
                        )

                        if (!item.actualQuotationOrPassageExamined.isNullOrBlank()) {
                            Text(
                                text = "Examined Passage: “${item.actualQuotationOrPassageExamined}”",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        if (item.userInterpretation.isNotBlank()) {
                            Text(
                                text = "Interpretation: ${item.userInterpretation}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }

                        // Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { editingItem = item },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("verify_evidence_${item.id}")
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Verify / Details", style = MaterialTheme.typography.labelSmall)
                            }

                            OutlinedButton(
                                onClick = { discrepancyForEvidence = item },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("log_discrepancy_${item.id}")
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(14.dp), tint = AmberIllumination)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Discrepancy", style = MaterialTheme.typography.labelSmall, color = AmberIllumination)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var desc by remember { mutableStateOf("") }
        var source by remember { mutableStateOf("") }
        var citation by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(EvidenceCategory.SUPPORTING) }
        var verificationStatus by remember { mutableStateOf(EvidenceVerificationStatus.UNVERIFIED) }
        var interpretation by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LensCardBackground,
                border = BorderStroke(1.dp, LensBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Log Evidence Item",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Evidence Description") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = source,
                        onValueChange = { source = it },
                        label = { Text("Source Title / Document") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = citation,
                        onValueChange = { citation = it },
                        label = { Text("Citation / Location (e.g. John 1:1, p. 42)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Evidence Category", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(EvidenceCategory.values()) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text("Verification Status (Defaults to UNVERIFIED)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(EvidenceVerificationStatus.values()) { status ->
                            FilterChip(
                                selected = verificationStatus == status,
                                onClick = { verificationStatus = status },
                                label = { Text(status.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = interpretation,
                        onValueChange = { interpretation = it },
                        label = { Text("What you believe this proves") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddDialog = false }) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (desc.isNotBlank()) {
                                    val newItem = EvidenceLedgerItem(
                                        description = desc.trim(),
                                        sourceTitle = source.trim().ifEmpty { null },
                                        passageOrPageLocation = citation.trim().ifEmpty { null },
                                        category = category,
                                        verificationStatus = verificationStatus,
                                        userInterpretation = interpretation.trim()
                                    )
                                    onUpdateEvidenceLedger(ledger + newItem)
                                    showAddDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy)
                        ) {
                            Text("Log Item", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (editingItem != null) {
        EditEvidenceVerificationDialog(
            evidenceItem = editingItem!!,
            subclaims = dossier.effectiveSubclaims,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                onUpdateEvidenceItem(updated)
                val updatedList = ledger.map { if (it.id == updated.id) updated else it }
                onUpdateEvidenceLedger(updatedList)
                editingItem = null
            }
        )
    }

    if (discrepancyForEvidence != null) {
        LogDiscrepancyDialog(
            initialEvidenceId = discrepancyForEvidence!!.id,
            initialSourceTitle = discrepancyForEvidence!!.sourceTitle ?: discrepancyForEvidence!!.description,
            onDismiss = { discrepancyForEvidence = null },
            onSave = { disc ->
                onAddSourceDiscrepancy(disc)
                discrepancyForEvidence = null
            }
        )
    }
}

// =========================================================================
// SECTION E: SCRIPTURE AND CONTEXT WORKSPACE
// =========================================================================

@Composable
private fun ScriptureContextSection(
    dossier: InvestigationDossier,
    onUpdateScriptureContexts: (List<ScriptureContextItem>) -> Unit
) {
    val contexts = remember(dossier.scriptureContexts) { dossier.scriptureContexts.toMutableList() }
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "SCRIPTURE & CONTEXT WORKSPACE",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Examine texts across concentric circles of context: immediate verse, section, book, historical setting, and whole canon.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = DeepSlate,
                border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = AmberIllumination,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Biblical text entered here is recorded by the user for study. TRUTH LENS™ does not independently authenticate translations, textual variants, or historical provenance.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            }
        }

        item {
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberIllumination,
                    contentColor = MidnightNavy
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_scripture_context_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Scripture Reference", fontWeight = FontWeight.Bold)
            }
        }

        if (contexts.isEmpty()) {
            item {
                EmptySectionPlaceholder(
                    text = "No scripture passages analyzed in this workspace yet. Add a passage to trace literary flow, historical background, and canonical parallels."
                )
            }
        } else {
            items(contexts, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                    border = BorderStroke(1.dp, LensBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.book} ${item.chapterAndVerse} (${item.translation ?: "ESV"})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AmberIllumination
                            )
                            IconButton(
                                onClick = {
                                    val updated = contexts.filter { it.id != item.id }
                                    onUpdateScriptureContexts(updated)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                            }
                        }

                        if (!item.exactWordingExamined.isNullOrBlank()) {
                            Text(
                                text = "Exact Wording Examined: “${item.exactWordingExamined}”",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = DeepSlate,
                                border = BorderStroke(0.5.dp, if (item.isWordingExaminedByUser) Color(0xFF81C784) else AmberIllumination)
                            ) {
                                Text(
                                    text = if (item.isWordingExaminedByUser) "User-Examined Wording" else "Unverified Wording",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.isWordingExaminedByUser) Color(0xFF81C784) else AmberIllumination,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (item.immediateLiteraryContext.isNotBlank()) {
                            Text(
                                text = "Immediate Literary Context: ${item.immediateLiteraryContext}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }

                        if (item.historicalCulturalContext.isNotBlank()) {
                            Text(
                                text = "Historical & Cultural Context: ${item.historicalCulturalContext}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        if (item.canonicalConnections.isNotBlank() || item.proposedCanonicalConnection.isNotBlank()) {
                            Text(
                                text = "Canonical Connections: ${listOf(item.canonicalConnections, item.proposedCanonicalConnection).filter { it.isNotBlank() }.joinToString("; ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ApertureCyan
                            )
                        }

                        if (item.applicationToClaim.isNotBlank()) {
                            Text(
                                text = "Application to Claim: ${item.applicationToClaim}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var book by remember { mutableStateOf("") }
        var ref by remember { mutableStateOf("") }
        var translationInput by remember { mutableStateOf("ESV") }
        var wording by remember { mutableStateOf("") }
        var isExaminedByUser by remember { mutableStateOf(false) }
        var literaryContext by remember { mutableStateOf("") }
        var historicalContext by remember { mutableStateOf("") }
        var canonConnections by remember { mutableStateOf("") }
        var applicationToClaim by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LensCardBackground,
                border = BorderStroke(1.dp, LensBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .padding(vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Add Scripture Reference",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = book,
                            onValueChange = { book = it },
                            label = { Text("Book") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ref,
                            onValueChange = { ref = it },
                            label = { Text("Chapter:Verse") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = translationInput,
                        onValueChange = { translationInput = it },
                        label = { Text("Translation (e.g. ESV, NASB, NIV)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = wording,
                        onValueChange = { wording = it },
                        label = { Text("Exact Examined Passage Wording") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isExaminedByUser = !isExaminedByUser }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isExaminedByUser,
                            onCheckedChange = { isExaminedByUser = it }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "I have directly verified this passage in the translation",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }

                    OutlinedTextField(
                        value = literaryContext,
                        onValueChange = { literaryContext = it },
                        label = { Text("Immediate literary context") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = historicalContext,
                        onValueChange = { historicalContext = it },
                        label = { Text("Historical & cultural setting") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = canonConnections,
                        onValueChange = { canonConnections = it },
                        label = { Text("Canonical cross-references") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = applicationToClaim,
                        onValueChange = { applicationToClaim = it },
                        label = { Text("Application to proposition / claim") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddDialog = false }) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (book.isNotBlank() && ref.isNotBlank()) {
                                    val newItem = ScriptureContextItem(
                                        book = book.trim(),
                                        chapterAndVerse = ref.trim(),
                                        translation = translationInput.trim(),
                                        exactWordingExamined = wording.trim().ifEmpty { null },
                                        isWordingExaminedByUser = isExaminedByUser,
                                        immediateLiteraryContext = literaryContext.trim(),
                                        historicalCulturalContext = historicalContext.trim(),
                                        canonicalConnections = canonConnections.trim(),
                                        applicationToClaim = applicationToClaim.trim()
                                    )
                                    onUpdateScriptureContexts(contexts + newItem)
                                    showAddDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy)
                        ) {
                            Text("Save Reference", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION F: ASSUMPTIONS AND ARGUMENT STRUCTURE
// =========================================================================

@Composable
private fun ArgumentStructureSection(
    dossier: InvestigationDossier,
    onUpdateArgumentMap: (ArgumentStructureMap) -> Unit
) {
    val currentMap = dossier.argumentMap
    var showAddPremiseDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ARGUMENT MAP & ASSUMPTIONS",
                    style = MaterialTheme.typography.titleMedium,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Map the premises that lead to the conclusion. Identify implicit steps and test the bridge.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // "CHECK THE BRIDGE" Rule Banner
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DeepSlate,
                border = BorderStroke(1.dp, AmberIllumination)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Handyman,
                        contentDescription = null,
                        tint = AmberIllumination,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "CHECK THE BRIDGE PRINCIPLE",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberIllumination,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "The connection between premise and conclusion is usually an unstated bridge assumption. If the bridge fails, true premises do not save the conclusion.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Premises List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PREMISES & BRIDGES (${currentMap.premises.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )

                Button(
                    onClick = { showAddPremiseDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ApertureCyan, contentColor = MidnightNavy),
                    modifier = Modifier.testTag("add_premise_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Premise", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (currentMap.premises.isEmpty()) {
            item {
                EmptySectionPlaceholder(text = "No premises added yet. State the individual propositions the argument relies upon.")
            }
        } else {
            items(currentMap.premises, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                    border = BorderStroke(1.dp, LensBorder),
                    shape = RoundedCornerShape(12.dp)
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
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (item.isBridgeAssumption) AmberIllumination.copy(alpha = 0.2f) else Color(0xFF2E7D32).copy(alpha = 0.2f),
                                border = BorderStroke(0.5.dp, if (item.isBridgeAssumption) AmberIllumination else Color(0xFF2E7D32))
                            ) {
                                Text(
                                    text = if (item.isBridgeAssumption) "BRIDGE ASSUMPTION" else "STATED PREMISE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.isBridgeAssumption) AmberIllumination else Color(0xFF81C784),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    val updated = currentMap.premises.filter { it.id != item.id }
                                    onUpdateArgumentMap(currentMap.copy(premises = updated))
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                            }
                        }

                        Text(
                            text = item.statement,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        if (item.supportingReason.isNotBlank()) {
                            Text(
                                text = "Reason: ${item.supportingReason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ApertureCyan
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddPremiseDialog) {
        var statementInput by remember { mutableStateOf("") }
        var isBridge by remember { mutableStateOf(false) }
        var reasonInput by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddPremiseDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LensCardBackground,
                border = BorderStroke(1.dp, LensBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Add Argument Premise",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = statementInput,
                        onValueChange = { statementInput = it },
                        label = { Text("Premise Statement") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isBridge, onCheckedChange = { isBridge = it })
                        Text("This is a Bridge Assumption (unstated connection)", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }

                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it },
                        label = { Text("Supporting reason or evidence") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddPremiseDialog = false }) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (statementInput.isNotBlank()) {
                                    val newPremise = ArgumentPremiseItem(
                                        statement = statementInput.trim(),
                                        isBridgeAssumption = isBridge,
                                        supportingReason = reasonInput.trim()
                                    )
                                    onUpdateArgumentMap(currentMap.copy(premises = currentMap.premises + newPremise))
                                    showAddPremiseDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy)
                        ) {
                            Text("Save Premise", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION G: STRONGEST SUPPORTING CASE (STEELMAN)
// =========================================================================

@Composable
private fun SteelmanSection(
    dossier: InvestigationDossier,
    onUpdateSteelmanDetails: (SteelmanCaseDetails) -> Unit
) {
    val details = dossier.steelmanDetails

    var mainArg by remember(details.mainArgument) {
        mutableStateOf(if (details.mainArgument.isNotBlank()) details.mainArgument else (dossier.strongestSupportingArgument?.content ?: ""))
    }
    var strongestEv by remember(details.strongestEvidence) { mutableStateOf(details.strongestEvidence) }
    var keyAssumptions by remember(details.keyAssumptions) { mutableStateOf(details.keyAssumptions) }
    var defenderPerspective by remember(details.defenderConsiderations) { mutableStateOf(details.defenderConsiderations) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "STRONGEST SUPPORTING CASE (STEELMAN)",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Present the affirmative case in its most fair, defensible, and robust form. Avoid weak caricatures.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            OutlinedTextField(
                value = mainArg,
                onValueChange = {
                    mainArg = it
                    onUpdateSteelmanDetails(details.copy(mainArgument = it))
                },
                label = { Text("Core Affirmative Argument") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("steelman_main_arg_input")
            )
        }

        item {
            OutlinedTextField(
                value = strongestEv,
                onValueChange = {
                    strongestEv = it
                    onUpdateSteelmanDetails(details.copy(strongestEvidence = it))
                },
                label = { Text("Strongest Supporting Evidence") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = keyAssumptions,
                onValueChange = {
                    keyAssumptions = it
                    onUpdateSteelmanDetails(details.copy(keyAssumptions = it))
                },
                label = { Text("Key Assumptions Required") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = defenderPerspective,
                onValueChange = {
                    defenderPerspective = it
                    onUpdateSteelmanDetails(details.copy(defenderConsiderations = it))
                },
                label = { Text("What a fair-minded, knowledgeable defender would say") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// =========================================================================
// SECTION H: STRONGEST COUNTERCASE
// =========================================================================

@Composable
private fun CountercaseSection(
    dossier: InvestigationDossier,
    onUpdateCountercaseDetails: (CountercaseDetails) -> Unit
) {
    val details = dossier.countercaseDetails

    var centralObjection by remember(details.centralObjection) {
        mutableStateOf(if (details.centralObjection.isNotBlank()) details.centralObjection else (dossier.strongestCounterargument?.content ?: ""))
    }
    var challengingEvidence by remember(details.challengingEvidence) { mutableStateOf(details.challengingEvidence) }
    var altInterpretations by remember(details.alternativeInterpretations) { mutableStateOf(details.alternativeInterpretations) }
    var missingPremises by remember(details.missingPremises) { mutableStateOf(details.missingPremises) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "STRONGEST COUNTERCASE",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFFF6B6B),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Articulate the most serious, substantive objections. What data or scriptures challenge the claim?",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            OutlinedTextField(
                value = centralObjection,
                onValueChange = {
                    centralObjection = it
                    onUpdateCountercaseDetails(details.copy(centralObjection = it))
                },
                label = { Text("Central Substantive Objection") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("countercase_central_objection_input")
            )
        }

        item {
            OutlinedTextField(
                value = challengingEvidence,
                onValueChange = {
                    challengingEvidence = it
                    onUpdateCountercaseDetails(details.copy(challengingEvidence = it))
                },
                label = { Text("Strongest Challenging Evidence") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = altInterpretations,
                onValueChange = {
                    altInterpretations = it
                    onUpdateCountercaseDetails(details.copy(alternativeInterpretations = it))
                },
                label = { Text("Alternative Interpretations Fitting Data") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = missingPremises,
                onValueChange = {
                    missingPremises = it
                    onUpdateCountercaseDetails(details.copy(missingPremises = it))
                },
                label = { Text("Missing Premises or Logical Vulnerabilities") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// =========================================================================
// SECTION I: COMPETING INTERPRETATIONS
// =========================================================================

@Composable
private fun CompetingInterpretationsSection(
    dossier: InvestigationDossier,
    onUpdateCompetingInterpretations: (List<CompetingInterpretationEntry>) -> Unit
) {
    val list = remember(dossier.competingInterpretationsList) {
        dossier.competingInterpretationsList.toMutableList()
    }
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "COMPETING INTERPRETATIONS",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "When evidence is open to multiple readings, catalog each interpretation's required premises and key difficulties.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberIllumination,
                    contentColor = MidnightNavy
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_competing_interpretation_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Competing Interpretation", fontWeight = FontWeight.Bold)
            }
        }

        if (list.isEmpty()) {
            item {
                EmptySectionPlaceholder(
                    text = "No competing interpretations logged. Record alternate traditions, hermeneutical readings, or historical models."
                )
            }
        } else {
            items(list, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                    border = BorderStroke(1.dp, LensBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ApertureCyan
                            )
                            IconButton(
                                onClick = {
                                    val updated = list.filter { it.id != item.id }
                                    onUpdateCompetingInterpretations(updated)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                            }
                        }

                        Text(
                            text = item.assertion,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )

                        if (item.strongestConsideration.isNotBlank()) {
                            Text(
                                text = "Strongest consideration: ${item.strongestConsideration}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberIllumination
                            )
                        }

                        if (item.principalDifficulty.isNotBlank()) {
                            Text(
                                text = "Principal difficulty: ${item.principalDifficulty}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFF6B6B)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var titleInput by remember { mutableStateOf("") }
        var assertionInput by remember { mutableStateOf("") }
        var strongPointInput by remember { mutableStateOf("") }
        var difficultyInput by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LensCardBackground,
                border = BorderStroke(1.dp, LensBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Add Competing Interpretation",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Interpretation Title / School") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = assertionInput,
                        onValueChange = { assertionInput = it },
                        label = { Text("What this interpretation asserts") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = strongPointInput,
                        onValueChange = { strongPointInput = it },
                        label = { Text("Strongest consideration in its favor") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = difficultyInput,
                        onValueChange = { difficultyInput = it },
                        label = { Text("Principal difficulty or vulnerability") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddDialog = false }) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (titleInput.isNotBlank() && assertionInput.isNotBlank()) {
                                    val newItem = CompetingInterpretationEntry(
                                        title = titleInput.trim(),
                                        assertion = assertionInput.trim(),
                                        strongestConsideration = strongPointInput.trim(),
                                        principalDifficulty = difficultyInput.trim()
                                    )
                                    onUpdateCompetingInterpretations(list + newItem)
                                    showAddDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy)
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION J: ASSESSMENT AND UNCERTAINTY
// =========================================================================

@Composable
private fun AssessmentSection(
    dossier: InvestigationDossier,
    onUpdateEvidentialAssessment: (EvidentialAssessmentDetails) -> Unit
) {
    val assessment = dossier.evidentialAssessment ?: EvidentialAssessmentDetails()
    var category by remember(assessment.category) { mutableStateOf(assessment.category) }
    var centralReason by remember(assessment.centralReason) { mutableStateOf(assessment.centralReason) }
    var uncertainty by remember(assessment.remainingUncertainty) { mutableStateOf(assessment.remainingUncertainty) }
    var whatCouldChangeMind by remember(assessment.whatCouldChangeAssessment) { mutableStateOf(assessment.whatCouldChangeAssessment) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ASSESSMENT & UNCERTAINTY",
                    style = MaterialTheme.typography.titleMedium,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Assess the weight of evidence while explicitly cataloging uncertainty and conditions for revision.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "PROVISIONAL EVIDENTIAL CATEGORY",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("assessment_category_picker")
                    ) {
                        items(EvidentialAssessmentCategory.values()) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = {
                                    category = cat
                                    onUpdateEvidentialAssessment(assessment.copy(category = cat))
                                },
                                label = {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (category == cat) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            )
                        }
                    }

                    Text(
                        text = "Current: ${category.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = centralReason,
                onValueChange = {
                    centralReason = it
                    onUpdateEvidentialAssessment(assessment.copy(centralReason = it))
                },
                label = { Text("Central Reason for this Assessment") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = uncertainty,
                onValueChange = {
                    uncertainty = it
                    onUpdateEvidentialAssessment(assessment.copy(remainingUncertainty = it))
                },
                label = { Text("What Remains Genuinely Uncertain") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = whatCouldChangeMind,
                onValueChange = {
                    whatCouldChangeMind = it
                    onUpdateEvidentialAssessment(assessment.copy(whatCouldChangeAssessment = it))
                },
                label = { Text("What Evidence / Discovery Would Change Your Mind?") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// =========================================================================
// SECTION K: NEXT INVESTIGATIVE STEPS
// =========================================================================

@Composable
private fun NextStepsSection(
    dossier: InvestigationDossier,
    onUpdateFollowUpSteps: (List<InvestigativeFollowUpStep>) -> Unit
) {
    val steps = remember(dossier.followUpSteps, dossier.nextInvestigativeSteps) {
        dossier.effectiveFollowUpSteps.toMutableList()
    }
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "NEXT INVESTIGATIVE STEPS",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Concrete research tasks, primary documents to consult, or commentaries to examine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        item {
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberIllumination,
                    contentColor = MidnightNavy
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_follow_up_step_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Research Task", fontWeight = FontWeight.Bold)
            }
        }

        if (steps.isEmpty()) {
            item {
                EmptySectionPlaceholder(
                    text = "No investigative steps planned. Formulate specific tasks (e.g. 'Read historical background in Keener', 'Compare verses 4-8 in Greek')."
                )
            }
        } else {
            items(steps, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                    border = BorderStroke(1.dp, LensBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Checkbox(
                            checked = item.isCompleted,
                            onCheckedChange = { checked ->
                                val updated = steps.map {
                                    if (it.id == item.id) it.copy(isCompleted = checked) else it
                                }
                                onUpdateFollowUpSteps(updated)
                            }
                        )

                        Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isCompleted) TextMuted else TextPrimary
                            )
                            if (item.notes.isNotBlank()) {
                                Text(
                                    text = "Notes: ${item.notes}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberIllumination
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                val updated = steps.filter { it.id != item.id }
                                onUpdateFollowUpSteps(updated)
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFFF6B6B))
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var taskInput by remember { mutableStateOf("") }
        var notesInput by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LensCardBackground,
                border = BorderStroke(1.dp, LensBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Add Research Task",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = taskInput,
                        onValueChange = { taskInput = it },
                        label = { Text("Task Description") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it },
                        label = { Text("Source or Method to Pursue") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddDialog = false }) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (taskInput.isNotBlank()) {
                                    val newStep = InvestigativeFollowUpStep(
                                        description = taskInput.trim(),
                                        notes = notesInput.trim()
                                    )
                                    onUpdateFollowUpSteps(steps + newStep)
                                    showAddDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberIllumination, contentColor = MidnightNavy)
                        ) {
                            Text("Save Task", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// SECTION L: TEACH IT BACK
// =========================================================================

@Composable
private fun TeachItBackSection(
    dossier: InvestigationDossier,
    onUpdateTeachItBack: (TeachItBackSynthesis) -> Unit
) {
    val synth = dossier.teachItBack

    var coreClaim by remember(synth.claimAssertionSummary) { mutableStateOf(synth.claimAssertionSummary) }
    var mainEvidence by remember(synth.evidenceEstablishedSummary) { mutableStateOf(synth.evidenceEstablishedSummary) }
    var strongestObjections by remember(synth.strongestCounterargumentSummary) { mutableStateOf(synth.strongestCounterargumentSummary) }
    var keyAssumptions by remember(synth.keyAssumptionsSummary) { mutableStateOf(synth.keyAssumptionsSummary) }
    var whatUncertain by remember(synth.remainingUncertaintySummary) { mutableStateOf(synth.remainingUncertaintySummary) }
    var whatChangeMind by remember(synth.changeConditionSummary) { mutableStateOf(synth.changeConditionSummary) }

    var check1 by remember(synth.selfChecklistFairRepresentation) { mutableStateOf(synth.selfChecklistFairRepresentation) }
    var check2 by remember(synth.selfChecklistDistinguishedTextFromOpinion) { mutableStateOf(synth.selfChecklistDistinguishedTextFromOpinion) }
    var check3 by remember(synth.selfChecklistAddressedStrongestCountercase) { mutableStateOf(synth.selfChecklistAddressedStrongestCountercase) }
    var check4 by remember(synth.selfChecklistPreservedOpenQuestions) { mutableStateOf(synth.selfChecklistPreservedOpenQuestions) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "TEACH IT BACK",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "“If you cannot explain a claim, its evidence, its strongest objection, and why thoughtful people disagree in plain language, you do not yet understand it.”",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Serif),
                    color = AmberIllumination
                )
            }
        }

        item {
            OutlinedTextField(
                value = coreClaim,
                onValueChange = {
                    coreClaim = it
                    onUpdateTeachItBack(synth.copy(claimAssertionSummary = it))
                },
                label = { Text("1. The Core Claim in Plain Language") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("teach_it_back_summary_input")
            )
        }

        item {
            OutlinedTextField(
                value = mainEvidence,
                onValueChange = {
                    mainEvidence = it
                    onUpdateTeachItBack(synth.copy(evidenceEstablishedSummary = it))
                },
                label = { Text("2. The Main Evidence (Why people hold it)") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = strongestObjections,
                onValueChange = {
                    strongestObjections = it
                    onUpdateTeachItBack(synth.copy(strongestCounterargumentSummary = it))
                },
                label = { Text("3. The Strongest Objections (Substantive pushback)") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = keyAssumptions,
                onValueChange = {
                    keyAssumptions = it
                    onUpdateTeachItBack(synth.copy(keyAssumptionsSummary = it))
                },
                label = { Text("4. Key Assumptions Required") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = whatUncertain,
                onValueChange = {
                    whatUncertain = it
                    onUpdateTeachItBack(synth.copy(remainingUncertaintySummary = it))
                },
                label = { Text("5. What Remains Uncertain (Open gaps)") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            OutlinedTextField(
                value = whatChangeMind,
                onValueChange = {
                    whatChangeMind = it
                    onUpdateTeachItBack(synth.copy(changeConditionSummary = it))
                },
                label = { Text("6. What Would Change My Mind") },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, LensBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "BEREAN SELF-REVIEW CHECKLIST",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = check1,
                            onCheckedChange = {
                                check1 = it
                                onUpdateTeachItBack(synth.copy(selfChecklistFairRepresentation = it))
                            }
                        )
                        Text("Accurate representation without strawmanning", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = check2,
                            onCheckedChange = {
                                check2 = it
                                onUpdateTeachItBack(synth.copy(selfChecklistDistinguishedTextFromOpinion = it))
                            }
                        )
                        Text("Distinguished what text/data proves from user interpretation", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = check3,
                            onCheckedChange = {
                                check3 = it
                                onUpdateTeachItBack(synth.copy(selfChecklistAddressedStrongestCountercase = it))
                            }
                        )
                        Text("Addressed strongest countercase in its most defensible form", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = check4,
                            onCheckedChange = {
                                check4 = it
                                onUpdateTeachItBack(synth.copy(selfChecklistPreservedOpenQuestions = it))
                            },
                            modifier = Modifier.testTag("teach_it_back_save_button")
                        )
                        Text("Acknowledged remaining uncertainty and open questions", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySectionPlaceholder(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DeepSlate,
        border = BorderStroke(0.5.dp, LensBorder)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
