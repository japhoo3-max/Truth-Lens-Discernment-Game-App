package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.*
import com.example.core.model.*
import com.example.game.engine.ScoringEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class Screen {
    HOME,
    CAMPAIGN,
    LEVEL_INTRO,
    LEVEL_ACTIVE,
    LEVEL_FEEDBACK,
    DAILY_BEREAN,
    KNOWLEDGE_ATLAS,
    CAMPAIGN_COMPLETED,
    DEEP_LENS_DOSSIER,
    BEREAN_NOTEBOOK,
    DEEP_LENS_INVESTIGATION,
    KNOWLEDGE_GRAPH,
    DOCUMENT_EXPORT_PREVIEW
}

data class UiState(
    val currentScreen: Screen = Screen.HOME,
    val activeLevel: LevelDefinition = CampaignDataProvider.campaignLevels.first(),
    val isFirstRunModalVisible: Boolean = false,
    val selectedOptionId: String? = null,
    val userClassifications: Map<String, StatementClassification> = emptyMap(),
    val selectedBridgeId: String? = null,
    val revealedLayers: Set<String> = emptySet(),
    val unlockedHintTier: Int = 0,
    val showHintDialog: Boolean = false,
    val showConfidenceDialog: Boolean = false,
    val selectedConfidence: ConfidenceLevel? = null,
    val isDontKnowSelected: Boolean = false,
    val selectedDontKnowReason: IDontKnowReason? = null,
    val attemptsCount: Int = 1,
    val currentFeedback: FeedbackResult? = null,
    val isDailyBerean: Boolean = false,

    // --- Phase 2: Level 4 (Words Matter) State ---
    val highlightedTermIds: Set<String> = emptySet(),
    val termClarifications: Map<String, TermClarificationCategory> = emptyMap(),
    val selectedCompetingMeanings: Set<String> = emptySet(),
    val wordsMatterFollowUpOptionId: String? = null,

    // --- Phase 2: Level 5 (Evidence or Assertion) State ---
    val cardCategoryMap: Map<String, EvidenceCardCategory> = emptyMap(),
    val evidenceFollowUpAnswers: Map<String, String> = emptyMap(),

    // --- Phase 2: Level 6 (Context Matters) State ---
    val currentContextLayer: ContextLayerType = ContextLayerType.VERSE,
    val inspectedContextLayers: Set<ContextLayerType> = setOf(ContextLayerType.VERSE),
    val selectedContextDetailIds: Set<String> = emptySet(),
    val selectedComparisonOptionId: String? = null,

    // --- Phase 3: Level 7 (Find the Assumption) State ---
    val findAssumptionSelectedOptionId: String? = null,
    val findAssumptionSelectedAssumptionIds: Set<String> = emptySet(),
    val findAssumptionSelectedBridgeOutcomeId: String? = null,

    // --- Phase 3: Level 8 (Build the Argument) State ---
    val buildArgumentCardRoles: Map<String, ArgumentRole> = emptyMap(),
    val buildArgumentStructureAnswer1: String? = null,
    val buildArgumentStructureAnswer2: String? = null,
    val buildArgumentSecondChallengeAnswer: String? = null,
    val buildArgumentSelectedEvidenceIds: Set<String> = emptySet(),

    // --- Phase 3: Level 9 (Steelman) State ---
    val steelmanSelectedRepresentationId: String? = null,
    val steelmanSelectedConsiderationIds: Set<String> = emptySet(),
    val steelmanEvaluatedCriteriaMap: Map<String, Set<String>> = emptyMap(),
    val steelmanInvestigateAnswerId: String? = null,

    // --- Phase 4: Level 10 (Countercase) State ---
    val countercaseClassifications: Map<String, ObjectionResponseClassification> = emptyMap(),
    val countercaseSelectedOptionId: String? = null,

    // --- Phase 4: Level 11 (Reverse the Lens) State ---
    val reverseTheLensSelectedCategoryIds: Set<String> = emptySet(),
    val reverseTheLensFindingAnswers: Map<String, String> = emptyMap(),
    val reverseTheLensConclusionOptionId: String? = null,

    // --- Phase 4: Level 12 (Transfer Test) State ---
    val transferClaimInput: String = "",
    val transferSelectedKeyTerms: Set<String> = emptySet(),
    val transferCustomTermInput: String = "",
    val transferEvidenceInput: String = "",
    val transferContextInput: String = "",
    val transferAssumptionsInput: String = "",
    val transferSteelmanInput: String = "",
    val transferCountercaseInput: String = "",
    val transferConclusionCategory: String = "",
    val transferNextStepInput: String = "",

    // --- Phase 6: Deep Lens Claim Handoff State ---
    val currentDossier: InvestigationDossier? = null,
    val previousScreenBeforeDossier: Screen = Screen.CAMPAIGN_COMPLETED,

    // --- Phase 7 & 12: Berean Notebook State ---
    val notebookSearchQuery: String = "",
    val notebookActiveFilter: NotebookFilter = NotebookFilter.ALL,
    val notebookActiveSort: NotebookSort = NotebookSort.LAST_MODIFIED,
    val notebookSelectedTag: String? = null,
    val hasDeletedDossierToRestore: Boolean = false,
    val knowledgeGraphFilterType: InvestigationLinkType? = null,
    val exportDocumentMarkdown: String? = null,
    val exportDocumentTitle: String = "",
    val previousScreenBeforeExport: Screen = Screen.BEREAN_NOTEBOOK,
    val showTagManagerDialog: Boolean = false,

    // --- Phase 13: Complete Backup, Recovery & Large-Archive Scalability State ---
    val knowledgeGraphConnectedOnly: Boolean = false,
    val startupRecoveryWarnings: List<String> = emptyList(),
    val showBackupRestoreDialog: Boolean = false,
    val isBackupOperationInProgress: Boolean = false,
    val backupInspectionResult: BackupInspectionResult? = null,
    val backupStatusMessage: String? = null,
    val backupErrorMessage: String? = null,
    val pendingRestoreUriString: String? = null,

    // --- Phase 14: AI-Assisted Investigation Engine (Unverified Proposal Workflow) ---
    val isAiBackendConfigured: Boolean = false,
    val isAiRequestInProgress: Boolean = false,
    val pendingAiDisclosure: AiTransmissionDisclosure? = null,
    val aiStatusMessage: String? = null,
    val aiErrorMessage: String? = null,
    val aiErrorIssues: List<String> = emptyList(),
    val pendingClarificationFocusPrompt: String? = null
)

class TruthLensViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TruthLensRepository(application)
    private val handoffService: InvestigationHandoffService = InvestigationHandoffServiceImpl()
    private val notebookRepository = BereanNotebookRepository(application, handoffService, repository)
    private val exportService: ResearchDocumentExportService = ResearchDocumentExportService(handoffService)
    private var aiInvestigationService: AiInvestigationService = RemoteAiInvestigationService()
    private var activeAiRequestJob: kotlinx.coroutines.Job? = null

    val playerProgress: StateFlow<PlayerProgress> = repository.playerProgress
    val notebookSummaries: StateFlow<List<DossierArchiveSummary>> = notebookRepository.summaries

    private val _uiState = MutableStateFlow(
        UiState(
            isFirstRunModalVisible = repository.isFirstRun(),
            startupRecoveryWarnings = notebookRepository.getStartupRecoveryWarnings(),
            isAiBackendConfigured = aiInvestigationService.isBackendConfigured()
        )
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun navigateTo(screen: Screen) {
        _uiState.value = _uiState.value.copy(currentScreen = screen)
    }

    fun dismissFirstRun() {
        repository.setFirstRunCompleted()
        _uiState.value = _uiState.value.copy(isFirstRunModalVisible = false)
    }

    fun startLevel(levelNumber: Int) {
        val level = CampaignDataProvider.campaignLevels.find { it.levelNumber == levelNumber }
            ?: CampaignDataProvider.campaignLevels.first()

        val transferDraft = if (levelNumber == 12) repository.loadTransferTestDraft() else TransferTestDraft()

        _uiState.value = _uiState.value.copy(
            activeLevel = level,
            currentScreen = Screen.LEVEL_INTRO,
            selectedOptionId = null,
            userClassifications = emptyMap(),
            selectedBridgeId = null,
            revealedLayers = emptySet(),
            unlockedHintTier = 0,
            showHintDialog = false,
            showConfidenceDialog = false,
            selectedConfidence = null,
            isDontKnowSelected = false,
            selectedDontKnowReason = null,
            attemptsCount = 1,
            currentFeedback = null,
            isDailyBerean = false,
            // Reset Phase 2 States
            highlightedTermIds = emptySet(),
            termClarifications = emptyMap(),
            selectedCompetingMeanings = emptySet(),
            wordsMatterFollowUpOptionId = null,
            cardCategoryMap = emptyMap(),
            evidenceFollowUpAnswers = emptyMap(),
            currentContextLayer = ContextLayerType.VERSE,
            inspectedContextLayers = setOf(ContextLayerType.VERSE),
            selectedContextDetailIds = emptySet(),
            selectedComparisonOptionId = null,
            // Reset Phase 3 States
            findAssumptionSelectedOptionId = null,
            findAssumptionSelectedAssumptionIds = emptySet(),
            findAssumptionSelectedBridgeOutcomeId = null,
            buildArgumentCardRoles = emptyMap(),
            buildArgumentStructureAnswer1 = null,
            buildArgumentStructureAnswer2 = null,
            buildArgumentSecondChallengeAnswer = null,
            buildArgumentSelectedEvidenceIds = emptySet(),
            steelmanSelectedRepresentationId = null,
            steelmanSelectedConsiderationIds = emptySet(),
            steelmanEvaluatedCriteriaMap = emptyMap(),
            steelmanInvestigateAnswerId = null,
            // Reset Phase 4 States
            countercaseClassifications = emptyMap(),
            countercaseSelectedOptionId = null,
            reverseTheLensSelectedCategoryIds = emptySet(),
            reverseTheLensFindingAnswers = emptyMap(),
            reverseTheLensConclusionOptionId = null,
            transferClaimInput = transferDraft.claimInput,
            transferSelectedKeyTerms = transferDraft.selectedKeyTerms,
            transferCustomTermInput = transferDraft.customTermInput,
            transferEvidenceInput = transferDraft.evidenceInput,
            transferContextInput = transferDraft.contextInput,
            transferAssumptionsInput = transferDraft.assumptionsInput,
            transferSteelmanInput = transferDraft.steelmanInput,
            transferCountercaseInput = transferDraft.countercaseInput,
            transferConclusionCategory = transferDraft.conclusionCategory,
            transferNextStepInput = transferDraft.nextStepInput
        )
    }

    fun startDailyBerean() {
        val daily = CampaignDataProvider.dailyBereanClaim
        _uiState.value = _uiState.value.copy(
            activeLevel = daily,
            currentScreen = Screen.LEVEL_INTRO,
            selectedOptionId = null,
            userClassifications = emptyMap(),
            selectedBridgeId = null,
            revealedLayers = emptySet(),
            unlockedHintTier = 0,
            showHintDialog = false,
            showConfidenceDialog = false,
            selectedConfidence = null,
            isDontKnowSelected = false,
            selectedDontKnowReason = null,
            attemptsCount = 1,
            currentFeedback = null,
            isDailyBerean = true,
            highlightedTermIds = emptySet(),
            termClarifications = emptyMap(),
            selectedCompetingMeanings = emptySet(),
            wordsMatterFollowUpOptionId = null,
            cardCategoryMap = emptyMap(),
            evidenceFollowUpAnswers = emptyMap(),
            currentContextLayer = ContextLayerType.VERSE,
            inspectedContextLayers = setOf(ContextLayerType.VERSE),
            selectedContextDetailIds = emptySet(),
            selectedComparisonOptionId = null,
            findAssumptionSelectedOptionId = null,
            findAssumptionSelectedAssumptionIds = emptySet(),
            findAssumptionSelectedBridgeOutcomeId = null,
            buildArgumentCardRoles = emptyMap(),
            buildArgumentStructureAnswer1 = null,
            buildArgumentStructureAnswer2 = null,
            buildArgumentSecondChallengeAnswer = null,
            buildArgumentSelectedEvidenceIds = emptySet(),
            steelmanSelectedRepresentationId = null,
            steelmanSelectedConsiderationIds = emptySet(),
            steelmanEvaluatedCriteriaMap = emptyMap(),
            steelmanInvestigateAnswerId = null,
            countercaseClassifications = emptyMap(),
            countercaseSelectedOptionId = null,
            reverseTheLensSelectedCategoryIds = emptySet(),
            reverseTheLensFindingAnswers = emptyMap(),
            reverseTheLensConclusionOptionId = null,
            transferClaimInput = "",
            transferSelectedKeyTerms = emptySet(),
            transferCustomTermInput = "",
            transferEvidenceInput = "",
            transferContextInput = "",
            transferAssumptionsInput = "",
            transferSteelmanInput = "",
            transferCountercaseInput = "",
            transferConclusionCategory = "",
            transferNextStepInput = ""
        )
    }

    fun beginActiveLevel() {
        _uiState.value = _uiState.value.copy(currentScreen = Screen.LEVEL_ACTIVE)
    }

    fun selectOption(optionId: String) {
        _uiState.value = _uiState.value.copy(selectedOptionId = optionId)
    }

    fun classifyStatement(statementId: String, classification: StatementClassification) {
        val updated = _uiState.value.userClassifications + (statementId to classification)
        _uiState.value = _uiState.value.copy(userClassifications = updated)
    }

    fun selectBridge(bridgeId: String) {
        _uiState.value = _uiState.value.copy(selectedBridgeId = bridgeId)
    }

    fun toggleRevealLayer(layerId: String) {
        val current = _uiState.value.revealedLayers
        val updated = if (current.contains(layerId)) current - layerId else current + layerId
        _uiState.value = _uiState.value.copy(revealedLayers = updated)
    }

    // --- Level 4 Methods ---
    fun toggleHighlightTerm(termId: String) {
        val current = _uiState.value.highlightedTermIds
        val updated = if (current.contains(termId)) current - termId else current + termId
        _uiState.value = _uiState.value.copy(highlightedTermIds = updated)
    }

    fun setTermClarification(termId: String, category: TermClarificationCategory) {
        val updated = _uiState.value.termClarifications + (termId to category)
        _uiState.value = _uiState.value.copy(termClarifications = updated)
    }

    fun toggleCompetingMeaning(meaningId: String) {
        val current = _uiState.value.selectedCompetingMeanings
        val updated = if (current.contains(meaningId)) current - meaningId else current + meaningId
        _uiState.value = _uiState.value.copy(selectedCompetingMeanings = updated)
    }

    fun selectWordsMatterFollowUp(optionId: String) {
        _uiState.value = _uiState.value.copy(wordsMatterFollowUpOptionId = optionId)
    }

    // --- Level 5 Methods ---
    fun categorizeEvidenceCard(cardId: String, category: EvidenceCardCategory) {
        val updated = _uiState.value.cardCategoryMap + (cardId to category)
        _uiState.value = _uiState.value.copy(cardCategoryMap = updated)
    }

    fun answerEvidenceFollowUp(questionId: String, optionId: String) {
        val updated = _uiState.value.evidenceFollowUpAnswers + (questionId to optionId)
        _uiState.value = _uiState.value.copy(evidenceFollowUpAnswers = updated)
    }

    // --- Level 6 Methods ---
    fun selectContextLayer(layer: ContextLayerType) {
        val inspected = _uiState.value.inspectedContextLayers + layer
        _uiState.value = _uiState.value.copy(
            currentContextLayer = layer,
            inspectedContextLayers = inspected
        )
    }

    fun toggleContextDetail(detailId: String) {
        val current = _uiState.value.selectedContextDetailIds
        val updated = if (current.contains(detailId)) current - detailId else current + detailId
        _uiState.value = _uiState.value.copy(selectedContextDetailIds = updated)
    }

    fun selectComparisonOption(optionId: String) {
        _uiState.value = _uiState.value.copy(selectedComparisonOptionId = optionId)
    }

    // --- Phase 3: Level 7 (Find the Assumption) Methods ---
    fun selectFindAssumptionOption(optionId: String) {
        _uiState.value = _uiState.value.copy(findAssumptionSelectedOptionId = optionId)
    }

    fun toggleFindAssumptionAssumption(assumptionId: String) {
        val current = _uiState.value.findAssumptionSelectedAssumptionIds
        val updated = if (current.contains(assumptionId)) current - assumptionId else current + assumptionId
        _uiState.value = _uiState.value.copy(findAssumptionSelectedAssumptionIds = updated)
    }

    fun selectBridgeOutcome(outcomeId: String) {
        _uiState.value = _uiState.value.copy(findAssumptionSelectedBridgeOutcomeId = outcomeId)
    }

    // --- Phase 3: Level 8 (Build the Argument) Methods ---
    fun assignCardRole(cardId: String, role: ArgumentRole) {
        val updated = _uiState.value.buildArgumentCardRoles + (cardId to role)
        _uiState.value = _uiState.value.copy(buildArgumentCardRoles = updated)
    }

    fun selectStructureAnswer1(optionId: String) {
        _uiState.value = _uiState.value.copy(buildArgumentStructureAnswer1 = optionId)
    }

    fun selectStructureAnswer2(optionId: String) {
        _uiState.value = _uiState.value.copy(buildArgumentStructureAnswer2 = optionId)
    }

    fun selectSecondChallengeAnswer(optionId: String) {
        _uiState.value = _uiState.value.copy(buildArgumentSecondChallengeAnswer = optionId)
    }

    fun toggleAdditionalEvidence(evidenceId: String) {
        val current = _uiState.value.buildArgumentSelectedEvidenceIds
        val updated = if (current.contains(evidenceId)) current - evidenceId else current + evidenceId
        _uiState.value = _uiState.value.copy(buildArgumentSelectedEvidenceIds = updated)
    }

    // --- Phase 3: Level 9 (Steelman) Methods ---
    fun selectSteelmanRepresentation(optionId: String) {
        _uiState.value = _uiState.value.copy(steelmanSelectedRepresentationId = optionId)
    }

    fun toggleSteelmanConsideration(considerationId: String) {
        val current = _uiState.value.steelmanSelectedConsiderationIds
        val updated = if (current.contains(considerationId)) current - considerationId else current + considerationId
        _uiState.value = _uiState.value.copy(steelmanSelectedConsiderationIds = updated)
    }

    fun toggleSteelmanCriterion(repId: String, criterionId: String) {
        val currentMap = _uiState.value.steelmanEvaluatedCriteriaMap
        val currentCriteria = currentMap[repId] ?: emptySet()
        val updatedCriteria = if (currentCriteria.contains(criterionId)) currentCriteria - criterionId else currentCriteria + criterionId
        _uiState.value = _uiState.value.copy(steelmanEvaluatedCriteriaMap = currentMap + (repId to updatedCriteria))
    }

    fun selectSteelmanInvestigate(optionId: String) {
        _uiState.value = _uiState.value.copy(steelmanInvestigateAnswerId = optionId)
    }

    // --- Phase 4: Level 10 (Countercase) Methods ---
    fun classifyCountercaseObjection(id: String, classification: ObjectionResponseClassification) {
        val updated = _uiState.value.countercaseClassifications + (id to classification)
        _uiState.value = _uiState.value.copy(countercaseClassifications = updated)
    }

    fun selectCountercaseOption(optionId: String) {
        _uiState.value = _uiState.value.copy(countercaseSelectedOptionId = optionId)
    }

    // --- Phase 4: Level 11 (Reverse the Lens) Methods ---
    fun toggleReverseTheLensCategory(categoryId: String) {
        val current = _uiState.value.reverseTheLensSelectedCategoryIds
        val updated = if (current.contains(categoryId)) current - categoryId else current + categoryId
        _uiState.value = _uiState.value.copy(reverseTheLensSelectedCategoryIds = updated)
    }

    fun answerReverseTheLensFinding(findingId: String, optionId: String) {
        val updated = _uiState.value.reverseTheLensFindingAnswers + (findingId to optionId)
        _uiState.value = _uiState.value.copy(reverseTheLensFindingAnswers = updated)
    }

    fun selectReverseTheLensConclusion(optionId: String) {
        _uiState.value = _uiState.value.copy(reverseTheLensConclusionOptionId = optionId)
    }

    // --- Phase 4: Level 12 (Transfer Test) Methods ---
    private fun persistCurrentTransferDraft() {
        val s = _uiState.value
        repository.saveTransferTestDraft(
            TransferTestDraft(
                claimInput = s.transferClaimInput,
                selectedKeyTerms = s.transferSelectedKeyTerms,
                customTermInput = s.transferCustomTermInput,
                evidenceInput = s.transferEvidenceInput,
                contextInput = s.transferContextInput,
                assumptionsInput = s.transferAssumptionsInput,
                steelmanInput = s.transferSteelmanInput,
                countercaseInput = s.transferCountercaseInput,
                conclusionCategory = s.transferConclusionCategory,
                nextStepInput = s.transferNextStepInput
            )
        )
    }

    fun updateTransferClaimInput(text: String) {
        _uiState.value = _uiState.value.copy(transferClaimInput = text)
        persistCurrentTransferDraft()
    }

    fun toggleTransferKeyTerm(term: String) {
        val current = _uiState.value.transferSelectedKeyTerms
        val updated = if (current.contains(term)) current - term else current + term
        _uiState.value = _uiState.value.copy(transferSelectedKeyTerms = updated)
        persistCurrentTransferDraft()
    }

    fun updateTransferCustomTerm(text: String) {
        _uiState.value = _uiState.value.copy(transferCustomTermInput = text)
        persistCurrentTransferDraft()
    }

    fun updateTransferEvidenceInput(text: String) {
        _uiState.value = _uiState.value.copy(transferEvidenceInput = text)
        persistCurrentTransferDraft()
    }

    fun updateTransferContextInput(text: String) {
        _uiState.value = _uiState.value.copy(transferContextInput = text)
        persistCurrentTransferDraft()
    }

    fun updateTransferAssumptionsInput(text: String) {
        _uiState.value = _uiState.value.copy(transferAssumptionsInput = text)
        persistCurrentTransferDraft()
    }

    fun updateTransferSteelmanInput(text: String) {
        _uiState.value = _uiState.value.copy(transferSteelmanInput = text)
        persistCurrentTransferDraft()
    }

    fun updateTransferCountercaseInput(text: String) {
        _uiState.value = _uiState.value.copy(transferCountercaseInput = text)
        persistCurrentTransferDraft()
    }

    fun selectTransferConclusionCategory(category: String) {
        _uiState.value = _uiState.value.copy(transferConclusionCategory = category)
        persistCurrentTransferDraft()
    }

    fun updateTransferNextStepInput(text: String) {
        _uiState.value = _uiState.value.copy(transferNextStepInput = text)
        persistCurrentTransferDraft()
    }

    // --- Hints & Dialogs ---
    fun openHintDialog() {
        _uiState.value = _uiState.value.copy(showHintDialog = true)
    }

    fun dismissHintDialog() {
        _uiState.value = _uiState.value.copy(showHintDialog = false)
    }

    fun unlockNextHint() {
        val current = _uiState.value.unlockedHintTier
        if (current < 3) {
            _uiState.value = _uiState.value.copy(unlockedHintTier = current + 1)
        }
    }

    fun openConfidenceDialog() {
        _uiState.value = _uiState.value.copy(showConfidenceDialog = true)
    }

    fun dismissConfidenceDialog() {
        _uiState.value = _uiState.value.copy(showConfidenceDialog = false)
    }

    fun selectConfidence(level: ConfidenceLevel) {
        _uiState.value = _uiState.value.copy(
            selectedConfidence = level,
            isDontKnowSelected = false,
            selectedDontKnowReason = null
        )
    }

    fun selectDontKnow(reason: IDontKnowReason) {
        _uiState.value = _uiState.value.copy(
            isDontKnowSelected = true,
            selectedDontKnowReason = reason,
            selectedConfidence = null
        )
    }

    fun submitAssessment() {
        val state = _uiState.value
        val level = state.activeLevel

        // Determine if answer is correct
        val isCorrect = when (level.challengeType) {
            ChallengeType.MULTIPLE_CHOICE -> {
                val correctOpt = level.multipleChoiceOptions.find { it.isCorrect }
                state.selectedOptionId == correctOpt?.id
            }

            ChallengeType.CLAIM_CLASSIFICATION -> {
                val items = level.statementItems
                val matches = items.count { state.userClassifications[it.id] == it.correctClassification }
                matches >= 4 // 4 out of 5 statements classified accurately
            }

            ChallengeType.CLAIM_PEEL -> {
                val correctBridge = level.peelItems.find { it.isBridgeAssumption }
                state.selectedBridgeId == correctBridge?.id
            }

            ChallengeType.WORDS_MATTER -> {
                // Evaluates recognition of ambiguity and correct follow-up deduction
                val hasFlaggedKeyTerms = state.highlightedTermIds.size >= 2
                val answeredFollowUpCorrectly = state.wordsMatterFollowUpOptionId == "A"
                hasFlaggedKeyTerms && answeredFollowUpCorrectly
            }

            ChallengeType.EVIDENCE_OR_ASSERTION -> {
                val cards = level.evidenceData?.cards ?: emptyList()
                val validSorts = cards.count { card ->
                    val userCat = state.cardCategoryMap[card.id]
                    userCat != null && card.acceptableCategories.contains(userCat)
                }
                val followUp1Correct = state.evidenceFollowUpAnswers["inspectable_cards"] == "q1_opt_a"
                val followUp2Correct = state.evidenceFollowUpAnswers["inspect_proves_interpretation"] == "q2_opt_a"
                validSorts >= 5 && (followUp1Correct || followUp2Correct)
            }

            ChallengeType.CONTEXT_MATTERS -> {
                // Must have inspected layers, selected valid observations without selecting the leap
                val details = level.contextData?.contextualDetails ?: emptyList()
                val selectedValid = state.selectedContextDetailIds.count { id ->
                    details.find { it.id == id }?.isRelevantToInterpretation == true
                }
                val selectedLeap = state.selectedContextDetailIds.contains("ctx_3")
                val selectedCorrectComparison = state.selectedComparisonOptionId == "interp_a"
                selectedValid >= 2 && !selectedLeap && selectedCorrectComparison
            }

            ChallengeType.FIND_THE_ASSUMPTION -> {
                val primaryCorrect = state.findAssumptionSelectedOptionId == "A"
                val assumptionsValid = state.findAssumptionSelectedAssumptionIds.size >= 2
                val bridgeSelected = state.findAssumptionSelectedBridgeOutcomeId != null
                primaryCorrect && (assumptionsValid || bridgeSelected)
            }

            ChallengeType.BUILD_ARGUMENT -> {
                val data = level.buildArgumentData
                val cardsCorrect = data?.cards?.all { card ->
                    state.buildArgumentCardRoles[card.id] == card.correctRole
                } ?: false
                val q1Correct = state.buildArgumentStructureAnswer1 == "q1_opt_b"
                val q2Correct = state.buildArgumentStructureAnswer2 == "q2_opt_d"
                val secondChallengeCorrect = state.buildArgumentSecondChallengeAnswer == "sc_opt_a"
                (cardsCorrect || q1Correct || q2Correct) && secondChallengeCorrect
            }

            ChallengeType.STEELMAN -> {
                val mainRepCorrect = state.steelmanSelectedRepresentationId == "opt_b"
                val considerationsValid = state.steelmanSelectedConsiderationIds.size >= 3
                val investigateCorrect = state.steelmanInvestigateAnswerId == "inv_1"
                mainRepCorrect && (considerationsValid || investigateCorrect)
            }

            ChallengeType.COUNTERCASE -> {
                val optCorrect = state.countercaseSelectedOptionId == "cc_opt_b"
                val classifiedAdHominem = state.countercaseClassifications["resp_1"] == ObjectionResponseClassification.AD_HOMINEM
                val classifiedCountercase = state.countercaseClassifications["resp_3"] == ObjectionResponseClassification.SUBSTANTIVE_COUNTERCASE
                optCorrect && (classifiedAdHominem || classifiedCountercase || state.countercaseClassifications.size >= 2)
            }

            ChallengeType.REVERSE_THE_LENS -> {
                val findingACorrect = state.reverseTheLensFindingAnswers["finding_a"] == "fa_opt_1"
                val findingBCorrect = state.reverseTheLensFindingAnswers["finding_b"] == "fb_opt_1"
                val conclusionCorrect = state.reverseTheLensConclusionOptionId == "conc_opt_a"
                (findingACorrect || findingBCorrect || state.reverseTheLensSelectedCategoryIds.isNotEmpty()) && conclusionCorrect
            }

            ChallengeType.TRANSFER_TEST -> {
                // Evaluates the full loop across the 8 sections
                val hasIsolatedClaim = state.transferClaimInput.isNotBlank() || state.transferClaimInput.length >= 5
                val hasAddressedTerms = state.transferSelectedKeyTerms.isNotEmpty() || state.transferCustomTermInput.isNotBlank()
                val hasAddressedEvidence = state.transferEvidenceInput.isNotBlank() || state.transferContextInput.isNotBlank()
                val hasAddressedCounter = state.transferCountercaseInput.isNotBlank() || state.transferAssumptionsInput.isNotBlank()
                val hasConclusion = state.transferConclusionCategory.isNotBlank()
                hasConclusion && (hasIsolatedClaim || hasAddressedTerms || hasAddressedEvidence || hasAddressedCounter)
            }

            else -> state.selectedOptionId != null
        }

        val selectedText = when (level.challengeType) {
            ChallengeType.MULTIPLE_CHOICE -> {
                level.multipleChoiceOptions.find { it.id == state.selectedOptionId }?.text ?: ""
            }
            ChallengeType.CLAIM_CLASSIFICATION -> "Classification set"
            ChallengeType.CLAIM_PEEL -> {
                level.peelItems.find { it.id == state.selectedBridgeId }?.text ?: ""
            }
            ChallengeType.WORDS_MATTER -> {
                state.highlightedTermIds.joinToString(", ")
            }
            ChallengeType.EVIDENCE_OR_ASSERTION -> "Card Sort Classification"
            ChallengeType.CONTEXT_MATTERS -> "Matthew 5:43-48 Context Layers"
            ChallengeType.FIND_THE_ASSUMPTION -> "Hidden Bridge: Love & Judgment Incompatibility"
            ChallengeType.BUILD_ARGUMENT -> "Argument Structure: Premises, Assumption, Conclusion"
            ChallengeType.STEELMAN -> "Steelman Representation: Contextual Theological Examination"
            ChallengeType.COUNTERCASE -> "Substantive Countercase: Historical Attribution & Style"
            ChallengeType.REVERSE_THE_LENS -> "Reversed Lens: Expected Evidence vs Late Anachronisms"
            ChallengeType.TRANSFER_TEST -> "Independent Transfer Discernment: Testing Impressions"
            else -> ""
        }

        val transferDraft = if (level.challengeType == ChallengeType.TRANSFER_TEST) {
            TransferTestDraft(
                claimInput = state.transferClaimInput,
                selectedKeyTerms = state.transferSelectedKeyTerms,
                customTermInput = state.transferCustomTermInput,
                evidenceInput = state.transferEvidenceInput,
                contextInput = state.transferContextInput,
                assumptionsInput = state.transferAssumptionsInput,
                steelmanInput = state.transferSteelmanInput,
                countercaseInput = state.transferCountercaseInput,
                conclusionCategory = state.transferConclusionCategory,
                nextStepInput = state.transferNextStepInput
            )
        } else null

        val feedback = ScoringEngine.buildFeedback(
            level = level,
            isCorrect = isCorrect,
            selectedOptionText = selectedText,
            hintsUsedCount = state.unlockedHintTier,
            attemptsCount = state.attemptsCount,
            confidence = state.selectedConfidence,
            isDontKnowSelected = state.isDontKnowSelected,
            dontKnowReason = state.selectedDontKnowReason,
            transferDraft = transferDraft
        )

        // Clear draft when Level 12 is completed successfully
        if (level.levelNumber == 12 && isCorrect) {
            repository.clearTransferTestDraft()
        }

        // Record in repository
        if (state.isDailyBerean) {
            val dateKey = java.time.LocalDate.now().toString()
            repository.recordDailyBereanCompleted(dateKey, feedback.scoreEarned)
        } else {
            repository.recordLevelCompletion(
                levelNumber = level.levelNumber,
                scoreEarned = feedback.scoreEarned,
                skillDeveloped = level.skill,
                hintsUsedCount = state.unlockedHintTier
            )
        }

        _uiState.value = state.copy(
            currentFeedback = feedback,
            showConfidenceDialog = false,
            currentScreen = Screen.LEVEL_FEEDBACK
        )
    }

    fun retryLevel() {
        _uiState.value = _uiState.value.copy(
            currentScreen = Screen.LEVEL_ACTIVE,
            attemptsCount = _uiState.value.attemptsCount + 1,
            selectedConfidence = null,
            isDontKnowSelected = false,
            selectedDontKnowReason = null
        )
    }

    fun proceedToNextLevel() {
        val currentNumber = _uiState.value.activeLevel.levelNumber
        val nextLevel = CampaignDataProvider.campaignLevels.find { it.levelNumber == currentNumber + 1 }

        if (nextLevel != null) {
            startLevel(nextLevel.levelNumber)
        } else {
            // Campaign completed upon finishing all 12 levels!
            navigateTo(Screen.CAMPAIGN_COMPLETED)
        }
    }

    fun saveFeedbackFeeling(feeling: String) {
        repository.saveUserFeedback(_uiState.value.activeLevel.levelNumber, feeling)
    }

    fun flagConcern(type: String, note: String) {
        repository.saveFlagConcern(_uiState.value.activeLevel.levelNumber, type, note)
    }

    // --- Phase 6: Deep Lens Claim Handoff Methods ---
    fun openDeepLensDossier(fromScreen: Screen = _uiState.value.currentScreen) {
        val savedJson = repository.loadLatestDossierJson()
        val existingDossier = if (savedJson != null) {
            handoffService.importFromJson(savedJson)
        } else null

        val finalDossier = existingDossier ?: run {
            val draft = repository.loadTransferTestDraft()
            val prepared = handoffService.prepareDossierFromTransferDraft(
                draft = draft,
                levelNumber = 12,
                feedback = _uiState.value.currentFeedback,
                confidence = _uiState.value.selectedConfidence,
                dontKnowReason = _uiState.value.selectedDontKnowReason
            )
            val saved = notebookRepository.saveDossier(
                prepared,
                changeSummary = "Generated from Transfer Test",
                origin = "TRANSFER_TEST"
            )
            saved
        }

        _uiState.value = _uiState.value.copy(
            currentDossier = finalDossier,
            previousScreenBeforeDossier = fromScreen,
            currentScreen = Screen.DEEP_LENS_DOSSIER
        )
    }

    // --- Phase 7: Berean Notebook Actions ---

    fun openBereanNotebook() {
        _uiState.value = _uiState.value.copy(
            currentScreen = Screen.BEREAN_NOTEBOOK,
            hasDeletedDossierToRestore = notebookRepository.hasDeletedDossierToRestore(),
            startupRecoveryWarnings = notebookRepository.getStartupRecoveryWarnings()
        )
    }

    fun setNotebookSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(notebookSearchQuery = query)
    }

    fun setNotebookFilter(filter: NotebookFilter) {
        _uiState.value = _uiState.value.copy(notebookActiveFilter = filter)
    }

    fun setNotebookSort(sort: NotebookSort) {
        _uiState.value = _uiState.value.copy(notebookActiveSort = sort)
    }

    fun setNotebookSelectedTag(tag: String?) {
        _uiState.value = _uiState.value.copy(notebookSelectedTag = tag)
    }

    fun getFilteredNotebookSummaries(): List<DossierArchiveSummary> {
        val state = _uiState.value
        return notebookRepository.searchAndFilter(
            query = state.notebookSearchQuery,
            filter = state.notebookActiveFilter,
            sort = state.notebookActiveSort,
            selectedTag = state.notebookSelectedTag
        )
    }

    fun getDossierById(id: String): InvestigationDossier? {
        return notebookRepository.getDossier(id)
    }

    fun getAllDossierSummaries(): List<DossierArchiveSummary> {
        return notebookRepository.getAllSummaries()
    }

    fun openNotebookDossier(id: String) {
        val dossier = notebookRepository.getDossier(id) ?: return
        _uiState.value = _uiState.value.copy(
            currentDossier = dossier,
            previousScreenBeforeDossier = Screen.BEREAN_NOTEBOOK,
            currentScreen = Screen.DEEP_LENS_DOSSIER
        )
    }

    fun createNewInvestigation(
        title: String,
        claim: String,
        status: InvestigationStatus = InvestigationStatus.QUESTION_CAPTURED,
        tags: List<String> = emptyList()
    ) {
        val dossier = notebookRepository.createNewInvestigation(title, claim, status, tags)
        _uiState.value = _uiState.value.copy(
            currentDossier = dossier,
            previousScreenBeforeDossier = Screen.BEREAN_NOTEBOOK,
            currentScreen = Screen.DEEP_LENS_DOSSIER
        )
    }

    fun saveTransferDraftToNotebook() {
        val draft = repository.loadTransferTestDraft()
        val prepared = handoffService.prepareDossierFromTransferDraft(
            draft = draft,
            levelNumber = 12,
            feedback = _uiState.value.currentFeedback,
            confidence = _uiState.value.selectedConfidence,
            dontKnowReason = _uiState.value.selectedDontKnowReason
        )
        val saved = notebookRepository.saveDossier(
            prepared,
            changeSummary = "Saved from Campaign One Level 12 Transfer Test",
            origin = "TRANSFER_TEST"
        )
        _uiState.value = _uiState.value.copy(
            currentDossier = saved,
            previousScreenBeforeDossier = Screen.BEREAN_NOTEBOOK,
            currentScreen = Screen.DEEP_LENS_DOSSIER
        )
    }

    fun renameInvestigation(id: String, newTitle: String) {
        val updated = notebookRepository.renameDossier(id, newTitle)
        if (_uiState.value.currentDossier?.id == id && updated != null) {
            _uiState.value = _uiState.value.copy(currentDossier = updated)
        }
    }

    fun duplicateInvestigation(id: String) {
        val copy = notebookRepository.duplicateDossier(id)
        if (copy != null && _uiState.value.currentScreen == Screen.DEEP_LENS_DOSSIER) {
            _uiState.value = _uiState.value.copy(currentDossier = copy)
        }
    }

    fun deleteInvestigation(id: String) {
        notebookRepository.deleteDossier(id)
        _uiState.value = _uiState.value.copy(
            hasDeletedDossierToRestore = notebookRepository.hasDeletedDossierToRestore()
        )
        if (_uiState.value.currentDossier?.id == id) {
            _uiState.value = _uiState.value.copy(currentDossier = null, currentScreen = Screen.BEREAN_NOTEBOOK)
        }
    }

    fun undoDeleteInvestigation() {
        val restored = notebookRepository.undoLastDelete()
        _uiState.value = _uiState.value.copy(
            hasDeletedDossierToRestore = notebookRepository.hasDeletedDossierToRestore()
        )
        if (restored != null && _uiState.value.currentScreen == Screen.BEREAN_NOTEBOOK) {
            // Updated summaries will flow automatically
        }
    }

    fun importInvestigationJson(json: String, mode: DuplicateResolutionMode): DossierImportResult {
        val result = notebookRepository.importDossierFromJson(json, mode)
        if (result is DossierImportResult.Success) {
            _uiState.value = _uiState.value.copy(
                currentDossier = result.dossier,
                previousScreenBeforeDossier = Screen.BEREAN_NOTEBOOK,
                currentScreen = Screen.DEEP_LENS_DOSSIER
            )
        }
        return result
    }

    fun updateDossierTitle(newTitle: String) {
        val current = _uiState.value.currentDossier ?: return
        val updated = current.copy(title = newTitle.trim().ifEmpty { null })
        val saved = notebookRepository.saveDossier(updated, origin = "PLAYER_EDIT")
        _uiState.value = _uiState.value.copy(currentDossier = saved)
    }

    fun updateDossierStatus(newStatus: InvestigationStatus) {
        val current = _uiState.value.currentDossier ?: return
        val updated = current.copy(status = newStatus)
        val saved = notebookRepository.saveDossier(updated, origin = "STATUS_CHANGE")
        _uiState.value = _uiState.value.copy(currentDossier = saved)
    }

    fun updateDossierTags(newTags: List<String>) {
        val current = _uiState.value.currentDossier ?: return
        val updated = current.copy(tags = newTags)
        val saved = notebookRepository.saveDossier(updated, origin = "PLAYER_EDIT")
        _uiState.value = _uiState.value.copy(currentDossier = saved)
    }

    fun updateDossierUserNotes(newNotes: String) {
        val current = _uiState.value.currentDossier ?: return
        val updated = current.copy(userNotes = newNotes.trim().ifEmpty { null })
        val saved = notebookRepository.saveDossier(updated, origin = "PLAYER_EDIT")
        _uiState.value = _uiState.value.copy(currentDossier = saved)
    }

    fun updateDossierClaimText(newText: String) {
        val current = _uiState.value.currentDossier ?: return
        val updated = current.copy(
            originalClaimText = newText,
            lastModifiedEpochMs = System.currentTimeMillis()
        )
        val saved = notebookRepository.saveDossier(updated, origin = "CLAIM_EDIT")
        _uiState.value = _uiState.value.copy(currentDossier = saved)
    }

    fun updateDossierProvisionalConclusion(newVerdict: String) {
        val current = _uiState.value.currentDossier ?: return
        val updatedConclusion = (current.provisionalConclusion ?: DossierProvisionalConclusion(verdictText = newVerdict)).copy(
            verdictText = newVerdict,
            isProvisional = true
        )
        val updated = current.copy(
            provisionalConclusion = updatedConclusion,
            lastModifiedEpochMs = System.currentTimeMillis()
        )
        val saved = notebookRepository.saveDossier(updated, origin = "CONCLUSION_EDIT")
        _uiState.value = _uiState.value.copy(currentDossier = saved)
    }

    fun updateDossierUnresolvedQuestions(newQuestionText: String) {
        val current = _uiState.value.currentDossier ?: return
        val list = current.unresolvedQuestions.toMutableList()
        if (list.isEmpty()) {
            list.add(DossierEntryItem(content = newQuestionText, provenance = DossierProvenanceType.OPEN_QUESTION))
        } else {
            list[0] = list[0].copy(content = newQuestionText)
        }
        val updated = current.copy(
            unresolvedQuestions = list,
            lastModifiedEpochMs = System.currentTimeMillis()
        )
        val saved = notebookRepository.saveDossier(updated, origin = "QUESTION_EDIT")
        _uiState.value = _uiState.value.copy(currentDossier = saved)
    }

    fun getHumanReadableDossierExport(): String {
        val dossier = _uiState.value.currentDossier ?: run {
            val draft = repository.loadTransferTestDraft()
            handoffService.prepareDossierFromTransferDraft(draft)
        }
        return handoffService.formatHumanReadableExport(dossier)
    }

    fun getDossierJsonExport(): String {
        val dossier = _uiState.value.currentDossier ?: run {
            val draft = repository.loadTransferTestDraft()
            handoffService.prepareDossierFromTransferDraft(draft)
        }
        return handoffService.exportToJson(dossier)
    }

    fun getDossierTextForExport(id: String): String {
        val dossier = notebookRepository.getDossier(id) ?: return ""
        return handoffService.formatHumanReadableExport(dossier)
    }

    fun getDossierJsonForExport(id: String): String {
        val dossier = notebookRepository.getDossier(id) ?: return ""
        return handoffService.exportToJson(dossier)
    }

    fun closeDeepLensDossier() {
        val returnTo = _uiState.value.previousScreenBeforeDossier
        _uiState.value = _uiState.value.copy(
            currentScreen = if (returnTo == Screen.DEEP_LENS_DOSSIER) Screen.BEREAN_NOTEBOOK else returnTo
        )
    }

    // --- Phase 8: Deep Lens Investigation Engine Methods ---

    fun openDeepLensInvestigation(id: String) {
        val dossier = notebookRepository.getDossier(id) ?: return
        _uiState.value = _uiState.value.copy(
            currentDossier = dossier,
            previousScreenBeforeDossier = _uiState.value.currentScreen,
            currentScreen = Screen.DEEP_LENS_INVESTIGATION
        )
    }

    fun closeDeepLensInvestigation() {
        val returnTo = _uiState.value.previousScreenBeforeDossier
        _uiState.value = _uiState.value.copy(
            currentScreen = if (returnTo == Screen.DEEP_LENS_INVESTIGATION) Screen.BEREAN_NOTEBOOK else returnTo
        )
    }

    fun updateWorkingClaim(newWorkingClaim: String) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateWorkingClaim(current.id, newWorkingClaim)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateSubclaims(subclaims: List<DecomposedSubclaimItem>) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateSubclaims(current.id, subclaims)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateDefinedTerms(terms: List<DefinedTermItem>) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateDefinedTerms(current.id, terms)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateEvidenceLedger(ledger: List<EvidenceLedgerItem>) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateEvidenceLedger(current.id, ledger)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateScriptureContexts(contexts: List<ScriptureContextItem>) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateScriptureContexts(current.id, contexts)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateArgumentMap(map: ArgumentStructureMap) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateArgumentMap(current.id, map)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateSteelmanDetails(details: SteelmanCaseDetails) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateSteelmanDetails(current.id, details)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateCountercaseDetails(details: CountercaseDetails) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateCountercaseDetails(current.id, details)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateCompetingInterpretations(list: List<CompetingInterpretationEntry>) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateCompetingInterpretations(current.id, list)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateEvidentialAssessment(assessment: EvidentialAssessmentDetails) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateEvidentialAssessment(current.id, assessment)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateFollowUpSteps(steps: List<InvestigativeFollowUpStep>) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateFollowUpSteps(current.id, steps)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateTeachItBack(teachItBack: TeachItBackSynthesis) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateTeachItBack(current.id, teachItBack)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    // --- Phase 9: Source Verification & Citation Integrity Methods ---

    fun updateSourceDiscrepancies(discrepancies: List<SourceDiscrepancyItem>) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateSourceDiscrepancies(current.id, discrepancies)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun addSourceDiscrepancy(item: SourceDiscrepancyItem) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.addSourceDiscrepancy(current.id, item)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun resolveSourceDiscrepancy(discrepancyId: String, isResolved: Boolean) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.resolveSourceDiscrepancy(current.id, discrepancyId, isResolved)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateEvidenceItem(item: EvidenceLedgerItem) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateEvidenceItem(current.id, item)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    // --- Phase 11: Hermeneutical Frameworks & Multi-Tradition Comparison ---

    fun updateHermeneuticalFrameworks(frameworks: List<HermeneuticalFrameworkItem>) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateHermeneuticalFrameworks(current.id, frameworks)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateInterpretiveOperations(operations: List<InterpretiveOperationRecord>) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateInterpretiveOperations(current.id, operations)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateInterpretationComparisons(comparisons: List<InterpretationComparisonRecord>) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateInterpretationComparisons(current.id, comparisons)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateCanonicalSynthesis(synthesis: CanonicalSynthesisWorkspace) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateCanonicalSynthesis(current.id, synthesis)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateVisualArgumentTree(tree: VisualArgumentTree) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateVisualArgumentTree(current.id, tree)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateCrossInvestigationLinks(links: List<InvestigationKnowledgeLink>) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateCrossInvestigationLinks(current.id, links)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun addCrossInvestigationLink(link: InvestigationKnowledgeLink) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.addCrossInvestigationLink(current.id, link)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun removeCrossInvestigationLink(linkId: String) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.removeCrossInvestigationLink(current.id, linkId)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    fun updateComparativeAssessment(assessment: ComparativeAssessmentDetails) {
        val current = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.updateComparativeAssessment(current.id, assessment)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(currentDossier = saved)
        }
    }

    // ========================================================================
    // PHASE 12: RESEARCH PORTABILITY, KNOWLEDGE NAVIGATION & DOCUMENT GENERATION
    // ========================================================================

    fun buildKnowledgeGraph(
        filterType: InvestigationLinkType? = _uiState.value.knowledgeGraphFilterType,
        connectedOnly: Boolean = _uiState.value.knowledgeGraphConnectedOnly
    ): InvestigationKnowledgeGraph {
        return notebookRepository.buildKnowledgeGraph(filterType, connectedOnly)
    }

    fun setKnowledgeGraphFilter(filterType: InvestigationLinkType?) {
        _uiState.value = _uiState.value.copy(knowledgeGraphFilterType = filterType)
    }

    fun setKnowledgeGraphConnectedOnly(connectedOnly: Boolean) {
        _uiState.value = _uiState.value.copy(knowledgeGraphConnectedOnly = connectedOnly)
    }

    fun openKnowledgeGraph() {
        _uiState.value = _uiState.value.copy(currentScreen = Screen.KNOWLEDGE_GRAPH)
    }

    fun getAllTags(): List<String> {
        return notebookRepository.getAllTags()
    }

    fun addTagToCurrentDossier(tag: String) {
        val current = _uiState.value.currentDossier ?: return
        val updated = notebookRepository.addTagToDossier(current.id, tag)
        if (updated != null) {
            _uiState.value = _uiState.value.copy(currentDossier = updated)
        }
    }

    fun removeTagFromCurrentDossier(tag: String) {
        val current = _uiState.value.currentDossier ?: return
        val updated = notebookRepository.removeTagFromDossier(current.id, tag)
        if (updated != null) {
            _uiState.value = _uiState.value.copy(currentDossier = updated)
        }
    }

    fun renameTagAcrossArchive(oldTag: String, newTag: String): Int {
        val count = notebookRepository.renameTagAcrossArchive(oldTag, newTag)
        // Refresh current dossier if impacted
        val currentId = _uiState.value.currentDossier?.id
        if (currentId != null) {
            val refreshed = notebookRepository.getDossier(currentId)
            _uiState.value = _uiState.value.copy(currentDossier = refreshed)
        }
        return count
    }

    fun deleteTagAcrossArchive(tag: String): Int {
        val count = notebookRepository.deleteTagAcrossArchive(tag)
        val currentId = _uiState.value.currentDossier?.id
        if (currentId != null) {
            val refreshed = notebookRepository.getDossier(currentId)
            _uiState.value = _uiState.value.copy(currentDossier = refreshed)
        }
        return count
    }

    fun setShowTagManagerDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showTagManagerDialog = show)
    }

    fun generateInvestigationMarkdown(id: String): String? {
        val dossier = notebookRepository.getDossier(id) ?: return null
        return exportService.generateInvestigationMarkdown(dossier)
    }

    fun generateComparisonMarkdown(id: String): String? {
        val dossier = notebookRepository.getDossier(id) ?: return null
        return exportService.generateComparisonMarkdown(dossier)
    }

    fun generateInvestigationPdf(context: android.content.Context, id: String, outputFile: java.io.File): java.io.File? {
        val dossier = notebookRepository.getDossier(id) ?: return null
        return exportService.generateInvestigationPdf(context, dossier, outputFile)
    }

    fun generateComparisonPdf(context: android.content.Context, id: String, outputFile: java.io.File): java.io.File? {
        val dossier = notebookRepository.getDossier(id) ?: return null
        return exportService.generateComparisonPdf(context, dossier, outputFile)
    }

    fun openDocumentPreview(title: String, markdown: String) {
        val current = _uiState.value.currentScreen
        _uiState.value = _uiState.value.copy(
            exportDocumentTitle = title,
            exportDocumentMarkdown = markdown,
            previousScreenBeforeExport = if (current == Screen.DOCUMENT_EXPORT_PREVIEW) {
                _uiState.value.previousScreenBeforeExport
            } else {
                current
            },
            currentScreen = Screen.DOCUMENT_EXPORT_PREVIEW
        )
    }

    fun closeDocumentPreview() {
        val returnTo = _uiState.value.previousScreenBeforeExport
        _uiState.value = _uiState.value.copy(
            currentScreen = if (returnTo == Screen.DOCUMENT_EXPORT_PREVIEW) Screen.BEREAN_NOTEBOOK else returnTo
        )
    }

    // ========================================================================
    // PHASE 13: COMPLETE NOTEBOOK BACKUP, INTEGRITY & TRANSACTIONAL RESTORE
    // ========================================================================

    fun dismissStartupRecoveryWarnings() {
        _uiState.value = _uiState.value.copy(startupRecoveryWarnings = emptyList())
    }

    fun openBackupRestoreDialog() {
        _uiState.value = _uiState.value.copy(
            showBackupRestoreDialog = true,
            backupStatusMessage = null,
            backupErrorMessage = null
        )
    }

    fun closeBackupRestoreDialog() {
        _uiState.value = _uiState.value.copy(
            showBackupRestoreDialog = false,
            backupInspectionResult = null,
            backupErrorMessage = null,
            pendingRestoreUriString = null
        )
    }

    fun clearBackupMessages() {
        _uiState.value = _uiState.value.copy(
            backupStatusMessage = null,
            backupErrorMessage = null
        )
    }

    private fun resolveAppVersionMeta(): Pair<String, Int> {
        return try {
            val app = getApplication<Application>()
            val info = app.packageManager.getPackageInfo(app.packageName, 0)
            val versionName = info.versionName ?: "1.0"
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                info.versionCode
            }
            versionName to versionCode
        } catch (_: Exception) {
            "1.0" to 1
        }
    }

    fun createBackupToUri(uri: Uri, password: String? = null) {
        val cleanPassword = password?.takeIf { it.isNotEmpty() }
        val (versionName, versionCode) = resolveAppVersionMeta()
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isBackupOperationInProgress = true,
                backupStatusMessage = null,
                backupErrorMessage = null
            )
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { out ->
                        notebookRepository.createBackupToStream(
                            outputStream = out,
                            appVersionName = versionName,
                            appVersionCode = versionCode,
                            password = cleanPassword
                        )
                    } ?: error("Unable to open destination file for writing.")
                }
            }
            result.fold(
                onSuccess = { manifest ->
                    val encLabel = if (manifest.isEncrypted) ", password-encrypted (AES-256-GCM)" else ""
                    _uiState.value = _uiState.value.copy(
                        isBackupOperationInProgress = false,
                        backupStatusMessage = "Backup saved: ${manifest.dossierCount} investigation(s)$encLabel. Archive SHA-256: ${manifest.archiveSha256.take(12)}…"
                    )
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isBackupOperationInProgress = false,
                        backupErrorMessage = "Backup failed: ${err.message ?: "Unable to write archive."}"
                    )
                }
            )
        }
    }

    fun createBackupShareFile(password: String? = null, onReady: (File) -> Unit) {
        val cleanPassword = password?.takeIf { it.isNotEmpty() }
        val (versionName, versionCode) = resolveAppVersionMeta()
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isBackupOperationInProgress = true,
                backupStatusMessage = null,
                backupErrorMessage = null
            )
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val shareDir = File(getApplication<Application>().cacheDir, "backup_shares").apply { mkdirs() }
                    shareDir.listFiles()?.forEach { oldFile ->
                        if (oldFile.isFile) oldFile.delete()
                    }
                    val legacyBackupDir = File(getApplication<Application>().filesDir, "backups")
                    if (legacyBackupDir.exists()) {
                        legacyBackupDir.listFiles()?.forEach { oldFile ->
                            if (oldFile.isFile) oldFile.delete()
                        }
                    }
                    val outFile = File(shareDir, "truth_lens_notebook_${System.currentTimeMillis()}$TRUTH_LENS_BACKUP_EXTENSION")
                    val manifest = notebookRepository.createBackup(
                        outputFile = outFile,
                        appVersionName = versionName,
                        appVersionCode = versionCode,
                        password = cleanPassword
                    )
                    outFile to manifest
                }
            }
            result.fold(
                onSuccess = { (file, manifest) ->
                    _uiState.value = _uiState.value.copy(
                        isBackupOperationInProgress = false,
                        backupStatusMessage = "Prepared ${file.name} (${manifest.dossierCount} investigation(s))."
                    )
                    onReady(file)
                },
                onFailure = { err ->
                    _uiState.value = _uiState.value.copy(
                        isBackupOperationInProgress = false,
                        backupErrorMessage = "Failed to prepare backup archive: ${err.message ?: "I/O error."}"
                    )
                }
            )
        }
    }

    fun inspectBackupFromUri(uri: Uri, password: String? = null) {
        val cleanPassword = password?.takeIf { it.isNotEmpty() }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isBackupOperationInProgress = true,
                backupStatusMessage = null,
                backupErrorMessage = null,
                pendingRestoreUriString = uri.toString()
            )
            val inspection = withContext(Dispatchers.IO) {
                try {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openInputStream(uri)?.use { stream ->
                        notebookRepository.inspectBackupStream(stream, cleanPassword)
                    } ?: BackupInspectionResult.Invalid(
                        userMessage = "Unable to open the selected backup file.",
                        errorCode = BackupErrorCode.IO_FAILURE
                    )
                } catch (e: Exception) {
                    BackupInspectionResult.Invalid(
                        userMessage = "Failed to read backup file: ${e.message ?: "Unreadable source."}",
                        errorCode = BackupErrorCode.IO_FAILURE
                    )
                }
            }
            _uiState.value = _uiState.value.copy(
                isBackupOperationInProgress = false,
                backupInspectionResult = inspection,
                backupErrorMessage = (inspection as? BackupInspectionResult.Invalid)?.userMessage
            )
        }
    }

    fun retryPendingBackupPassword(password: String) {
        val uriStr = _uiState.value.pendingRestoreUriString ?: return
        inspectBackupFromUri(Uri.parse(uriStr), password)
    }

    fun cancelBackupRestorePreview() {
        _uiState.value = _uiState.value.copy(
            backupInspectionResult = null,
            backupErrorMessage = null,
            pendingRestoreUriString = null
        )
    }

    fun executeRestoreFromValidatedBackup(
        mode: RestoreMode,
        duplicateStrategy: MergeDuplicateStrategy = MergeDuplicateStrategy.SKIP_EXISTING
    ) {
        val valid = _uiState.value.backupInspectionResult as? BackupInspectionResult.Valid ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isBackupOperationInProgress = true,
                backupStatusMessage = null,
                backupErrorMessage = null
            )
            val restoreResult = withContext(Dispatchers.IO) {
                notebookRepository.restoreFromBackup(
                    validated = valid,
                    mode = mode,
                    duplicateStrategy = duplicateStrategy
                )
            }
            when (restoreResult) {
                is BackupRestoreResult.Success -> {
                    val currentId = _uiState.value.currentDossier?.id
                    val refreshedCurrent = if (currentId != null) notebookRepository.getDossier(currentId) else null
                    val detailParts = buildList {
                        add("Restored ${restoreResult.restoredCount} investigation(s)")
                        if (restoreResult.skippedDuplicatesCount > 0) {
                            add("kept ${restoreResult.skippedDuplicatesCount} existing duplicate(s)")
                        }
                        if (restoreResult.mergedNewCopiesCount > 0) {
                            add("created ${restoreResult.mergedNewCopiesCount} new copy/copies")
                        }
                    }
                    _uiState.value = _uiState.value.copy(
                        isBackupOperationInProgress = false,
                        backupInspectionResult = null,
                        pendingRestoreUriString = null,
                        currentDossier = refreshedCurrent,
                        backupStatusMessage = "${detailParts.joinToString(", ")}. Campaign & XP progression remained untouched."
                    )
                }
                is BackupRestoreResult.Failure -> {
                    _uiState.value = _uiState.value.copy(
                        isBackupOperationInProgress = false,
                        backupErrorMessage = restoreResult.userMessage
                    )
                }
            }
        }
    }

    fun generatePdfAsync(
        context: Context,
        id: String,
        isComparison: Boolean,
        outputFile: File,
        onComplete: (File?) -> Unit
    ) {
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                val dossier = notebookRepository.getDossier(id) ?: return@withContext null
                if (isComparison) {
                    exportService.generateComparisonPdf(context, dossier, outputFile)
                } else {
                    exportService.generateInvestigationPdf(context, dossier, outputFile)
                }
            }
            onComplete(file)
        }
    }

    // ========================================================================
    // PHASE 14: AI-ASSISTED DEEP LENS CLAIM DECOMPOSITION WORKFLOW
    // ========================================================================

    internal fun setAiInvestigationServiceForTesting(service: AiInvestigationService) {
        aiInvestigationService = service
        _uiState.value = _uiState.value.copy(
            isAiBackendConfigured = service.isBackendConfigured()
        )
    }

    fun clearAiMessages() {
        _uiState.value = _uiState.value.copy(
            aiStatusMessage = null,
            aiErrorMessage = null,
            aiErrorIssues = emptyList()
        )
    }

    fun dismissAiDisclosure() {
        _uiState.value = _uiState.value.copy(pendingAiDisclosure = null)
    }

    fun prepareAiClaimDecomposition(
        statementInput: String? = null,
        includeWorkingClaim: Boolean = true,
        focusQuestion: String? = null
    ) {
        val dossier = _uiState.value.currentDossier ?: return
        val statement = statementInput?.trim()?.takeIf { it.isNotEmpty() } ?: dossier.effectiveWorkingClaim
        val working = if (includeWorkingClaim) dossier.workingClaimText else null

        when (
            val result = aiInvestigationService.prepareClaimDecompositionDisclosure(
                dossierId = dossier.id,
                submittedStatement = statement,
                optionalWorkingClaim = working,
                optionalUserFocusQuestion = focusQuestion
            )
        ) {
            is AiValidationResult.Valid -> {
                _uiState.value = _uiState.value.copy(
                    pendingAiDisclosure = result.value,
                    aiStatusMessage = null,
                    aiErrorMessage = null,
                    aiErrorIssues = emptyList()
                )
            }
            is AiValidationResult.Invalid -> {
                _uiState.value = _uiState.value.copy(
                    pendingAiDisclosure = null,
                    aiErrorMessage = result.issues.firstOrNull() ?: "Invalid AI request.",
                    aiErrorIssues = result.issues
                )
            }
        }
    }

    fun cancelAiClaimDecomposition() {
        activeAiRequestJob?.cancel()
        activeAiRequestJob = null
        _uiState.value = _uiState.value.copy(
            isAiRequestInProgress = false,
            aiStatusMessage = "AI request cancelled by user. Original dossier remained untouched.",
            aiErrorMessage = null
        )
    }

    fun confirmAndSubmitAiClaimDecomposition() {
        if (_uiState.value.isAiRequestInProgress) {
            return
        }
        val disclosure = _uiState.value.pendingAiDisclosure ?: return
        val dossier = _uiState.value.currentDossier ?: return

        activeAiRequestJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                pendingAiDisclosure = null,
                isAiRequestInProgress = true,
                aiStatusMessage = null,
                aiErrorMessage = null,
                aiErrorIssues = emptyList()
            )

            try {
                val serviceResult = withContext(Dispatchers.IO) {
                    aiInvestigationService.requestClaimDecomposition(disclosure.request)
                }

                when (serviceResult) {
                    is AiServiceResult.Success -> {
                        val proposal = serviceResult.data
                        val envelope = AiAssistedProposalEnvelope(
                            dossierId = dossier.id,
                            capability = proposal.capability,
                            schemaVersion = proposal.schemaVersion,
                            requestSchemaVersion = proposal.requestSchemaVersion,
                            responseSchemaVersion = proposal.responseSchemaVersion,
                            timestampEpochMs = proposal.generatedAtEpochMs,
                            modelProvider = proposal.modelProvider,
                            providerModelIdentifier = proposal.providerModelIdentifier,
                            modelVersion = proposal.modelVersion,
                            backendVersion = proposal.backendVersion,
                            promptVersion = proposal.promptVersion,
                            submittedInput = disclosure.request.submittedStatement,
                            proposal = proposal,
                            reviewState = AiProposalReviewState.PENDING_REVIEW
                        )
                        val savedDossier = withContext(Dispatchers.IO) {
                            notebookRepository.recordAiProposal(dossier.id, envelope)
                        }
                        _uiState.value = _uiState.value.copy(
                            isAiRequestInProgress = false,
                            currentDossier = savedDossier ?: _uiState.value.currentDossier,
                            pendingClarificationFocusPrompt = null,
                            aiStatusMessage = "AI Claim Decomposition proposal received (${proposal.providerModelIdentifier}). " +
                                "All items remain UNVERIFIED proposals until you review, edit, accept, or reject them."
                        )
                    }
                    is AiServiceResult.Unavailable -> {
                        _uiState.value = _uiState.value.copy(
                            isAiRequestInProgress = false,
                            aiErrorMessage = serviceResult.userMessage,
                            aiErrorIssues = serviceResult.validationIssues
                        )
                    }
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                _uiState.value = _uiState.value.copy(
                    isAiRequestInProgress = false,
                    aiStatusMessage = "AI request cancelled. Original dossier preserved."
                )
            } finally {
                activeAiRequestJob = null
            }
        }
    }

    fun acceptAiProposal(
        envelopeId: String,
        selectedSubclaims: List<AiProposedSubclaim>,
        selectedTerms: List<AiProposedTerm>,
        selectedAssumptions: List<AiProposedAssumption>,
        selectedQuestions: List<AiProposedClarificationQuestion>,
        selectedCitations: List<AiProposedCitation>,
        editedNotes: String = "",
        wasEdited: Boolean = false
    ) {
        val dossier = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.acceptAiClaimDecompositionItems(
            dossierId = dossier.id,
            envelopeId = envelopeId,
            selectedSubclaims = selectedSubclaims,
            selectedTerms = selectedTerms,
            selectedAssumptions = selectedAssumptions,
            selectedQuestions = selectedQuestions,
            selectedCitations = selectedCitations,
            editedNotes = editedNotes,
            wasEdited = wasEdited
        )
        if (saved != null) {
            _uiState.value = _uiState.value.copy(
                currentDossier = saved,
                aiStatusMessage = if (wasEdited) {
                    "Edited AI proposal items integrated into dossier with AI-origin provenance."
                } else {
                    "Selected AI proposal items integrated into dossier with AI-origin provenance."
                },
                aiErrorMessage = null
            )
        }
    }

    fun rejectAiProposal(envelopeId: String, reasonNote: String = "") {
        val dossier = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.rejectAiProposal(dossier.id, envelopeId, reasonNote)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(
                currentDossier = saved,
                aiStatusMessage = "AI proposal rejected. Original dossier claims and evidence remained untouched.",
                aiErrorMessage = null
            )
        }
    }

    fun markAiProposalUnverified(envelopeId: String) {
        val dossier = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.markAiProposalUnverified(dossier.id, envelopeId)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(
                currentDossier = saved,
                aiStatusMessage = "AI proposal marked UNVERIFIED for future manual investigation.",
                aiErrorMessage = null
            )
        }
    }

    fun saveAiProposalQuestionsAsOpenQuestions(envelopeId: String, questionTexts: List<String>) {
        val dossier = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.saveAiQuestionsAsOpenQuestions(dossier.id, envelopeId, questionTexts)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(
                currentDossier = saved,
                aiStatusMessage = "Clarification questions saved to dossier Open Questions.",
                aiErrorMessage = null
            )
        }
    }

    fun requestAiProposalClarification(envelopeId: String, questionText: String) {
        val dossier = _uiState.value.currentDossier ?: return
        val saved = notebookRepository.markAiProposalClarificationRequested(dossier.id, envelopeId)
        if (saved != null) {
            _uiState.value = _uiState.value.copy(
                currentDossier = saved,
                pendingClarificationFocusPrompt = questionText
            )
        }
        prepareAiClaimDecomposition(
            statementInput = dossier.effectiveWorkingClaim,
            includeWorkingClaim = true,
            focusQuestion = questionText
        )
    }
}
