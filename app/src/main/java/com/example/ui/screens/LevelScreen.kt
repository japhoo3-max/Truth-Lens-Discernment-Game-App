package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.example.core.model.ChallengeType
import com.example.core.model.LevelDefinition
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.UiState

@Composable
fun LevelScreen(
    state: UiState,
    onBeginActive: () -> Unit,
    onSelectOption: (String) -> Unit,
    onClassifyStatement: (String, com.example.core.model.StatementClassification) -> Unit,
    onSelectBridge: (String) -> Unit,
    onToggleRevealLayer: (String) -> Unit,
    onOpenHintDialog: () -> Unit,
    onDismissHintDialog: () -> Unit,
    onUnlockNextHint: () -> Unit,
    onOpenConfidenceDialog: () -> Unit,
    onDismissConfidenceDialog: () -> Unit,
    onSelectConfidence: (com.example.core.model.ConfidenceLevel) -> Unit,
    onSelectDontKnow: (com.example.core.model.IDontKnowReason) -> Unit,
    onSubmitAssessment: () -> Unit,
    onBack: () -> Unit,
    onToggleHighlightTerm: (String) -> Unit = {},
    onSetTermClarification: (String, com.example.core.model.TermClarificationCategory) -> Unit = { _, _ -> },
    onToggleCompetingMeaning: (String) -> Unit = {},
    onSelectWordsMatterFollowUp: (String) -> Unit = {},
    onCategorizeCard: (String, com.example.core.model.EvidenceCardCategory) -> Unit = { _, _ -> },
    onAnswerEvidenceFollowUp: (String, String) -> Unit = { _, _ -> },
    onSelectContextLayer: (com.example.core.model.ContextLayerType) -> Unit = {},
    onToggleContextDetail: (String) -> Unit = {},
    onSelectComparisonOption: (String) -> Unit = {},
    onSelectFindAssumptionOption: (String) -> Unit = {},
    onToggleFindAssumptionAssumption: (String) -> Unit = {},
    onSelectBridgeOutcome: (String) -> Unit = {},
    onAssignCardRole: (String, com.example.core.model.ArgumentRole) -> Unit = { _, _ -> },
    onSelectStructureAnswer1: (String) -> Unit = {},
    onSelectStructureAnswer2: (String) -> Unit = {},
    onSelectSecondChallengeAnswer: (String) -> Unit = {},
    onToggleAdditionalEvidence: (String) -> Unit = {},
    onSelectSteelmanRepresentation: (String) -> Unit = {},
    onToggleSteelmanConsideration: (String) -> Unit = {},
    onToggleSteelmanCriterion: (String, String) -> Unit = { _, _ -> },
    onSelectSteelmanInvestigate: (String) -> Unit = {},
    onClassifyObjection: (String, com.example.core.model.ObjectionResponseClassification) -> Unit = { _, _ -> },
    onSelectCountercaseOption: (String) -> Unit = {},
    onToggleReverseTheLensCategory: (String) -> Unit = {},
    onAnswerReverseTheLensFinding: (String, String) -> Unit = { _, _ -> },
    onSelectReverseTheLensConclusion: (String) -> Unit = {},
    onUpdateTransferClaimInput: (String) -> Unit = {},
    onToggleTransferKeyTerm: (String) -> Unit = {},
    onUpdateTransferCustomTerm: (String) -> Unit = {},
    onUpdateTransferEvidenceInput: (String) -> Unit = {},
    onUpdateTransferContextInput: (String) -> Unit = {},
    onUpdateTransferAssumptionsInput: (String) -> Unit = {},
    onUpdateTransferSteelmanInput: (String) -> Unit = {},
    onUpdateTransferCountercaseInput: (String) -> Unit = {},
    onSelectTransferConclusionCategory: (String) -> Unit = {},
    onUpdateTransferNextStepInput: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val level = state.activeLevel
    val isIntroStage = state.currentScreen == com.example.viewmodel.Screen.LEVEL_INTRO

    if (isIntroStage) {
        LevelIntroView(
            level = level,
            onBegin = onBeginActive,
            onBack = onBack,
            modifier = modifier
        )
    } else {
        LevelActiveChallengeView(
            state = state,
            onSelectOption = onSelectOption,
            onClassifyStatement = onClassifyStatement,
            onSelectBridge = onSelectBridge,
            onToggleRevealLayer = onToggleRevealLayer,
            onOpenHintDialog = onOpenHintDialog,
            onOpenConfidenceDialog = onOpenConfidenceDialog,
            onBack = onBack,
            onToggleHighlightTerm = onToggleHighlightTerm,
            onSetTermClarification = onSetTermClarification,
            onToggleCompetingMeaning = onToggleCompetingMeaning,
            onSelectWordsMatterFollowUp = onSelectWordsMatterFollowUp,
            onCategorizeCard = onCategorizeCard,
            onAnswerEvidenceFollowUp = onAnswerEvidenceFollowUp,
            onSelectContextLayer = onSelectContextLayer,
            onToggleContextDetail = onToggleContextDetail,
            onSelectComparisonOption = onSelectComparisonOption,
            onSelectFindAssumptionOption = onSelectFindAssumptionOption,
            onToggleFindAssumptionAssumption = onToggleFindAssumptionAssumption,
            onSelectBridgeOutcome = onSelectBridgeOutcome,
            onAssignCardRole = onAssignCardRole,
            onSelectStructureAnswer1 = onSelectStructureAnswer1,
            onSelectStructureAnswer2 = onSelectStructureAnswer2,
            onSelectSecondChallengeAnswer = onSelectSecondChallengeAnswer,
            onToggleAdditionalEvidence = onToggleAdditionalEvidence,
            onSelectSteelmanRepresentation = onSelectSteelmanRepresentation,
            onToggleSteelmanConsideration = onToggleSteelmanConsideration,
            onToggleSteelmanCriterion = onToggleSteelmanCriterion,
            onSelectSteelmanInvestigate = onSelectSteelmanInvestigate,
            onClassifyObjection = onClassifyObjection,
            onSelectCountercaseOption = onSelectCountercaseOption,
            onToggleReverseTheLensCategory = onToggleReverseTheLensCategory,
            onAnswerReverseTheLensFinding = onAnswerReverseTheLensFinding,
            onSelectReverseTheLensConclusion = onSelectReverseTheLensConclusion,
            onUpdateTransferClaimInput = onUpdateTransferClaimInput,
            onToggleTransferKeyTerm = onToggleTransferKeyTerm,
            onUpdateTransferCustomTerm = onUpdateTransferCustomTerm,
            onUpdateTransferEvidenceInput = onUpdateTransferEvidenceInput,
            onUpdateTransferContextInput = onUpdateTransferContextInput,
            onUpdateTransferAssumptionsInput = onUpdateTransferAssumptionsInput,
            onUpdateTransferSteelmanInput = onUpdateTransferSteelmanInput,
            onUpdateTransferCountercaseInput = onUpdateTransferCountercaseInput,
            onSelectTransferConclusionCategory = onSelectTransferConclusionCategory,
            onUpdateTransferNextStepInput = onUpdateTransferNextStepInput,
            modifier = modifier
        )
    }

    // Hint Dialog
    if (state.showHintDialog) {
        HintDialog(
            hints = level.hints,
            unlockedHintTier = state.unlockedHintTier,
            onUnlockNextHint = onUnlockNextHint,
            onDismiss = onDismissHintDialog
        )
    }

    // Confidence Calibration Dialog
    if (state.showConfidenceDialog) {
        ConfidenceCalibrationDialog(
            selectedConfidence = state.selectedConfidence,
            isDontKnowSelected = state.isDontKnowSelected,
            selectedDontKnowReason = state.selectedDontKnowReason,
            onSelectConfidence = onSelectConfidence,
            onSelectDontKnow = onSelectDontKnow,
            onSubmitAssessment = onSubmitAssessment,
            onDismiss = onDismissConfidenceDialog
        )
    }
}

@Composable
private fun LevelIntroView(
    level: LevelDefinition,
    onBegin: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("intro_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "LEVEL ${level.levelNumber}",
                    style = MaterialTheme.typography.titleMedium,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LensApertureVisual(sizeDp = 100.dp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = level.title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Serif),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = level.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // TODAY'S SKILL
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardBackground),
                border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "TODAY'S SKILL",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = level.skill.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = level.skill.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        // WHY IT MATTERS
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = LensCardElevated),
                border = BorderStroke(1.dp, LensBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "WHY IT MATTERS",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = level.whyItMatters,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        lineHeight = 22.sp
                    )
                }
            }
        }

        // Claim Sneak Peek
        item {
            LensFocusCard(
                claim = level.claimToExamine,
                skill = level.skill,
                headerLabel = "CLAIM TO BE EXAMINED"
            )
        }

        // BEGIN BUTTON
        item {
            Button(
                onClick = onBegin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("begin_level_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberIllumination,
                    contentColor = MidnightNavy
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "BEGIN EXAMINATION",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Begin",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelActiveChallengeView(
    state: UiState,
    onSelectOption: (String) -> Unit,
    onClassifyStatement: (String, com.example.core.model.StatementClassification) -> Unit,
    onSelectBridge: (String) -> Unit,
    onToggleRevealLayer: (String) -> Unit,
    onOpenHintDialog: () -> Unit,
    onOpenConfidenceDialog: () -> Unit,
    onBack: () -> Unit,
    onToggleHighlightTerm: (String) -> Unit,
    onSetTermClarification: (String, com.example.core.model.TermClarificationCategory) -> Unit,
    onToggleCompetingMeaning: (String) -> Unit,
    onSelectWordsMatterFollowUp: (String) -> Unit,
    onCategorizeCard: (String, com.example.core.model.EvidenceCardCategory) -> Unit,
    onAnswerEvidenceFollowUp: (String, String) -> Unit,
    onSelectContextLayer: (com.example.core.model.ContextLayerType) -> Unit,
    onToggleContextDetail: (String) -> Unit,
    onSelectComparisonOption: (String) -> Unit,
    onSelectFindAssumptionOption: (String) -> Unit,
    onToggleFindAssumptionAssumption: (String) -> Unit,
    onSelectBridgeOutcome: (String) -> Unit,
    onAssignCardRole: (String, com.example.core.model.ArgumentRole) -> Unit,
    onSelectStructureAnswer1: (String) -> Unit,
    onSelectStructureAnswer2: (String) -> Unit,
    onSelectSecondChallengeAnswer: (String) -> Unit,
    onToggleAdditionalEvidence: (String) -> Unit,
    onSelectSteelmanRepresentation: (String) -> Unit,
    onToggleSteelmanConsideration: (String) -> Unit,
    onToggleSteelmanCriterion: (String, String) -> Unit,
    onSelectSteelmanInvestigate: (String) -> Unit,
    onClassifyObjection: (String, com.example.core.model.ObjectionResponseClassification) -> Unit = { _, _ -> },
    onSelectCountercaseOption: (String) -> Unit = {},
    onToggleReverseTheLensCategory: (String) -> Unit = {},
    onAnswerReverseTheLensFinding: (String, String) -> Unit = { _, _ -> },
    onSelectReverseTheLensConclusion: (String) -> Unit = {},
    onUpdateTransferClaimInput: (String) -> Unit = {},
    onToggleTransferKeyTerm: (String) -> Unit = {},
    onUpdateTransferCustomTerm: (String) -> Unit = {},
    onUpdateTransferEvidenceInput: (String) -> Unit = {},
    onUpdateTransferContextInput: (String) -> Unit = {},
    onUpdateTransferAssumptionsInput: (String) -> Unit = {},
    onUpdateTransferSteelmanInput: (String) -> Unit = {},
    onUpdateTransferCountercaseInput: (String) -> Unit = {},
    onSelectTransferConclusionCategory: (String) -> Unit = {},
    onUpdateTransferNextStepInput: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val level = state.activeLevel

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Active Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("active_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "Level ${level.levelNumber} Investigation",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = level.skill.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureCyan
                        )
                    }
                }

                // Hints Button (Hidden in Level 12 / Transfer Test to remove scaffolding)
                if (level.challengeType != ChallengeType.TRANSFER_TEST && level.levelNumber != 12) {
                    OutlinedButton(
                        onClick = onOpenHintDialog,
                        modifier = Modifier.testTag("open_hints_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (state.unlockedHintTier > 0) AmberIllumination.copy(alpha = 0.15f) else Color.Transparent
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (state.unlockedHintTier > 0) AmberIllumination else LensBorder
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = "Hints",
                            tint = if (state.unlockedHintTier > 0) AmberIllumination else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Hints (${state.unlockedHintTier}/3)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.unlockedHintTier > 0) AmberIllumination else TextSecondary
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = LensCardElevated,
                        border = BorderStroke(1.dp, LensBorder)
                    ) {
                        Text(
                            text = "Scaffolding Removed",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberIllumination,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // The Claim in High Focus
        item {
            LensFocusCard(
                claim = level.claimToExamine,
                skill = level.skill
            )
        }

        // Challenge Specific Content
        item {
            when (level.challengeType) {
                ChallengeType.MULTIPLE_CHOICE -> {
                    MultipleChoiceChallengeView(
                        options = level.multipleChoiceOptions,
                        selectedOptionId = state.selectedOptionId,
                        onSelectOption = onSelectOption
                    )
                }

                ChallengeType.CLAIM_CLASSIFICATION -> {
                    ClaimClassificationChallengeView(
                        statements = level.statementItems,
                        userClassifications = state.userClassifications,
                        onClassifyStatement = onClassifyStatement
                    )
                }

                ChallengeType.CLAIM_PEEL -> {
                    ClaimPeelChallengeView(
                        peelItems = level.peelItems,
                        selectedBridgeId = state.selectedBridgeId,
                        onSelectBridge = onSelectBridge,
                        revealedLayers = state.revealedLayers,
                        onToggleRevealLayer = onToggleRevealLayer
                    )
                }

                ChallengeType.WORDS_MATTER -> {
                    level.wordsMatterData?.let { data ->
                        WordsMatterChallengeView(
                            data = data,
                            highlightedTermIds = state.highlightedTermIds,
                            termClarifications = state.termClarifications,
                            selectedCompetingMeanings = state.selectedCompetingMeanings,
                            followUpOptionId = state.wordsMatterFollowUpOptionId,
                            onToggleHighlightTerm = onToggleHighlightTerm,
                            onSetTermClarification = onSetTermClarification,
                            onToggleCompetingMeaning = onToggleCompetingMeaning,
                            onSelectFollowUpOption = onSelectWordsMatterFollowUp
                        )
                    }
                }

                ChallengeType.EVIDENCE_OR_ASSERTION -> {
                    level.evidenceData?.let { data ->
                        EvidenceOrAssertionChallengeView(
                            data = data,
                            cardCategoryMap = state.cardCategoryMap,
                            followUpAnswers = state.evidenceFollowUpAnswers,
                            onCategorizeCard = onCategorizeCard,
                            onAnswerFollowUp = onAnswerEvidenceFollowUp
                        )
                    }
                }

                ChallengeType.CONTEXT_MATTERS -> {
                    level.contextData?.let { data ->
                        ContextMattersChallengeView(
                            data = data,
                            currentLayer = state.currentContextLayer,
                            inspectedLayers = state.inspectedContextLayers,
                            selectedDetailIds = state.selectedContextDetailIds,
                            selectedComparisonId = state.selectedComparisonOptionId,
                            onSelectLayer = onSelectContextLayer,
                            onToggleDetail = onToggleContextDetail,
                            onSelectComparison = onSelectComparisonOption
                        )
                    }
                }

                ChallengeType.FIND_THE_ASSUMPTION -> {
                    level.findAssumptionData?.let { data ->
                        FindAssumptionChallengeView(
                            data = data,
                            selectedOptionId = state.findAssumptionSelectedOptionId,
                            selectedAssumptionIds = state.findAssumptionSelectedAssumptionIds,
                            selectedBridgeOutcomeId = state.findAssumptionSelectedBridgeOutcomeId,
                            onSelectOption = onSelectFindAssumptionOption,
                            onToggleAssumption = onToggleFindAssumptionAssumption,
                            onSelectBridgeOutcome = onSelectBridgeOutcome
                        )
                    }
                }

                ChallengeType.BUILD_ARGUMENT -> {
                    level.buildArgumentData?.let { data ->
                        BuildArgumentChallengeView(
                            data = data,
                            assignedRoles = state.buildArgumentCardRoles,
                            structureAnswer1 = state.buildArgumentStructureAnswer1,
                            structureAnswer2 = state.buildArgumentStructureAnswer2,
                            secondChallengeAnswer = state.buildArgumentSecondChallengeAnswer,
                            selectedEvidenceIds = state.buildArgumentSelectedEvidenceIds,
                            onAssignRole = onAssignCardRole,
                            onSelectStructureAnswer1 = onSelectStructureAnswer1,
                            onSelectStructureAnswer2 = onSelectStructureAnswer2,
                            onSelectSecondChallengeAnswer = onSelectSecondChallengeAnswer,
                            onToggleAdditionalEvidence = onToggleAdditionalEvidence
                        )
                    }
                }

                ChallengeType.STEELMAN -> {
                    level.steelmanData?.let { data ->
                        SteelmanChallengeView(
                            data = data,
                            selectedRepresentationId = state.steelmanSelectedRepresentationId,
                            selectedConsiderationIds = state.steelmanSelectedConsiderationIds,
                            evaluatedCriteriaMap = state.steelmanEvaluatedCriteriaMap,
                            selectedInvestigateId = state.steelmanInvestigateAnswerId,
                            onSelectRepresentation = onSelectSteelmanRepresentation,
                            onToggleConsideration = onToggleSteelmanConsideration,
                            onToggleCriterion = onToggleSteelmanCriterion,
                            onSelectInvestigate = onSelectSteelmanInvestigate
                        )
                    }
                }

                ChallengeType.COUNTERCASE -> {
                    level.countercaseData?.let { data ->
                        CountercaseChallengeView(
                            data = data,
                            classifications = state.countercaseClassifications,
                            selectedOptionId = state.countercaseSelectedOptionId,
                            onClassifyObjection = onClassifyObjection,
                            onSelectOption = onSelectCountercaseOption
                        )
                    }
                }

                ChallengeType.REVERSE_THE_LENS -> {
                    level.reverseTheLensData?.let { data ->
                        ReverseTheLensChallengeView(
                            data = data,
                            selectedCategoryIds = state.reverseTheLensSelectedCategoryIds,
                            findingAnswers = state.reverseTheLensFindingAnswers,
                            selectedConclusionOptionId = state.reverseTheLensConclusionOptionId,
                            onToggleCategory = onToggleReverseTheLensCategory,
                            onAnswerFinding = onAnswerReverseTheLensFinding,
                            onSelectConclusion = onSelectReverseTheLensConclusion
                        )
                    }
                }

                ChallengeType.TRANSFER_TEST -> {
                    level.transferTestData?.let { data ->
                        TransferTestWorkspaceView(
                            data = data,
                            claimInput = state.transferClaimInput,
                            selectedKeyTerms = state.transferSelectedKeyTerms,
                            customTermInput = state.transferCustomTermInput,
                            evidenceInput = state.transferEvidenceInput,
                            contextInput = state.transferContextInput,
                            assumptionsInput = state.transferAssumptionsInput,
                            steelmanInput = state.transferSteelmanInput,
                            countercaseInput = state.transferCountercaseInput,
                            conclusionCategory = state.transferConclusionCategory,
                            nextStepInput = state.transferNextStepInput,
                            onUpdateClaimInput = onUpdateTransferClaimInput,
                            onToggleKeyTerm = onToggleTransferKeyTerm,
                            onUpdateCustomTerm = onUpdateTransferCustomTerm,
                            onUpdateEvidenceInput = onUpdateTransferEvidenceInput,
                            onUpdateContextInput = onUpdateTransferContextInput,
                            onUpdateAssumptionsInput = onUpdateTransferAssumptionsInput,
                            onUpdateSteelmanInput = onUpdateTransferSteelmanInput,
                            onUpdateCountercaseInput = onUpdateTransferCountercaseInput,
                            onSelectConclusionCategory = onSelectTransferConclusionCategory,
                            onUpdateNextStepInput = onUpdateTransferNextStepInput
                        )
                    }
                }

                else -> {
                    MultipleChoiceChallengeView(
                        options = level.multipleChoiceOptions,
                        selectedOptionId = state.selectedOptionId,
                        onSelectOption = onSelectOption
                    )
                }
            }
        }

        // Action Button: Examine & Calibrate
        item {
            val isActionReady = when (level.challengeType) {
                ChallengeType.MULTIPLE_CHOICE -> state.selectedOptionId != null
                ChallengeType.CLAIM_CLASSIFICATION -> state.userClassifications.size >= level.statementItems.size
                ChallengeType.CLAIM_PEEL -> state.selectedBridgeId != null
                ChallengeType.WORDS_MATTER -> state.highlightedTermIds.isNotEmpty() && state.wordsMatterFollowUpOptionId != null
                ChallengeType.EVIDENCE_OR_ASSERTION -> state.cardCategoryMap.size >= (level.evidenceData?.cards?.size ?: 6)
                ChallengeType.CONTEXT_MATTERS -> state.selectedContextDetailIds.isNotEmpty() && state.selectedComparisonOptionId != null
                ChallengeType.FIND_THE_ASSUMPTION -> state.findAssumptionSelectedOptionId != null
                ChallengeType.BUILD_ARGUMENT -> state.buildArgumentCardRoles.size >= 4 && state.buildArgumentSecondChallengeAnswer != null
                ChallengeType.STEELMAN -> state.steelmanSelectedRepresentationId != null && state.steelmanInvestigateAnswerId != null
                ChallengeType.COUNTERCASE -> state.countercaseSelectedOptionId != null
                ChallengeType.REVERSE_THE_LENS -> state.reverseTheLensConclusionOptionId != null
                ChallengeType.TRANSFER_TEST -> state.transferConclusionCategory.isNotBlank()
                else -> true
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onOpenConfidenceDialog,
                enabled = isActionReady,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("examine_and_calibrate_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberIllumination,
                    contentColor = MidnightNavy,
                    disabledContainerColor = LensBorder,
                    disabledContentColor = TextMuted
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = "Test",
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "EXAMINE & CALIBRATE",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
