package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.ui.screens.*
import com.example.ui.theme.TruthLensTheme
import com.example.viewmodel.Screen
import com.example.viewmodel.TruthLensViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TruthLensViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TruthLensTheme(darkTheme = true) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    TruthLensApp(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun TruthLensApp(
    viewModel: TruthLensViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val progress by viewModel.playerProgress.collectAsState()

    when (uiState.currentScreen) {
        Screen.HOME -> {
            HomeScreen(
                progress = progress,
                isFirstRunVisible = uiState.isFirstRunModalVisible,
                onContinueJourney = {
                    viewModel.startLevel(progress.highestUnlockedLevel.coerceAtMost(12))
                },
                onOpenCampaign = {
                    viewModel.navigateTo(Screen.CAMPAIGN)
                },
                onStartDailyBerean = {
                    viewModel.startDailyBerean()
                },
                onOpenAtlas = {
                    viewModel.navigateTo(Screen.KNOWLEDGE_ATLAS)
                },
                onOpenNotebook = {
                    viewModel.openBereanNotebook()
                },
                onDismissFirstRun = {
                    viewModel.dismissFirstRun()
                },
                modifier = modifier
            )
        }

        Screen.CAMPAIGN -> {
            CampaignScreen(
                progress = progress,
                onSelectLevel = { levelNum ->
                    viewModel.startLevel(levelNum)
                },
                onViewCompletionSummary = {
                    viewModel.navigateTo(Screen.CAMPAIGN_COMPLETED)
                },
                onBack = {
                    viewModel.navigateTo(Screen.HOME)
                },
                modifier = modifier
            )
        }

        Screen.LEVEL_INTRO, Screen.LEVEL_ACTIVE -> {
            LevelScreen(
                state = uiState,
                onBeginActive = {
                    viewModel.beginActiveLevel()
                },
                onSelectOption = { optId ->
                    viewModel.selectOption(optId)
                },
                onClassifyStatement = { statementId, classification ->
                    viewModel.classifyStatement(statementId, classification)
                },
                onSelectBridge = { bridgeId ->
                    viewModel.selectBridge(bridgeId)
                },
                onToggleRevealLayer = { layerId ->
                    viewModel.toggleRevealLayer(layerId)
                },
                onOpenHintDialog = {
                    viewModel.openHintDialog()
                },
                onDismissHintDialog = {
                    viewModel.dismissHintDialog()
                },
                onUnlockNextHint = {
                    viewModel.unlockNextHint()
                },
                onOpenConfidenceDialog = {
                    viewModel.openConfidenceDialog()
                },
                onDismissConfidenceDialog = {
                    viewModel.dismissConfidenceDialog()
                },
                onSelectConfidence = { conf ->
                    viewModel.selectConfidence(conf)
                },
                onSelectDontKnow = { reason ->
                    viewModel.selectDontKnow(reason)
                },
                onSubmitAssessment = {
                    viewModel.submitAssessment()
                },
                onBack = {
                    if (uiState.isDailyBerean) {
                        viewModel.navigateTo(Screen.HOME)
                    } else {
                        viewModel.navigateTo(Screen.CAMPAIGN)
                    }
                },
                onToggleHighlightTerm = { termId ->
                    viewModel.toggleHighlightTerm(termId)
                },
                onSetTermClarification = { termId, cat ->
                    viewModel.setTermClarification(termId, cat)
                },
                onToggleCompetingMeaning = { meaningId ->
                    viewModel.toggleCompetingMeaning(meaningId)
                },
                onSelectWordsMatterFollowUp = { optId ->
                    viewModel.selectWordsMatterFollowUp(optId)
                },
                onCategorizeCard = { cardId, cat ->
                    viewModel.categorizeEvidenceCard(cardId, cat)
                },
                onAnswerEvidenceFollowUp = { qId, optId ->
                    viewModel.answerEvidenceFollowUp(qId, optId)
                },
                onSelectContextLayer = { layer ->
                    viewModel.selectContextLayer(layer)
                },
                onToggleContextDetail = { detailId ->
                    viewModel.toggleContextDetail(detailId)
                },
                onSelectComparisonOption = { optId ->
                    viewModel.selectComparisonOption(optId)
                },
                onSelectFindAssumptionOption = { optId ->
                    viewModel.selectFindAssumptionOption(optId)
                },
                onToggleFindAssumptionAssumption = { assumpId ->
                    viewModel.toggleFindAssumptionAssumption(assumpId)
                },
                onSelectBridgeOutcome = { outcomeId ->
                    viewModel.selectBridgeOutcome(outcomeId)
                },
                onAssignCardRole = { cardId, role ->
                    viewModel.assignCardRole(cardId, role)
                },
                onSelectStructureAnswer1 = { optId ->
                    viewModel.selectStructureAnswer1(optId)
                },
                onSelectStructureAnswer2 = { optId ->
                    viewModel.selectStructureAnswer2(optId)
                },
                onSelectSecondChallengeAnswer = { optId ->
                    viewModel.selectSecondChallengeAnswer(optId)
                },
                onToggleAdditionalEvidence = { evId ->
                    viewModel.toggleAdditionalEvidence(evId)
                },
                onSelectSteelmanRepresentation = { optId ->
                    viewModel.selectSteelmanRepresentation(optId)
                },
                onToggleSteelmanConsideration = { consId ->
                    viewModel.toggleSteelmanConsideration(consId)
                },
                onToggleSteelmanCriterion = { repId, critId ->
                    viewModel.toggleSteelmanCriterion(repId, critId)
                },
                onSelectSteelmanInvestigate = { optId ->
                    viewModel.selectSteelmanInvestigate(optId)
                },
                onClassifyObjection = { id, classification ->
                    viewModel.classifyCountercaseObjection(id, classification)
                },
                onSelectCountercaseOption = { optId ->
                    viewModel.selectCountercaseOption(optId)
                },
                onToggleReverseTheLensCategory = { catId ->
                    viewModel.toggleReverseTheLensCategory(catId)
                },
                onAnswerReverseTheLensFinding = { fId, optId ->
                    viewModel.answerReverseTheLensFinding(fId, optId)
                },
                onSelectReverseTheLensConclusion = { optId ->
                    viewModel.selectReverseTheLensConclusion(optId)
                },
                onUpdateTransferClaimInput = { text ->
                    viewModel.updateTransferClaimInput(text)
                },
                onToggleTransferKeyTerm = { term ->
                    viewModel.toggleTransferKeyTerm(term)
                },
                onUpdateTransferCustomTerm = { text ->
                    viewModel.updateTransferCustomTerm(text)
                },
                onUpdateTransferEvidenceInput = { text ->
                    viewModel.updateTransferEvidenceInput(text)
                },
                onUpdateTransferContextInput = { text ->
                    viewModel.updateTransferContextInput(text)
                },
                onUpdateTransferAssumptionsInput = { text ->
                    viewModel.updateTransferAssumptionsInput(text)
                },
                onUpdateTransferSteelmanInput = { text ->
                    viewModel.updateTransferSteelmanInput(text)
                },
                onUpdateTransferCountercaseInput = { text ->
                    viewModel.updateTransferCountercaseInput(text)
                },
                onSelectTransferConclusionCategory = { cat ->
                    viewModel.selectTransferConclusionCategory(cat)
                },
                onUpdateTransferNextStepInput = { text ->
                    viewModel.updateTransferNextStepInput(text)
                },
                modifier = modifier
            )
        }

        Screen.LEVEL_FEEDBACK -> {
            val feedback = uiState.currentFeedback
            if (feedback != null) {
                FeedbackScreen(
                    feedback = feedback,
                    levelNumber = uiState.activeLevel.levelNumber,
                    onProceedNext = {
                        if (uiState.isDailyBerean) {
                            viewModel.navigateTo(Screen.HOME)
                        } else {
                            viewModel.proceedToNextLevel()
                        }
                    },
                    onRetry = {
                        viewModel.retryLevel()
                    },
                    onSaveFeedbackFeeling = { feeling ->
                        viewModel.saveFeedbackFeeling(feeling)
                    },
                    onFlagConcern = { type, desc ->
                        viewModel.flagConcern(type, desc)
                    },
                    onInvestigateMoreDeeply = {
                        viewModel.openDeepLensDossier(Screen.LEVEL_FEEDBACK)
                    },
                    modifier = modifier
                )
            } else {
                viewModel.navigateTo(Screen.CAMPAIGN)
            }
        }

        Screen.DAILY_BEREAN -> {
            // Handled via startDailyBerean -> LEVEL_INTRO with isDailyBerean flag
            viewModel.startDailyBerean()
        }

        Screen.KNOWLEDGE_ATLAS -> {
            KnowledgeAtlasScreen(
                onBack = {
                    viewModel.navigateTo(Screen.HOME)
                },
                modifier = modifier
            )
        }

        Screen.CAMPAIGN_COMPLETED -> {
            CampaignCompletedScreen(
                progress = progress,
                onOpenAtlas = {
                    viewModel.navigateTo(Screen.KNOWLEDGE_ATLAS)
                },
                onRevisitCampaign = {
                    viewModel.navigateTo(Screen.CAMPAIGN)
                },
                onStartDailyBerean = {
                    viewModel.startDailyBerean()
                },
                onBackHome = {
                    viewModel.navigateTo(Screen.HOME)
                },
                onOpenDeepLensDossier = {
                    viewModel.openDeepLensDossier(Screen.CAMPAIGN_COMPLETED)
                },
                onOpenNotebook = {
                    viewModel.openBereanNotebook()
                },
                modifier = modifier
            )
        }

        Screen.BEREAN_NOTEBOOK -> {
            val filteredSummaries = viewModel.getFilteredNotebookSummaries()
            BereanNotebookScreen(
                summaries = filteredSummaries,
                searchQuery = uiState.notebookSearchQuery,
                activeFilter = uiState.notebookActiveFilter,
                activeSort = uiState.notebookActiveSort,
                hasDeletedDossierToRestore = uiState.hasDeletedDossierToRestore,
                allTags = viewModel.getAllTags(),
                selectedTag = uiState.notebookSelectedTag,
                onSelectTag = { viewModel.setNotebookSelectedTag(it) },
                onSearchQueryChange = { viewModel.setNotebookSearchQuery(it) },
                onFilterChange = { viewModel.setNotebookFilter(it) },
                onSortChange = { viewModel.setNotebookSort(it) },
                onOpenDossier = { viewModel.openNotebookDossier(it) },
                onCreateNewInvestigation = { title, claim, status, tags ->
                    viewModel.createNewInvestigation(title, claim, status, tags)
                },
                onCreateFromTransferDraft = { viewModel.saveTransferDraftToNotebook() },
                onRenameDossier = { id, title -> viewModel.renameInvestigation(id, title) },
                onDuplicateDossier = { viewModel.duplicateInvestigation(it) },
                onDeleteDossier = { viewModel.deleteInvestigation(it) },
                onUndoDelete = { viewModel.undoDeleteInvestigation() },
                onImportDossierJson = { json, mode -> viewModel.importInvestigationJson(json, mode) },
                onGetDossierTextForExport = { viewModel.getDossierTextForExport(it) },
                onGetDossierJsonForExport = { viewModel.getDossierJsonForExport(it) },
                onOpenDeepLens = { viewModel.openDeepLensInvestigation(it) },
                onOpenKnowledgeGraph = { viewModel.openKnowledgeGraph() },
                onRenameTag = { old, new -> viewModel.renameTagAcrossArchive(old, new) },
                onDeleteTag = { viewModel.deleteTagAcrossArchive(it) },
                onGenerateMarkdown = { id, isComp -> if (isComp) viewModel.generateComparisonMarkdown(id) else viewModel.generateInvestigationMarkdown(id) },
                onGeneratePdf = { ctx, id, isComp, file -> if (isComp) viewModel.generateComparisonPdf(ctx, id, file) else viewModel.generateInvestigationPdf(ctx, id, file) },
                onPreviewMarkdown = { title, md -> viewModel.openDocumentPreview(title, md) },
                onGetDossier = { viewModel.getDossierById(it) },
                startupRecoveryWarnings = uiState.startupRecoveryWarnings,
                onDismissStartupWarnings = { viewModel.dismissStartupRecoveryWarnings() },
                onOpenBackupRestore = { viewModel.openBackupRestoreDialog() },
                onBack = { viewModel.navigateTo(Screen.HOME) },
                modifier = modifier
            )

            if (uiState.showBackupRestoreDialog) {
                BackupAndRestoreDialog(
                    totalDossierCount = viewModel.getAllDossierSummaries().size,
                    uniqueTagCount = viewModel.getAllTags().size,
                    isOperationInProgress = uiState.isBackupOperationInProgress,
                    inspectionResult = uiState.backupInspectionResult,
                    statusMessage = uiState.backupStatusMessage,
                    errorMessage = uiState.backupErrorMessage,
                    onCreateBackupToUri = { uri, pwd -> viewModel.createBackupToUri(uri, pwd) },
                    onCreateBackupShareFile = { pwd, onReady -> viewModel.createBackupShareFile(pwd, onReady) },
                    onInspectBackupFromUri = { uri, pwd -> viewModel.inspectBackupFromUri(uri, pwd) },
                    onRetryPassword = { pwd -> viewModel.retryPendingBackupPassword(pwd) },
                    onExecuteRestore = { mode, strat -> viewModel.executeRestoreFromValidatedBackup(mode, strat) },
                    onCancelRestorePreview = { viewModel.cancelBackupRestorePreview() },
                    onClearMessages = { viewModel.clearBackupMessages() },
                    onDismiss = { viewModel.closeBackupRestoreDialog() }
                )
            }
        }

        Screen.DEEP_LENS_DOSSIER -> {
            DeepLensDossierScreen(
                dossier = uiState.currentDossier,
                onUpdateTitle = { text ->
                    viewModel.updateDossierTitle(text)
                },
                onUpdateClaimText = { text ->
                    viewModel.updateDossierClaimText(text)
                },
                onUpdateStatus = { status ->
                    viewModel.updateDossierStatus(status)
                },
                onUpdateTags = { tags ->
                    viewModel.updateDossierTags(tags)
                },
                onUpdateUserNotes = { notes ->
                    viewModel.updateDossierUserNotes(notes)
                },
                onUpdateProvisionalConclusion = { text ->
                    viewModel.updateDossierProvisionalConclusion(text)
                },
                onUpdateUnresolvedQuestion = { text ->
                    viewModel.updateDossierUnresolvedQuestions(text)
                },
                onDuplicate = {
                    uiState.currentDossier?.id?.let { viewModel.duplicateInvestigation(it) }
                },
                onExportHumanReadableText = {
                    viewModel.getHumanReadableDossierExport()
                },
                onExportJsonText = {
                    viewModel.getDossierJsonExport()
                },
                onOpenDeepLensEngine = {
                    uiState.currentDossier?.id?.let { viewModel.openDeepLensInvestigation(it) }
                },
                onGenerateMarkdown = { isComp ->
                    uiState.currentDossier?.id?.let { id ->
                        if (isComp) viewModel.generateComparisonMarkdown(id) else viewModel.generateInvestigationMarkdown(id)
                    }
                },
                onGeneratePdf = { ctx, isComp, file ->
                    uiState.currentDossier?.id?.let { id ->
                        if (isComp) viewModel.generateComparisonPdf(ctx, id, file) else viewModel.generateInvestigationPdf(ctx, id, file)
                    }
                },
                onPreviewMarkdown = { title, md -> viewModel.openDocumentPreview(title, md) },
                onClose = {
                    viewModel.closeDeepLensDossier()
                },
                modifier = modifier
            )
        }

        Screen.DEEP_LENS_INVESTIGATION -> {
            DeepLensEngineScreen(
                dossier = uiState.currentDossier,
                onUpdateWorkingClaim = { viewModel.updateWorkingClaim(it) },
                onUpdateSubclaims = { viewModel.updateSubclaims(it) },
                onUpdateDefinedTerms = { viewModel.updateDefinedTerms(it) },
                onUpdateEvidenceLedger = { viewModel.updateEvidenceLedger(it) },
                onUpdateScriptureContexts = { viewModel.updateScriptureContexts(it) },
                onUpdateArgumentMap = { viewModel.updateArgumentMap(it) },
                onUpdateSteelmanDetails = { viewModel.updateSteelmanDetails(it) },
                onUpdateCountercaseDetails = { viewModel.updateCountercaseDetails(it) },
                onUpdateCompetingInterpretations = { viewModel.updateCompetingInterpretations(it) },
                onUpdateEvidentialAssessment = { viewModel.updateEvidentialAssessment(it) },
                onUpdateFollowUpSteps = { viewModel.updateFollowUpSteps(it) },
                onUpdateTeachItBack = { viewModel.updateTeachItBack(it) },
                onUpdateStatus = { viewModel.updateDossierStatus(it) },
                onExportHumanReadableText = { viewModel.getHumanReadableDossierExport() },
                onExportJsonText = { viewModel.getDossierJsonExport() },
                onClose = { viewModel.closeDeepLensInvestigation() },
                onUpdateSourceDiscrepancies = { viewModel.updateSourceDiscrepancies(it) },
                onAddSourceDiscrepancy = { viewModel.addSourceDiscrepancy(it) },
                onResolveSourceDiscrepancy = { id, res -> viewModel.resolveSourceDiscrepancy(id, res) },
                onUpdateEvidenceItem = { viewModel.updateEvidenceItem(it) },
                onUpdateHermeneuticalFrameworks = { viewModel.updateHermeneuticalFrameworks(it) },
                onUpdateInterpretiveOperations = { viewModel.updateInterpretiveOperations(it) },
                onUpdateInterpretationComparisons = { viewModel.updateInterpretationComparisons(it) },
                onUpdateCanonicalSynthesis = { viewModel.updateCanonicalSynthesis(it) },
                onUpdateVisualArgumentTree = { viewModel.updateVisualArgumentTree(it) },
                onUpdateCrossInvestigationLinks = { viewModel.updateCrossInvestigationLinks(it) },
                onAddCrossInvestigationLink = { viewModel.addCrossInvestigationLink(it) },
                onRemoveCrossInvestigationLink = { viewModel.removeCrossInvestigationLink(it) },
                onUpdateComparativeAssessment = { viewModel.updateComparativeAssessment(it) },
                availableDossiers = viewModel.getAllDossierSummaries(),
                onGenerateMarkdown = { isComp ->
                    uiState.currentDossier?.id?.let { id ->
                        if (isComp) viewModel.generateComparisonMarkdown(id) else viewModel.generateInvestigationMarkdown(id)
                    }
                },
                onGeneratePdf = { ctx, isComp, file ->
                    uiState.currentDossier?.id?.let { id ->
                        if (isComp) viewModel.generateComparisonPdf(ctx, id, file) else viewModel.generateInvestigationPdf(ctx, id, file)
                    }
                },
                onPreviewMarkdown = { title, md -> viewModel.openDocumentPreview(title, md) },
                isAiBackendConfigured = uiState.isAiBackendConfigured,
                isAiRequestInProgress = uiState.isAiRequestInProgress,
                pendingAiDisclosure = uiState.pendingAiDisclosure,
                aiStatusMessage = uiState.aiStatusMessage,
                aiErrorMessage = uiState.aiErrorMessage,
                aiErrorIssues = uiState.aiErrorIssues,
                pendingClarificationFocusPrompt = uiState.pendingClarificationFocusPrompt,
                onPrepareAiClaimDecomposition = { focusQ ->
                    viewModel.prepareAiClaimDecomposition(focusQuestion = focusQ)
                },
                onConfirmAiTransmission = { viewModel.confirmAndSubmitAiClaimDecomposition() },
                onCancelAiRequest = { viewModel.cancelAiClaimDecomposition() },
                onDismissAiDisclosure = { viewModel.dismissAiDisclosure() },
                onDismissAiMessages = { viewModel.clearAiMessages() },
                onAcceptAiProposal = { envId, scs, terms, assumps, qs, cits, notes, edited ->
                    viewModel.acceptAiProposal(envId, scs, terms, assumps, qs, cits, notes, edited)
                },
                onRejectAiProposal = { envId, reason -> viewModel.rejectAiProposal(envId, reason) },
                onRequestAiClarification = { envId, q -> viewModel.requestAiProposalClarification(envId, q) },
                onMarkAiProposalUnverified = { envId -> viewModel.markAiProposalUnverified(envId) },
                onSaveAiQuestionsAsOpenQuestions = { envId, qs ->
                    viewModel.saveAiProposalQuestionsAsOpenQuestions(envId, qs)
                },
                modifier = modifier
            )
        }

        Screen.KNOWLEDGE_GRAPH -> {
            val graph = viewModel.buildKnowledgeGraph(
                filterType = uiState.knowledgeGraphFilterType,
                connectedOnly = uiState.knowledgeGraphConnectedOnly
            )
            KnowledgeGraphScreen(
                graph = graph,
                activeFilter = uiState.knowledgeGraphFilterType,
                onFilterChange = { viewModel.setKnowledgeGraphFilter(it) },
                onOpenDossier = { viewModel.openNotebookDossier(it) },
                onBack = { viewModel.navigateTo(Screen.BEREAN_NOTEBOOK) },
                connectedOnly = uiState.knowledgeGraphConnectedOnly,
                onConnectedOnlyChange = { viewModel.setKnowledgeGraphConnectedOnly(it) },
                modifier = modifier
            )
        }

        Screen.DOCUMENT_EXPORT_PREVIEW -> {
            DocumentPreviewScreen(
                title = uiState.exportDocumentTitle,
                markdownContent = uiState.exportDocumentMarkdown ?: "",
                onBack = { viewModel.closeDocumentPreview() },
                modifier = modifier
            )
        }
    }
}
