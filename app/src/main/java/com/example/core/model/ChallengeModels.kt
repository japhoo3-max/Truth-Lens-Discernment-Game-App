package com.example.core.model

enum class ChallengeType {
    MULTIPLE_CHOICE,
    CLAIM_CLASSIFICATION,
    CLAIM_PEEL,
    WORDS_MATTER,
    EVIDENCE_OR_ASSERTION,
    CONTEXT_MATTERS,
    FIND_THE_ASSUMPTION,
    BUILD_ARGUMENT,
    STEELMAN,
    COUNTERCASE,
    REVERSE_THE_LENS,
    TRANSFER_TEST
}

data class ChallengeOption(
    val id: String,
    val text: String,
    val isCorrect: Boolean,
    val explanation: String
)

data class StatementItem(
    val id: String,
    val statement: String,
    val correctClassification: StatementClassification,
    val explanation: String
)

data class ClaimPeelItem(
    val id: String,
    val text: String,
    val isBridgeAssumption: Boolean = false,
    val explanation: String
)

// --- Level 4: Words Matter Models ---
enum class TermClarificationCategory(val label: String) {
    UNCLEAR_DEFINITION("Definition is unclear"),
    MULTIPLE_MEANINGS("The word may have multiple meanings"),
    UNSTATED_ASSUMPTION("Contains an unstated assumption"),
    SUFFICIENTLY_CLEAR("Expression is sufficiently clear"),
    NEEDS_MORE_CONTEXT("More context is needed")
}

data class TermClarificationItem(
    val id: String,
    val term: String,
    val plausibleClarifications: Set<TermClarificationCategory>,
    val explanation: String
)

data class CompetingInterpretation(
    val id: String,
    val label: String,
    val text: String,
    val traditionOrContext: String
)

data class WordsMatterData(
    val selectableTerms: List<TermClarificationItem>,
    val competingMeaningsOfDivineNature: List<CompetingInterpretation>,
    val followUpQuestion: String = "Can we determine which meaning the speaker intends from the claim alone?",
    val followUpOptions: List<ChallengeOption> = emptyList()
)

// --- Level 5: Evidence or Assertion Models ---
enum class EvidenceCardCategory(val label: String, val shortDescription: String) {
    CLAIM_OR_ASSERTION("Claim or Assertion", "A proposition asserting a viewpoint requiring support"),
    EVIDENCE("Evidence", "Checkable textual, historical, or documented data"),
    INTERPRETATION("Interpretation", "A perspective or meaning read into the evidence"),
    INFERENCE("Inference", "A deductive or logical step drawn from premises"),
    INSUFFICIENT_INFO("Method / Insufficient Info", "A procedural guideline or statement lacking conclusive data")
}

data class EvidenceCard(
    val id: String,
    val cardCode: String, // "CARD A", "CARD B", etc.
    val statement: String,
    val scriptureReference: String? = null,
    val primaryCategory: EvidenceCardCategory,
    val acceptableCategories: Set<EvidenceCardCategory>,
    val feedbackExplanation: String
)

data class EvidenceFollowUpQuestion(
    val id: String,
    val question: String,
    val options: List<ChallengeOption>
)

data class EvidenceOrAssertionData(
    val cards: List<EvidenceCard>,
    val followUpQuestions: List<EvidenceFollowUpQuestion>
)

// --- Level 6: Context Matters Models ---
enum class ContextLayerType(val label: String, val scopeDescription: String) {
    VERSE("The Verse", "The immediate command or sentence"),
    PARAGRAPH("The Paragraph", "Immediate literary unit and immediate reasoning"),
    SECTION("The Section", "Wider discourse, audience, and thematic flow"),
    BOOK("The Book", "Author's overarching message, audience, and purpose")
}

data class ContextLayerInfo(
    val layerType: ContextLayerType,
    val reference: String,
    val textOrSummary: String,
    val literaryInsight: String,
    val sourceAttribution: String = "World English Bible (Public Domain)"
)

data class ContextDetailOption(
    val id: String,
    val text: String,
    val isRelevantToInterpretation: Boolean,
    val rationale: String
)

data class ContextComparisonOption(
    val id: String,
    val label: String,
    val statement: String,
    val isLeapWithoutEvidence: Boolean,
    val analysis: String
)

data class ContextMattersData(
    val centralQuestion: String,
    val scriptureCitation: String,
    val layers: List<ContextLayerInfo>,
    val contextualDetails: List<ContextDetailOption>,
    val comparisonPrompt: String,
    val comparisonOptions: List<ContextComparisonOption>
)

// --- Level 7: Find the Assumption Models ---
data class AssumptionOption(
    val id: String,
    val text: String,
    val isValidAssumption: Boolean,
    val explanation: String
)

data class BridgeOutcomeOption(
    val id: String,
    val title: String,
    val description: String,
    val whenAppropriate: String
)

data class FindAssumptionData(
    val primaryPremises: List<String>,
    val primaryConclusion: String,
    val primaryQuestion: String,
    val primaryOptions: List<ChallengeOption>,
    val multipleAssumptionArgument: String,
    val multipleAssumptionPrompt: String,
    val multipleAssumptionOptions: List<AssumptionOption>,
    val bridgePremises: List<String>,
    val bridgeHiddenAssumption: String,
    val bridgeConclusion: String,
    val bridgeOutcomes: List<BridgeOutcomeOption>
)

// --- Level 8: Build the Argument Models ---
enum class ArgumentRole(val label: String) {
    PREMISE("Premise"),
    ASSUMPTION("Hidden Assumption"),
    CONCLUSION("Conclusion")
}

data class ArgumentCard(
    val id: String,
    val cardCode: String,
    val text: String,
    val correctRole: ArgumentRole,
    val explanation: String
)

data class AdditionalEvidenceOption(
    val id: String,
    val text: String,
    val isRelevant: Boolean,
    val explanation: String
)

data class BuildArgumentData(
    val cards: List<ArgumentCard>,
    val structureQuestion1: String,
    val structureOptions1: List<ChallengeOption>,
    val structureQuestion2: String,
    val structureOptions2: List<ChallengeOption>,
    val secondChallengeArgument: String,
    val secondChallengePremise: String,
    val secondChallengeObservation: String,
    val secondChallengeConclusion: String,
    val secondChallengeQuestion: String,
    val secondChallengeOptions: List<ChallengeOption>,
    val additionalEvidencePrompt: String,
    val additionalEvidenceOptions: List<AdditionalEvidenceOption>
)

// --- Level 9: Steelman Models ---
data class SteelmanConsideration(
    val id: String,
    val text: String,
    val isHelpfulForStrongFairCase: Boolean,
    val roleType: String
)

data class PositionRepresentation(
    val id: String,
    val title: String,
    val statement: String,
    val isFairSteelman: Boolean,
    val feedback: String
)

data class SteelmanCriterion(
    val id: String,
    val question: String
)

data class SteelmanData(
    val targetPosition: String,
    val mainQuestion: String,
    val mainOptions: List<ChallengeOption>,
    val constructionClaim: String,
    val constructionConsiderations: List<SteelmanConsideration>,
    val evaluationRepresentations: List<PositionRepresentation>,
    val evaluationCriteria: List<SteelmanCriterion>,
    val investigateQuestion: String,
    val investigateOptions: List<ChallengeOption>
)

// --- Level 10: Countercase Models ---
enum class ObjectionResponseClassification(val label: String, val description: String) {
    AD_HOMINEM("Personal Attack (Ad Hominem)", "Attacks the speaker's motives, character, or orthodoxy instead of the reasoning"),
    CONTRADICTORY_ASSERTION("Contradictory Assertion", "Merely denies the conclusion without addressing the evidence or premises"),
    SUBSTANTIVE_COUNTERCASE("Substantive Countercase", "Directly addresses the premise, methodology, or evidence with checkable reasoning"),
    DIVERSION("Diversion / Avoidance", "Changes the subject or claims the question doesn't matter, avoiding the argument")
}

data class ObjectionClassificationItem(
    val id: String,
    val responseText: String,
    val correctClassification: ObjectionResponseClassification,
    val feedbackExplanation: String
)

enum class CountercaseComponentType(val label: String, val purpose: String) {
    TARGET("1. Target", "Identifies the specific premise or assumption being challenged"),
    REASON("2. Reason", "Explains why that premise is false, incomplete, or unjustified"),
    SUPPORT("3. Support", "Provides checkable textual, historical, or logical evidence"),
    LIMIT("4. Limit", "Clarifies the scope of what the objection does and does not prove")
}

data class CountercaseComponentCard(
    val id: String,
    val componentType: CountercaseComponentType,
    val text: String,
    val explanation: String
)

data class CountercaseData(
    val centralClaim: String,
    val objectionItems: List<ObjectionClassificationItem>,
    val componentCards: List<CountercaseComponentCard>,
    val mainQuestion: String,
    val mainOptions: List<ChallengeOption>
)

// --- Level 11: Reverse the Lens Models ---
data class ExpectedEvidenceCategory(
    val id: String,
    val title: String,
    val description: String,
    val isExpectedIfClaimTrue: Boolean,
    val whatItEstablishes: String,
    val whatItCannotEstablish: String
)

data class HypotheticalFinding(
    val id: String,
    val findingCode: String,
    val description: String,
    val correctEvaluationOptionId: String,
    val evaluationOptions: List<ChallengeOption>
)

data class ReverseTheLensData(
    val centralClaim: String,
    val hypotheticalNotice: String,
    val expectedCategories: List<ExpectedEvidenceCategory>,
    val findings: List<HypotheticalFinding>,
    val calibratedConclusionQuestion: String,
    val calibratedConclusionOptions: List<ChallengeOption>
)

// --- Level 12: The Transfer Test Models ---
data class TransferTestRubricDimension(
    val id: String,
    val dimensionName: String,
    val description: String,
    val benchmarkCriterion: String = ""
)

data class TransferTestData(
    val claimToExamine: String,
    val contextVerses: String = "1 Thessalonians 5:19–22; 1 John 4:1; Acts 17:11",
    val availableKeyTerms: List<String>,
    val availableBiblicalAnchors: List<String>,
    val rubricDimensions: List<TransferTestRubricDimension>,
    val transparentEvaluationNotice: String = "Because Truth Lens is operating in offline mode, it evaluates your entry based on key discernment concepts, structure, and depth rather than full semantic analysis."
)

// --- Shared Core Models ---
data class HintDefinition(
    val level1Question: String,
    val level2Direction: String,
    val level3Teaching: String
)

data class TransferTestDraft(
    val claimInput: String = "",
    val selectedKeyTerms: Set<String> = emptySet(),
    val customTermInput: String = "",
    val evidenceInput: String = "",
    val contextInput: String = "",
    val assumptionsInput: String = "",
    val steelmanInput: String = "",
    val countercaseInput: String = "",
    val conclusionCategory: String = "",
    val nextStepInput: String = ""
)

data class TransferTestEvaluationBreakdown(
    val completedSectionsCount: Int,
    val structuralCompletionSummary: String,
    val reasoningIndicators: List<String>,
    val evaluationLimitationsDisclaimer: String,
    val selfCalibrationFeedback: String
)

data class FeedbackResult(
    val whatYouSaw: String,
    val whatYouMissed: String,
    val whyItMatters: String,
    val tryThisNext: String,
    val scoreEarned: Int,
    val maxScore: Int = 100,
    val confidenceFeedback: String? = null,
    val isMastered: Boolean = false,
    val learningPoint: String = "",
    val transferBreakdown: TransferTestEvaluationBreakdown? = null
)

data class LevelDefinition(
    val levelNumber: Int,
    val title: String,
    val subtitle: String,
    val skill: DiscernmentSkill,
    val whyItMatters: String,
    val claimToExamine: String,
    val learningPoint: String,
    val challengeType: ChallengeType,
    val hints: HintDefinition,
    val multipleChoiceOptions: List<ChallengeOption> = emptyList(),
    val statementItems: List<StatementItem> = emptyList(),
    val peelItems: List<ClaimPeelItem> = emptyList(),
    val wordsMatterData: WordsMatterData? = null,
    val evidenceData: EvidenceOrAssertionData? = null,
    val contextData: ContextMattersData? = null,
    val findAssumptionData: FindAssumptionData? = null,
    val buildArgumentData: BuildArgumentData? = null,
    val steelmanData: SteelmanData? = null,
    val countercaseData: CountercaseData? = null,
    val reverseTheLensData: ReverseTheLensData? = null,
    val transferTestData: TransferTestData? = null,
    val isAvailableByDefault: Boolean = false
)

data class PlayerProgress(
    val currentCampaignId: String = "learn_to_see",
    val highestUnlockedLevel: Int = 1,
    val completedLevelNumbers: Set<Int> = emptySet(),
    val masteredLevelNumbers: Set<Int> = emptySet(),
    val levelScores: Map<Int, Int> = emptyMap(),
    val skillRatings: Map<DiscernmentSkill, Int> = emptyMap(),
    val hintsUsedTotal: Int = 0,
    val dailyBereanCompletedDates: Set<String> = emptySet(),
    val totalDiscernmentXP: Int = 0
) {
    val currentTier: ProgressionTier
        get() {
            val completed = completedLevelNumbers.size
            return when {
                completed >= 12 -> ProgressionTier.BEREAN
                completed >= 10 -> ProgressionTier.TEACHER
                completed >= 8 -> ProgressionTier.DISCERNER
                completed >= 6 -> ProgressionTier.TESTER
                completed >= 3 -> ProgressionTier.EXAMINER
                completed >= 1 -> ProgressionTier.OBSERVER
                else -> ProgressionTier.HEARER
            }
        }
}

data class AtlasConcept(
    val id: String,
    val name: String,
    val shortSummary: String,
    val fullContext: String,
    val category: String,
    val relations: List<ConceptRelation>
)

data class ConceptRelation(
    val targetConcept: String,
    val relationType: RelationType,
    val note: String
)

enum class RelationType(val label: String) {
    RELATED("Related To"),
    SIMILAR("Superficially Similar To"),
    CONTRASTS_WITH("Contrasts With"),
    HISTORICALLY_INFLUENCED("Historically Influenced By"),
    DISPUTED("Theologically Disputed With"),
    DEVELOPS_FROM("Develops From"),
    REACTS_AGAINST("Reacts Against")
}
