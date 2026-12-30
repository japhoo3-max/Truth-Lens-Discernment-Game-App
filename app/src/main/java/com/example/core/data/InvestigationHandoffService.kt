package com.example.core.data

import com.example.core.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class DossierValidationResult(
    val isValid: Boolean,
    val issues: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)

enum class DossierParseErrorCode {
    EMPTY_INPUT,
    TOO_LARGE,
    MALFORMED_JSON,
    UNSUPPORTED_SCHEMA,
    MISSING_REQUIRED_FIELD
}

sealed class DossierJsonParseResult {
    data class Success(val dossier: InvestigationDossier) : DossierJsonParseResult()
    data class Failure(val userMessage: String, val errorCode: DossierParseErrorCode) : DossierJsonParseResult()
}

interface InvestigationHandoffService {
    fun prepareDossierFromTransferDraft(
        draft: TransferTestDraft,
        levelNumber: Int = 12,
        feedback: FeedbackResult? = null,
        confidence: ConfidenceLevel? = null,
        dontKnowReason: IDontKnowReason? = null
    ): InvestigationDossier

    fun validateDossier(dossier: InvestigationDossier): DossierValidationResult

    fun formatHumanReadableExport(dossier: InvestigationDossier): String

    fun exportToJson(dossier: InvestigationDossier): String

    fun importFromJson(jsonString: String): InvestigationDossier?

    fun importFromJsonDetailed(jsonString: String): DossierJsonParseResult {
        val parsed = importFromJson(jsonString)
        return if (parsed != null) {
            DossierJsonParseResult.Success(parsed)
        } else {
            DossierJsonParseResult.Failure(
                userMessage = "Unable to parse dossier JSON.",
                errorCode = DossierParseErrorCode.MALFORMED_JSON
            )
        }
    }
}

class InvestigationHandoffServiceImpl : InvestigationHandoffService {

    override fun prepareDossierFromTransferDraft(
        draft: TransferTestDraft,
        levelNumber: Int,
        feedback: FeedbackResult?,
        confidence: ConfidenceLevel?,
        dontKnowReason: IDontKnowReason?
    ): InvestigationDossier {
        val defaultClaim = "Because Christians have the Holy Spirit, every spiritual impression a Christian receives should be treated as God's direct revelation."
        val claim = if (draft.claimInput.isNotBlank()) draft.claimInput.trim() else defaultClaim
        val isUnfinished = draft.claimInput.isBlank() || draft.conclusionCategory.isBlank()

        // Key terms
        val termsList = mutableListOf<DossierTermItem>()
        draft.selectedKeyTerms.forEach { term ->
            termsList.add(
                DossierTermItem(
                    term = term,
                    definitionOrDistinction = null,
                    provenance = DossierProvenanceType.PLAYER_INPUT
                )
            )
        }
        if (draft.customTermInput.isNotBlank()) {
            termsList.add(
                DossierTermItem(
                    term = "Custom Distinction",
                    definitionOrDistinction = draft.customTermInput.trim(),
                    provenance = DossierProvenanceType.PLAYER_INPUT
                )
            )
        }

        // Evidence
        val evidenceList = mutableListOf<DossierEntryItem>()
        if (draft.evidenceInput.isNotBlank()) {
            evidenceList.add(
                DossierEntryItem(
                    content = draft.evidenceInput.trim(),
                    provenance = DossierProvenanceType.PLAYER_INPUT,
                    contextNote = "Player-identified testing criteria (unverified empirical claim)",
                    isVerified = false
                )
            )
        }

        // Contextual questions
        val contextList = mutableListOf<DossierEntryItem>()
        if (draft.contextInput.isNotBlank()) {
            contextList.add(
                DossierEntryItem(
                    content = draft.contextInput.trim(),
                    provenance = DossierProvenanceType.PLAYER_INPUT,
                    contextNote = "Player literary/canonical context observation",
                    isVerified = false
                )
            )
        }

        // Assumptions
        val assumptionsList = mutableListOf<DossierEntryItem>()
        if (draft.assumptionsInput.isNotBlank()) {
            assumptionsList.add(
                DossierEntryItem(
                    content = draft.assumptionsInput.trim(),
                    provenance = DossierProvenanceType.PLAYER_INPUT,
                    contextNote = "Player-identified hidden bridge assumption",
                    isVerified = false
                )
            )
        }

        // Steelman
        val steelmanItem = if (draft.steelmanInput.isNotBlank()) {
            DossierEntryItem(
                content = draft.steelmanInput.trim(),
                provenance = DossierProvenanceType.PLAYER_INPUT,
                contextNote = "Strongest charitable formulation of opposing view",
                isVerified = false
            )
        } else null

        // Countercase
        val countercaseItem = if (draft.countercaseInput.isNotBlank()) {
            DossierEntryItem(
                content = draft.countercaseInput.trim(),
                provenance = DossierProvenanceType.PLAYER_INPUT,
                contextNote = "Targeted countercase addressing premises with limits",
                isVerified = false
            )
        } else null

        // Provisional Conclusion
        val conclusionItem = if (draft.conclusionCategory.isNotBlank()) {
            DossierProvisionalConclusion(
                verdictText = draft.conclusionCategory.trim(),
                confidenceRating = confidence,
                uncertaintyReason = dontKnowReason,
                provenance = DossierProvenanceType.PLAYER_INPUT,
                isProvisional = true
            )
        } else null

        // Next steps
        val nextStepsList = mutableListOf<DossierEntryItem>()
        if (draft.nextStepInput.isNotBlank()) {
            nextStepsList.add(
                DossierEntryItem(
                    content = draft.nextStepInput.trim(),
                    provenance = DossierProvenanceType.PLAYER_INPUT,
                    contextNote = "Proposed investigative inquiry",
                    isVerified = false
                )
            )
        }

        // Game feedback metadata (strictly isolated from player content)
        val gameFeedback = if (feedback?.transferBreakdown != null) {
            val tb = feedback.transferBreakdown
            DossierGameFeedback(
                structuralCompleteness = tb.structuralCompletionSummary,
                observableIndicators = tb.reasoningIndicators,
                calibrationMessage = feedback.confidenceFeedback,
                limitationsNotice = tb.evaluationLimitationsDisclaimer
            )
        } else null

        val scoreMetadata = if (feedback != null) {
            DossierScoreMetadata(
                scoreEarned = feedback.scoreEarned,
                isMastered = feedback.isMastered,
                maxScore = feedback.maxScore
            )
        } else null

        val generatedId = UUID.randomUUID().toString()
        val derivedTitle = "Transfer Test: " + (if (claim.length > 40) claim.take(37) + "..." else claim)
        val initialStatus = if (isUnfinished) InvestigationStatus.QUESTION_CAPTURED else InvestigationStatus.ASSESSMENT_PROVISIONAL

        return InvestigationDossier(
            id = generatedId,
            schemaVersion = "1.0.0",
            createdAtEpochMs = System.currentTimeMillis(),
            lastModifiedEpochMs = System.currentTimeMillis(),
            sourceCampaignId = "learn_to_see",
            sourceLevelNumber = levelNumber,
            sourceLevelTitle = "The Transfer Test",
            isFromUnfinishedDraft = isUnfinished,
            title = derivedTitle,
            status = initialStatus,
            tags = listOf("Transfer Test", "Campaign One"),
            userNotes = null,
            revisionHistory = listOf(
                DossierHistoryEntry(
                    dossierId = generatedId,
                    fieldChanged = "INITIAL_CREATION",
                    newValue = "Created from Campaign One Level 12 Transfer Test",
                    changeOrigin = "TRANSFER_TEST"
                )
            ),
            originalClaimText = claim,
            decomposedSubclaims = listOf(
                "Subclaim 1: Believers possess the indwelling Holy Spirit.",
                "Subclaim 2: Internal impressions during prayer channel direct divine revelation without error."
            ),
            keyTermsToDefine = termsList,
            evidenceToExamine = evidenceList,
            contextualQuestions = contextList,
            identifiedAssumptions = assumptionsList,
            strongestSupportingArgument = steelmanItem,
            strongestCounterargument = countercaseItem,
            provisionalConclusion = conclusionItem,
            nextInvestigativeSteps = nextStepsList,
            unresolvedQuestions = listOf(
                DossierEntryItem(
                    content = "How did apostolic leaders distinguish authentic spiritual guidance from personal impulse in Acts 15?",
                    provenance = DossierProvenanceType.OPEN_QUESTION
                )
            ),
            gameGeneratedFeedback = gameFeedback,
            gameScoreMetadata = scoreMetadata
        )
    }

    override fun validateDossier(dossier: InvestigationDossier): DossierValidationResult {
        val issues = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (dossier.schemaVersion.isNotBlank() && !dossier.schemaVersion.startsWith("1.")) {
            issues.add("Incompatible schema version '${dossier.schemaVersion}'. Truth Lens currently supports v1.x dossiers.")
        }

        if (dossier.originalClaimText.isBlank()) {
            issues.add("Dossier original claim text cannot be empty.")
        }
        if (dossier.provisionalConclusion == null) {
            warnings.add("Dossier contains no provisional conclusion; inquiry remains open.")
        } else if (!dossier.provisionalConclusion.isProvisional) {
            warnings.add("Conclusion was marked non-provisional; game conclusions must remain provisional inquiry hypotheses.")
        }

        if (dossier.evidenceToExamine.isEmpty()) {
            warnings.add("No evidentiary criteria specified.")
        }

        return DossierValidationResult(
            isValid = issues.isEmpty(),
            issues = issues,
            warnings = warnings
        )
    }

    override fun formatHumanReadableExport(dossier: InvestigationDossier): String {
        val sb = StringBuilder()
        sb.appendLine("================================================================================")
        sb.appendLine("TRUTH LENS™ — CANONICAL INVESTIGATION DOSSIER")
        sb.appendLine("================================================================================")
        sb.appendLine("1. DOSSIER METADATA & PROVENANCE")
        sb.appendLine("   - Title: ${dossier.effectiveTitle}")
        sb.appendLine("   - Dossier ID: ${dossier.id}")
        sb.appendLine("   - Workflow Status: [${dossier.status.label}] ${dossier.status.description}")
        sb.appendLine("   - Schema Version: ${dossier.schemaVersion}")
        sb.appendLine("   - Source Campaign: ${dossier.sourceCampaignId} (Level ${dossier.sourceLevelNumber}: ${dossier.sourceLevelTitle})")
        sb.appendLine("   - Status: ${if (dossier.isFromUnfinishedDraft) "Incomplete Draft" else "Completed Transfer Investigation"}")
        if (dossier.tags.isNotEmpty()) {
            sb.appendLine("   - Tags: ${dossier.tags.joinToString(", ")}")
        }
        if (!dossier.userNotes.isNullOrBlank()) {
            sb.appendLine("   - Personal Notes [Player Input - Unverified]: ${dossier.userNotes}")
        }
        if (dossier.revisionHistory.isNotEmpty()) {
            sb.appendLine("   - Audit Trail: ${dossier.revisionHistory.size} change record(s)")
        }
        sb.appendLine()

        sb.appendLine("2. ORIGINAL CLAIM")
        sb.appendLine("   “${dossier.originalClaimText}”")
        if (dossier.decomposedSubclaims.isNotEmpty()) {
            sb.appendLine("   Subclaims:")
            dossier.decomposedSubclaims.forEach { sb.appendLine("     • $it") }
        }
        sb.appendLine()

        sb.appendLine("3. DEFINITIONS REQUIRING CLARIFICATION")
        if (dossier.keyTermsToDefine.isEmpty()) {
            sb.appendLine("   [None supplied by player]")
        } else {
            dossier.keyTermsToDefine.forEach { term ->
                val def = if (term.definitionOrDistinction != null) " — ${term.definitionOrDistinction}" else ""
                sb.appendLine("   • [${term.provenance.label}] ${term.term}$def")
            }
        }
        sb.appendLine()

        sb.appendLine("4. EVIDENCE TO INVESTIGATE & SOURCE VERIFICATION")
        val effectiveLedger = dossier.effectiveEvidenceLedger
        if (effectiveLedger.isEmpty()) {
            sb.appendLine("   [None supplied by player]")
        } else {
            effectiveLedger.forEach { item ->
                val isVerified = item.verificationStatus == EvidenceVerificationStatus.VERIFIED
                val checkNotice = if (item.isUserReportedCheck) "User-Reported Check (TRUTH LENS does not certify external sources)" else "Unchecked by User"
                sb.appendLine("   • [${item.category.name} | ${item.verificationStatus.name} | Verified: $isVerified | $checkNotice]")
                sb.appendLine("     Description: ${item.description}")
                if (!item.sourceTitle.isNullOrBlank()) {
                    sb.appendLine("     Source: ${item.sourceTitle}${if (!item.passageOrPageLocation.isNullOrBlank()) " (${item.passageOrPageLocation})" else ""}")
                }
                if (!item.authorOrInstitution.isNullOrBlank()) sb.appendLine("     Author/Institution: ${item.authorOrInstitution}")
                if (!item.publisherOrInstitution.isNullOrBlank()) sb.appendLine("     Publisher/Sponsor: ${item.publisherOrInstitution}")
                if (!item.editionOrVersion.isNullOrBlank()) sb.appendLine("     Edition/Version: ${item.editionOrVersion}")
                if (!item.dateAccessedOrExamined.isNullOrBlank()) sb.appendLine("     Date Accessed: ${item.dateAccessedOrExamined}")
                if (item.bibliographicNotes.isNotBlank()) sb.appendLine("     Bibliographic Notes: ${item.bibliographicNotes}")
                sb.appendLine("     Classification: ${item.sourceClassification.label}")
                sb.appendLine("     Access Method: ${item.sourceAccessMethod.label}")
                sb.appendLine("     Content Check: ${item.quotationContentCheck.label}")
                if (!item.actualQuotationOrPassageExamined.isNullOrBlank()) {
                    sb.appendLine("     Examined Quotation: \"${item.actualQuotationOrPassageExamined}\"")
                }
                if (item.quotationDifferencesNotes.isNotBlank()) {
                    sb.appendLine("     Quotation Differences: ${item.quotationDifferencesNotes}")
                }
                sb.appendLine("     Context Check: ${item.contextCheck.label}")
                if (item.contextFindingsNotes.isNotBlank()) {
                    sb.appendLine("     Context Findings: ${item.contextFindingsNotes}")
                }
                sb.appendLine("     Relevance to Claim: ${item.claimRelevance.label}")
                if (item.relevanceExplanation.isNotBlank()) {
                    sb.appendLine("     Relevance Explanation: ${item.relevanceExplanation}")
                }
                if (!item.linkedSubclaimId.isNullOrBlank()) {
                    sb.appendLine("     Linked Subclaim ID: ${item.linkedSubclaimId}")
                }
            }
        }
        sb.appendLine()

        sb.appendLine("4B. SOURCE DISCREPANCIES")
        if (dossier.sourceDiscrepancies.isEmpty()) {
            sb.appendLine("   [No source discrepancies logged]")
        } else {
            dossier.sourceDiscrepancies.forEach { disc ->
                val statusStr = if (disc.isResolved) "RESOLVED" else "OPEN DISCREPANCY"
                sb.appendLine("   • [$statusStr] ${disc.sourceTitle}: ${disc.description}")
                if (disc.expected.isNotBlank()) sb.appendLine("     Expected / Claimed: ${disc.expected}")
                if (disc.actuallyObserved.isNotBlank()) sb.appendLine("     Actually Observed: ${disc.actuallyObserved}")
                if (disc.furtherExaminationNeeded.isNotBlank()) sb.appendLine("     Further Study Needed: ${disc.furtherExaminationNeeded}")
                if (disc.notes.isNotBlank()) sb.appendLine("     Notes: ${disc.notes}")
            }
        }
        sb.appendLine()

        val summary = dossier.evidenceReviewSummary
        sb.appendLine("4C. EVIDENCE REVIEW SUMMARY (NEUTRAL RESEARCH STATUS)")
        sb.appendLine("   Total Evidence Recorded: ${summary.totalEvidenceCount}")
        sb.appendLine("   Unexamined Source Details: ${summary.unexaminedDetailsCount}")
        sb.appendLine("   Wording / Content Checked: ${summary.contentCheckedCount}")
        sb.appendLine("   Context Examined: ${summary.contextExaminedCount}")
        sb.appendLine("   Unresolved Discrepancies: ${summary.unresolvedDiscrepanciesCount}")
        sb.appendLine("   Uncertain Relevance: ${summary.uncertainRelevanceCount}")
        sb.appendLine("   Classification Distribution: Supporting=${summary.supportingCount}, Challenging=${summary.challengingCount}, Contextual/Inconclusive=${summary.inconclusiveCount}")
        sb.appendLine("   Open Research Tasks: ${summary.openResearchTasksCount}")
        sb.appendLine("   Notice: This review summary is an objective inventory of user-recorded research actions. It is not an algorithmic assessment or credibility score.")
        sb.appendLine()

        sb.appendLine("5. RELEVANT CONTEXT & PASSAGES")
        if (dossier.contextualQuestions.isEmpty()) {
            sb.appendLine("   [None supplied by player]")
        } else {
            dossier.contextualQuestions.forEach { item ->
                sb.appendLine("   • [${item.provenance.label}] ${item.content}")
            }
        }
        sb.appendLine()

        sb.appendLine("6. IDENTIFIED ASSUMPTIONS")
        if (dossier.identifiedAssumptions.isEmpty()) {
            sb.appendLine("   [None supplied by player]")
        } else {
            dossier.identifiedAssumptions.forEach { item ->
                sb.appendLine("   • [${item.provenance.label}] ${item.content}")
            }
        }
        sb.appendLine()

        sb.appendLine("7. STRONGEST SUPPORTING ARGUMENT (STEELMAN)")
        if (dossier.strongestSupportingArgument == null) {
            sb.appendLine("   [None supplied by player]")
        } else {
            sb.appendLine("   [${dossier.strongestSupportingArgument.provenance.label}] ${dossier.strongestSupportingArgument.content}")
        }
        sb.appendLine()

        sb.appendLine("8. STRONGEST COUNTERARGUMENT (COUNTERCASE)")
        if (dossier.strongestCounterargument == null) {
            sb.appendLine("   [None supplied by player]")
        } else {
            sb.appendLine("   [${dossier.strongestCounterargument.provenance.label}] ${dossier.strongestCounterargument.content}")
        }
        sb.appendLine()

        sb.appendLine("9. PROVISIONAL CONCLUSION & UNCERTAINTY")
        if (dossier.provisionalConclusion == null) {
            sb.appendLine("   [No provisional conclusion supplied]")
        } else {
            val pc = dossier.provisionalConclusion
            sb.appendLine("   Verdict: ${pc.verdictText} (Provisional: ${pc.isProvisional})")
            if (pc.confidenceRating != null) {
                sb.appendLine("   Confidence Rating: ${pc.confidenceRating.label}")
            }
            if (pc.uncertaintyReason != null) {
                sb.appendLine("   Reason for Uncertainty: ${pc.uncertaintyReason.label} (${pc.uncertaintyReason.explanation})")
            }
        }
        sb.appendLine()

        sb.appendLine("10. NEXT INVESTIGATIVE STEPS")
        if (dossier.nextInvestigativeSteps.isEmpty()) {
            sb.appendLine("   [None supplied by player]")
        } else {
            dossier.nextInvestigativeSteps.forEach { item ->
                sb.appendLine("   • [${item.provenance.label}] ${item.content}")
            }
        }
        sb.appendLine()

        sb.appendLine("11. UNRESOLVED QUESTIONS")
        if (dossier.unresolvedQuestions.isEmpty()) {
            sb.appendLine("   [None recorded]")
        } else {
            dossier.unresolvedQuestions.forEach { item ->
                sb.appendLine("   • [${item.provenance.label}] ${item.content}")
            }
        }
        sb.appendLine()

        sb.appendLine("12. GAME SCORING & EVALUATION PROVENANCE")
        if (dossier.gameScoreMetadata != null) {
            sb.appendLine("   Game Score: ${dossier.gameScoreMetadata.scoreEarned}/${dossier.gameScoreMetadata.maxScore} (Mastered: ${dossier.gameScoreMetadata.isMastered})")
        }
        if (dossier.gameGeneratedFeedback != null) {
            val gf = dossier.gameGeneratedFeedback
            sb.appendLine("   Structural Completeness: ${gf.structuralCompleteness}")
            if (gf.observableIndicators.isNotEmpty()) {
                sb.appendLine("   Observed Discernment Markers:")
                gf.observableIndicators.forEach { sb.appendLine("     - $it") }
            }
            if (gf.calibrationMessage != null) {
                sb.appendLine("   Calibration Note: ${gf.calibrationMessage}")
            }
            sb.appendLine("   Evaluation Scope: ${gf.limitationsNotice}")
        }
        sb.appendLine()

        sb.appendLine("13. EDUCATIONAL AND THEOLOGICAL NOTICE")
        sb.appendLine("   ${dossier.educationalNotice}")
        sb.appendLine()

        sb.appendLine("14. PROVENANCE DISTINCTION")
        sb.appendLine("   All items flagged [Player Input] represent the user's unverified study reflections.")
        sb.appendLine("   Items flagged [Game Feedback] represent educational heuristic indicators.")
        sb.appendLine("   Items flagged [Verified Source] require direct documentary citation.")
        sb.appendLine()

        sb.appendLine("15. DEEP LENS™ HANDOFF READINESS")
        sb.appendLine("   This dossier is prepared in compliance with Deep Lens Schema v1.0.0.")
        sb.appendLine("   \"THE GOAL IS NOT TO ALWAYS HAVE AN ANSWER. THE GOAL IS TO KNOW HOW TO TEST ONE.\"")
        sb.appendLine()

        sb.appendLine("16. HERMENEUTICAL FRAMEWORKS & APPROACHES")
        if (dossier.hermeneuticalFrameworks.isEmpty()) {
            sb.appendLine("   [No specific interpretive frameworks recorded]")
        } else {
            dossier.hermeneuticalFrameworks.forEach { hf ->
                val sourceLabel = if (hf.isHistoricalSourceDocumented) "Source Documented: ${hf.historicalDevelopmentSource}" else "User-Supplied / Unverified Source"
                sb.appendLine("   • Framework: ${hf.effectiveName} ($sourceLabel)")
                if (hf.methodDescription.isNotBlank()) sb.appendLine("     Method: ${hf.methodDescription}")
                if (hf.interpretiveQuestion.isNotBlank()) sb.appendLine("     Question: ${hf.interpretiveQuestion}")
                if (hf.prioritizedEvidence.isNotBlank()) sb.appendLine("     Prioritized Evidence: ${hf.prioritizedEvidence}")
                if (hf.requiredAssumptions.isNotEmpty()) sb.appendLine("     Assumptions: ${hf.requiredAssumptions.joinToString("; ")}")
                if (hf.importantLimitations.isNotBlank()) sb.appendLine("     Limitations: ${hf.importantLimitations}")
                if (hf.unresolvedQuestions.isNotBlank()) sb.appendLine("     Unresolved: ${hf.unresolvedQuestions}")
            }
        }
        sb.appendLine()

        sb.appendLine("17. INTERPRETIVE OPERATIONS & METHOD IDENTIFICATION")
        if (dossier.interpretiveOperations.isEmpty()) {
            sb.appendLine("   [No structured interpretive operations recorded]")
        } else {
            dossier.interpretiveOperations.forEach { io ->
                sb.appendLine("   • Operation: ${io.operation.label} [${io.operation.stageCategory.label}]")
                if (io.userQuestionAnswered.isNotBlank()) sb.appendLine("     Question Answered: ${io.userQuestionAnswered}")
                if (io.userEvidenceRequired.isNotBlank()) sb.appendLine("     Evidence Required: ${io.userEvidenceRequired}")
                if (io.userWhatItCanEstablish.isNotBlank()) sb.appendLine("     Can Establish: ${io.userWhatItCanEstablish}")
                if (io.userWhatItCannotEstablish.isNotBlank()) sb.appendLine("     Cannot Establish Alone: ${io.userWhatItCannotEstablish}")
            }
        }
        sb.appendLine()

        sb.appendLine("18. MULTI-TRADITION INTERPRETATION COMPARISON MATRIX")
        if (dossier.interpretationComparisons.isEmpty()) {
            sb.appendLine("   [No detailed interpretation comparison records]")
        } else {
            dossier.interpretationComparisons.forEach { ic ->
                sb.appendLine("   === Interpretation: ${ic.title} ===")
                sb.appendLine("     Central Claim: ${ic.centralInterpretation.ifBlank { "NOT YET EXAMINED" }}")
                sb.appendLine("     Contextual Argument: ${ic.contextualArgument.ifBlank { "NOT YET EXAMINED" }}")
                if (ic.textualObservations.isNotEmpty()) {
                    sb.appendLine("     Textual Observations: ${ic.textualObservations.joinToString("; ")}")
                }
                if (ic.interpretiveMethods.isNotEmpty()) {
                    sb.appendLine("     Methods Used: ${ic.interpretiveMethods.joinToString(", ") { it.label }}")
                }
                if (ic.assumptions.isNotEmpty()) {
                    sb.appendLine("     Required Assumptions: ${ic.assumptions.joinToString("; ")}")
                }
                if (ic.supportingEvidence.isNotEmpty()) {
                    sb.appendLine("     Supporting Evidence: ${ic.supportingEvidence.joinToString("; ")}")
                }
                if (ic.challengingEvidence.isNotEmpty()) {
                    sb.appendLine("     Challenging Difficulties: ${ic.challengingEvidence.joinToString("; ")}")
                }
                if (ic.explanatoryScope.isNotBlank()) {
                    sb.appendLine("     Explanatory Scope: ${ic.explanatoryScope}")
                }
                if (ic.explanatoryLimitations.isNotBlank()) {
                    sb.appendLine("     Explanatory Limitations: ${ic.explanatoryLimitations}")
                }
                if (ic.remainingUncertainty.isNotBlank()) {
                    sb.appendLine("     Remaining Uncertainty: ${ic.remainingUncertainty}")
                }
                if (ic.fairSummarySteelman.isNotBlank()) {
                    sb.appendLine("     Steelman Fair Summary: ${ic.fairSummarySteelman}")
                }
                if (ic.historicalAttribution != null) {
                    val ha = ic.historicalAttribution
                    sb.appendLine("     Historical Tradition: ${ha.traditionCategory.label}")
                    sb.appendLine("     Attributed Interpreter: ${ha.attributedInterpreterOrCommunity.ifBlank { "Unspecified" }} (${ha.relevantWorkOrDocument.ifBlank { "Unspecified work" }})")
                    sb.appendLine("     Source Status: ${ha.sourceExaminationStatus.label}")
                    if (ha.isAttributionDisputed) sb.appendLine("     Disputed: Yes - ${ha.disputeNotes}")
                    sb.appendLine("     Caveat: ${ha.unverifiedAspects}")
                }
            }
        }
        sb.appendLine()

        sb.appendLine("19. CANONICAL & INTERTEXTUAL SYNTHESIS")
        val cs = dossier.canonicalSynthesis
        if (cs.passageWording.isNotBlank()) sb.appendLine("   Passage Wording: ${cs.passageWording}")
        if (cs.immediateLiteraryContext.isNotBlank()) sb.appendLine("   Literary Context: ${cs.immediateLiteraryContext}")
        if (cs.argumentOfBiblicalBook.isNotBlank()) sb.appendLine("   Book Argument: ${cs.argumentOfBiblicalBook}")
        if (cs.historicalCulturalSetting.isNotBlank()) sb.appendLine("   Historical Setting: ${cs.historicalCulturalSetting}")
        if (cs.genreAndLiteraryFeatures.isNotBlank()) sb.appendLine("   Genre Features: ${cs.genreAndLiteraryFeatures}")
        if (cs.intertextualConnections.isNotEmpty()) {
            sb.appendLine("   Intertextual Connections:")
            cs.intertextualConnections.forEach { ic ->
                val dep = if (ic.isLiteraryDependenceDemonstrated) "Dependence Demonstrated" else "Thematic Parallel (No Direct Dependence Proved)"
                sb.appendLine("     • ${ic.targetPassage} [${ic.connectionType.label}] ($dep): ${ic.relationshipExplanation}")
            }
        }
        if (cs.theologicalSynthesis.isNotBlank()) sb.appendLine("   Theological Synthesis: ${cs.theologicalSynthesis}")
        if (cs.contemporaryApplication.isNotBlank()) sb.appendLine("   Contemporary Application: ${cs.contemporaryApplication}")
        sb.appendLine("   Disclaimer: ${cs.limitationsNotice}")
        sb.appendLine()

        sb.appendLine("20. VISUAL ARGUMENT TREE STRUCTURE")
        val vat = dossier.visualArgumentTree
        sb.appendLine("   Tree Title: ${vat.treeTitle} (${vat.nodes.size} nodes)")
        vat.nodes.forEach { node ->
            val bridge = if (node.isBridgeDisputed) " [DISPUTED BRIDGE]" else ""
            val missing = if (node.isPremiseMissingEvidence) " [MISSING EVIDENCE]" else ""
            sb.appendLine("   • [${node.nodeType.label}]$bridge$missing: ${node.title} — ${node.text}")
        }
        sb.appendLine("   Validity Note: ${vat.logicalValidityNotice}")
        sb.appendLine()

        sb.appendLine("21. CROSS-INVESTIGATION KNOWLEDGE LINKS")
        if (dossier.crossInvestigationLinks.isEmpty()) {
            sb.appendLine("   [No linked investigations]")
        } else {
            dossier.crossInvestigationLinks.forEach { link ->
                sb.appendLine("   • Link to: \"${link.targetDossierTitle}\" (ID: ${link.targetDossierId}) [${link.relationshipType.label}]")
                if (link.explanation.isNotBlank()) sb.appendLine("     Reason: ${link.explanation}")
            }
        }
        sb.appendLine()

        sb.appendLine("22. COMPARATIVE EVIDENTIAL ASSESSMENT")
        if (dossier.comparativeAssessment == null) {
            sb.appendLine("   [No comparative assessment recorded]")
        } else {
            val ca = dossier.comparativeAssessment
            sb.appendLine("   Assessment: ${ca.selectedStatement.label}")
            sb.appendLine("   Comparing: \"${ca.interpretationAName}\" vs. \"${ca.interpretationBName}\"")
            if (ca.principalReason.isNotBlank()) sb.appendLine("   Principal Reason: ${ca.principalReason}")
            if (ca.mostImportantEvidence.isNotBlank()) sb.appendLine("   Key Evidence: ${ca.mostImportantEvidence}")
            if (ca.strongestUnresolvedObjection.isNotBlank()) sb.appendLine("   Strongest Objection: ${ca.strongestUnresolvedObjection}")
            if (ca.importantMethodologicalAssumptions.isNotBlank()) sb.appendLine("   Methodological Assumptions: ${ca.importantMethodologicalAssumptions}")
            sb.appendLine("   Degree of Uncertainty: ${ca.degreeOfUncertainty}")
            if (ca.whatCouldChangeComparison.isNotBlank()) sb.appendLine("   Potential Falsifying Evidence: ${ca.whatCouldChangeComparison}")
            sb.appendLine("   Safeguard: ${ca.antiPrestigeNotice}")
        }
        sb.appendLine()

        sb.appendLine("23. AI-ASSISTED PROPOSALS & REVIEW AUDIT")
        if (dossier.aiProposals.isEmpty()) {
            sb.appendLine("   [No AI-assisted proposals recorded]")
        } else {
            dossier.aiProposals.forEach { env ->
                val verSuffix = env.modelVersion?.let { " ($it)" } ?: ""
                sb.appendLine(
                    "   • [${env.capability.label}] Status: ${env.reviewState.label} | Provider: ${env.modelProvider} | " +
                        "Model: ${env.providerModelIdentifier}$verSuffix | Backend: ${env.backendVersion} | Prompt: ${env.promptVersion} | " +
                        "Schema: req v${env.requestSchemaVersion} / resp v${env.responseSchemaVersion}"
                )
                sb.appendLine("     Main Claim Proposal: ${env.proposal.mainClaim.statement} [${env.proposal.mainClaim.explicitVsImplied.label} | ${env.proposal.mainClaim.provenance.label}]")
                sb.appendLine("     Notice: ${env.proposal.epistemicBoundaryNotice}")
            }
        }
        sb.appendLine("================================================================================")
        return sb.toString()
    }

    override fun exportToJson(dossier: InvestigationDossier): String {
        val root = JSONObject()
        root.put("id", dossier.id)
        root.put("schemaVersion", dossier.schemaVersion)
        root.put("createdAtEpochMs", dossier.createdAtEpochMs)
        root.put("lastModifiedEpochMs", dossier.lastModifiedEpochMs)
        root.put("sourceCampaignId", dossier.sourceCampaignId)
        root.put("sourceLevelNumber", dossier.sourceLevelNumber)
        root.put("sourceLevelTitle", dossier.sourceLevelTitle)
        root.put("isFromUnfinishedDraft", dossier.isFromUnfinishedDraft)

        if (dossier.title != null) root.put("title", dossier.title)
        root.put("status", dossier.status.name)
        val tagsArr = JSONArray()
        dossier.tags.forEach { tagsArr.put(it) }
        root.put("tags", tagsArr)
        if (dossier.userNotes != null) root.put("userNotes", dossier.userNotes)

        val histArr = JSONArray()
        dossier.revisionHistory.forEach { h ->
            val hObj = JSONObject()
            hObj.put("id", h.id)
            hObj.put("dossierId", h.dossierId)
            hObj.put("timestampEpochMs", h.timestampEpochMs)
            hObj.put("fieldChanged", h.fieldChanged)
            if (h.previousValue != null) hObj.put("previousValue", h.previousValue)
            if (h.newValue != null) hObj.put("newValue", h.newValue)
            hObj.put("changeOrigin", h.changeOrigin)
            histArr.put(hObj)
        }
        root.put("revisionHistory", histArr)

        root.put("originalClaimText", dossier.originalClaimText)

        val subclaimsArr = JSONArray()
        dossier.decomposedSubclaims.forEach { subclaimsArr.put(it) }
        root.put("decomposedSubclaims", subclaimsArr)

        val termsArr = JSONArray()
        dossier.keyTermsToDefine.forEach { term ->
            val tObj = JSONObject()
            tObj.put("term", term.term)
            if (term.definitionOrDistinction != null) tObj.put("definition", term.definitionOrDistinction)
            tObj.put("provenance", term.provenance.name)
            termsArr.put(tObj)
        }
        root.put("keyTermsToDefine", termsArr)

        val evidenceArr = JSONArray()
        dossier.evidenceToExamine.forEach { ev ->
            val eObj = JSONObject()
            eObj.put("content", ev.content)
            eObj.put("provenance", ev.provenance.name)
            eObj.put("isVerified", ev.isVerified)
            evidenceArr.put(eObj)
        }
        root.put("evidenceToExamine", evidenceArr)

        val contextArr = JSONArray()
        dossier.contextualQuestions.forEach { ctx ->
            val cObj = JSONObject()
            cObj.put("content", ctx.content)
            cObj.put("provenance", ctx.provenance.name)
            contextArr.put(cObj)
        }
        root.put("contextualQuestions", contextArr)

        val assumptionsArr = JSONArray()
        dossier.identifiedAssumptions.forEach { ass ->
            val aObj = JSONObject()
            aObj.put("content", ass.content)
            aObj.put("provenance", ass.provenance.name)
            assumptionsArr.put(aObj)
        }
        root.put("identifiedAssumptions", assumptionsArr)

        if (dossier.strongestSupportingArgument != null) {
            val sObj = JSONObject()
            sObj.put("content", dossier.strongestSupportingArgument.content)
            sObj.put("provenance", dossier.strongestSupportingArgument.provenance.name)
            root.put("strongestSupportingArgument", sObj)
        }

        if (dossier.strongestCounterargument != null) {
            val cObj = JSONObject()
            cObj.put("content", dossier.strongestCounterargument.content)
            cObj.put("provenance", dossier.strongestCounterargument.provenance.name)
            root.put("strongestCounterargument", cObj)
        }

        if (dossier.provisionalConclusion != null) {
            val pc = dossier.provisionalConclusion
            val pcObj = JSONObject()
            pcObj.put("verdictText", pc.verdictText)
            pcObj.put("isProvisional", pc.isProvisional)
            if (pc.confidenceRating != null) pcObj.put("confidenceRating", pc.confidenceRating.name)
            if (pc.uncertaintyReason != null) pcObj.put("uncertaintyReason", pc.uncertaintyReason.name)
            pcObj.put("provenance", pc.provenance.name)
            root.put("provisionalConclusion", pcObj)
        }

        val nextStepsArr = JSONArray()
        dossier.nextInvestigativeSteps.forEach { step ->
            val nsObj = JSONObject()
            nsObj.put("content", step.content)
            nsObj.put("provenance", step.provenance.name)
            nextStepsArr.put(nsObj)
        }
        root.put("nextInvestigativeSteps", nextStepsArr)

        val unresArr = JSONArray()
        dossier.unresolvedQuestions.forEach { q ->
            val qObj = JSONObject()
            qObj.put("content", q.content)
            qObj.put("provenance", q.provenance.name)
            unresArr.put(qObj)
        }
        root.put("unresolvedQuestions", unresArr)

        if (dossier.gameScoreMetadata != null) {
            val smObj = JSONObject()
            smObj.put("scoreEarned", dossier.gameScoreMetadata.scoreEarned)
            smObj.put("isMastered", dossier.gameScoreMetadata.isMastered)
            smObj.put("maxScore", dossier.gameScoreMetadata.maxScore)
            root.put("gameScoreMetadata", smObj)
        }

        if (dossier.gameGeneratedFeedback != null) {
            val gfObj = JSONObject()
            val gf = dossier.gameGeneratedFeedback
            gfObj.put("structuralCompleteness", gf.structuralCompleteness)
            val indArr = JSONArray()
            gf.observableIndicators.forEach { indArr.put(it) }
            gfObj.put("observableIndicators", indArr)
            if (gf.calibrationMessage != null) gfObj.put("calibrationMessage", gf.calibrationMessage)
            gfObj.put("limitationsNotice", gf.limitationsNotice)
            root.put("gameGeneratedFeedback", gfObj)
        }

        if (dossier.workingClaimText != null) {
            root.put("workingClaimText", dossier.workingClaimText)
        }

        // Phase 8 & 14: Rich Subclaims
        if (dossier.richSubclaims.isNotEmpty()) {
            val arr = JSONArray()
            dossier.richSubclaims.forEach { sc ->
                val obj = JSONObject()
                obj.put("id", sc.id)
                obj.put("wording", sc.wording)
                obj.put("whyItMatters", sc.whyItMatters)
                obj.put("classification", sc.classification.name)
                obj.put("evidenceNeeded", sc.evidenceNeeded)
                obj.put("openQuestions", sc.openQuestions)
                obj.put("provenance", sc.provenance.name)
                obj.put("isAiAssistedOrigin", sc.isAiAssistedOrigin)
                obj.put("isUserReviewed", sc.isUserReviewed)
                if (sc.aiModelIdentifier != null) obj.put("aiModelIdentifier", sc.aiModelIdentifier)
                arr.put(obj)
            }
            root.put("richSubclaims", arr)
        }

        // Phase 8 & 14: Rich Defined Terms
        if (dossier.richDefinedTerms.isNotEmpty()) {
            val arr = JSONArray()
            dossier.richDefinedTerms.forEach { dt ->
                val obj = JSONObject()
                obj.put("id", dt.id)
                obj.put("term", dt.term)
                obj.put("proposedMeaning", dt.proposedMeaning)
                val altArr = JSONArray()
                dt.alternativeMeanings.forEach { altArr.put(it) }
                obj.put("alternativeMeanings", altArr)
                obj.put("whyDistinctionMatters", dt.whyDistinctionMatters)
                obj.put("sourceOrProvenance", dt.sourceOrProvenance)
                obj.put("isUnresolved", dt.isUnresolved)
                obj.put("provenance", dt.provenance.name)
                obj.put("isAiAssistedOrigin", dt.isAiAssistedOrigin)
                arr.put(obj)
            }
            root.put("richDefinedTerms", arr)
        }

        // Phase 8 & 9: Evidence Ledger
        if (dossier.evidenceLedger.isNotEmpty()) {
            val arr = JSONArray()
            dossier.evidenceLedger.forEach { el ->
                val obj = JSONObject()
                obj.put("id", el.id)
                obj.put("description", el.description)
                obj.put("propositionRelatesTo", el.propositionRelatesTo)
                obj.put("category", el.category.name)
                if (el.sourceTitle != null) obj.put("sourceTitle", el.sourceTitle)
                if (el.authorOrInstitution != null) obj.put("authorOrInstitution", el.authorOrInstitution)
                if (el.publicationOrCompositionDate != null) obj.put("publicationOrCompositionDate", el.publicationOrCompositionDate)
                if (el.passageOrPageLocation != null) obj.put("passageOrPageLocation", el.passageOrPageLocation)
                obj.put("sourceType", el.sourceType)
                obj.put("verificationStatus", el.verificationStatus.name)
                obj.put("userInterpretation", el.userInterpretation)
                obj.put("limitationsOrQuestions", el.limitationsOrQuestions)
                obj.put("explanatoryNote", el.explanatoryNote)
                obj.put("provenance", el.provenance.name)

                // Phase 9: Verification Dimensions
                if (el.publisherOrInstitution != null) obj.put("publisherOrInstitution", el.publisherOrInstitution)
                if (el.editionOrVersion != null) obj.put("editionOrVersion", el.editionOrVersion)
                if (el.dateAccessedOrExamined != null) obj.put("dateAccessedOrExamined", el.dateAccessedOrExamined)
                obj.put("bibliographicNotes", el.bibliographicNotes)
                obj.put("sourceClassification", el.sourceClassification.name)
                obj.put("sourceAccessMethod", el.sourceAccessMethod.name)
                obj.put("quotationContentCheck", el.quotationContentCheck.name)
                if (el.actualQuotationOrPassageExamined != null) obj.put("actualQuotationOrPassageExamined", el.actualQuotationOrPassageExamined)
                if (el.quotationLocation != null) obj.put("quotationLocation", el.quotationLocation)
                obj.put("quotationDifferencesNotes", el.quotationDifferencesNotes)
                obj.put("contextCheck", el.contextCheck.name)
                obj.put("contextFindingsNotes", el.contextFindingsNotes)
                obj.put("claimRelevance", el.claimRelevance.name)
                obj.put("relevanceExplanation", el.relevanceExplanation)
                obj.put("isUserReportedCheck", el.isUserReportedCheck)
                if (el.linkedSubclaimId != null) obj.put("linkedSubclaimId", el.linkedSubclaimId)

                arr.put(obj)
            }
            root.put("evidenceLedger", arr)
        }

        // Phase 9: Source Discrepancies
        if (dossier.sourceDiscrepancies.isNotEmpty()) {
            val arr = JSONArray()
            dossier.sourceDiscrepancies.forEach { disc ->
                val obj = JSONObject()
                obj.put("id", disc.id)
                if (disc.evidenceId != null) obj.put("evidenceId", disc.evidenceId)
                obj.put("sourceTitle", disc.sourceTitle)
                obj.put("description", disc.description)
                obj.put("expected", disc.expected)
                obj.put("actuallyObserved", disc.actuallyObserved)
                obj.put("isResolved", disc.isResolved)
                obj.put("furtherExaminationNeeded", disc.furtherExaminationNeeded)
                obj.put("userInterpretation", disc.userInterpretation)
                obj.put("notes", disc.notes)
                obj.put("timestampEpochMs", disc.timestampEpochMs)
                arr.put(obj)
            }
            root.put("sourceDiscrepancies", arr)
        }

        // Phase 8 & 9: Scripture Contexts
        if (dossier.scriptureContexts.isNotEmpty()) {
            val arr = JSONArray()
            dossier.scriptureContexts.forEach { sc ->
                val obj = JSONObject()
                obj.put("id", sc.id)
                obj.put("book", sc.book)
                obj.put("chapterAndVerse", sc.chapterAndVerse)
                if (sc.translation != null) obj.put("translation", sc.translation)
                obj.put("immediateLiteraryContext", sc.immediateLiteraryContext)
                obj.put("widerBookContext", sc.widerBookContext)
                obj.put("historicalCulturalContext", sc.historicalCulturalContext)
                obj.put("canonicalConnections", sc.canonicalConnections)
                obj.put("interpretationsConsidered", sc.interpretationsConsidered)
                obj.put("questionsRequiringStudy", sc.questionsRequiringStudy)
                obj.put("isTextVerified", sc.isTextVerified)

                // Phase 9: Scripture Integrity & Application
                if (sc.exactWordingExamined != null) obj.put("exactWordingExamined", sc.exactWordingExamined)
                obj.put("isWordingExaminedByUser", sc.isWordingExaminedByUser)
                obj.put("applicationTextWarning", sc.applicationTextWarning)
                obj.put("proposedCanonicalConnection", sc.proposedCanonicalConnection)
                obj.put("applicationToClaim", sc.applicationToClaim)

                arr.put(obj)
            }
            root.put("scriptureContexts", arr)
        }

        // Phase 8: Argument Map
        val amObj = JSONObject()
        val pArr = JSONArray()
        dossier.argumentMap.premises.forEach { p ->
            val pObj = JSONObject()
            pObj.put("id", p.id)
            pObj.put("statement", p.statement)
            pObj.put("isBridgeAssumption", p.isBridgeAssumption)
            pObj.put("supportingReason", p.supportingReason)
            pArr.put(pObj)
        }
        amObj.put("premises", pArr)
        val icArr = JSONArray()
        dossier.argumentMap.intermediateConclusions.forEach { icArr.put(it) }
        amObj.put("intermediateConclusions", icArr)
        amObj.put("mainConclusion", dossier.argumentMap.mainConclusion)
        val lgArr = JSONArray()
        dossier.argumentMap.potentialLogicalGaps.forEach { lgArr.put(it) }
        amObj.put("potentialLogicalGaps", lgArr)
        val aeArr = JSONArray()
        dossier.argumentMap.alternativeExplanations.forEach { aeArr.put(it) }
        amObj.put("alternativeExplanations", aeArr)
        root.put("argumentMap", amObj)

        // Phase 8: Steelman
        val stObj = JSONObject()
        stObj.put("mainArgument", dossier.steelmanDetails.mainArgument)
        stObj.put("strongestEvidence", dossier.steelmanDetails.strongestEvidence)
        stObj.put("keyAssumptions", dossier.steelmanDetails.keyAssumptions)
        stObj.put("scopeAndQualifications", dossier.steelmanDetails.scopeAndQualifications)
        stObj.put("defenderConsiderations", dossier.steelmanDetails.defenderConsiderations)
        root.put("steelmanDetails", stObj)

        // Phase 8: Countercase
        val ccObj = JSONObject()
        ccObj.put("centralObjection", dossier.countercaseDetails.centralObjection)
        ccObj.put("challengingEvidence", dossier.countercaseDetails.challengingEvidence)
        ccObj.put("alternativeInterpretations", dossier.countercaseDetails.alternativeInterpretations)
        ccObj.put("missingPremises", dossier.countercaseDetails.missingPremises)
        ccObj.put("limitationsOfObjection", dossier.countercaseDetails.limitationsOfObjection)
        ccObj.put("questionsNeedingResolution", dossier.countercaseDetails.questionsNeedingResolution)
        root.put("countercaseDetails", ccObj)

        // Phase 8: Competing Interpretations
        if (dossier.competingInterpretationsList.isNotEmpty()) {
            val arr = JSONArray()
            dossier.competingInterpretationsList.forEach { ci ->
                val obj = JSONObject()
                obj.put("id", ci.id)
                obj.put("title", ci.title)
                obj.put("assertion", ci.assertion)
                obj.put("reliedEvidence", ci.reliedEvidence)
                obj.put("requiredAssumptions", ci.requiredAssumptions)
                obj.put("strongestConsideration", ci.strongestConsideration)
                obj.put("principalDifficulty", ci.principalDifficulty)
                obj.put("distinguishingEvidence", ci.distinguishingEvidence)
                arr.put(obj)
            }
            root.put("competingInterpretationsList", arr)
        }

        // Phase 8: Evidential Assessment
        if (dossier.evidentialAssessment != null) {
            val ea = dossier.evidentialAssessment
            val eaObj = JSONObject()
            eaObj.put("category", ea.category.name)
            eaObj.put("centralReason", ea.centralReason)
            eaObj.put("keySupportingEvidence", ea.keySupportingEvidence)
            eaObj.put("strongestCounterevidence", ea.strongestCounterevidence)
            eaObj.put("remainingUncertainty", ea.remainingUncertainty)
            eaObj.put("limitations", ea.limitations)
            eaObj.put("whatCouldChangeAssessment", ea.whatCouldChangeAssessment)
            eaObj.put("isProvisional", ea.isProvisional)
            root.put("evidentialAssessment", eaObj)
        }

        // Phase 8 & 9: Follow Up Steps
        if (dossier.followUpSteps.isNotEmpty()) {
            val arr = JSONArray()
            dossier.followUpSteps.forEach { fs ->
                val obj = JSONObject()
                obj.put("id", fs.id)
                obj.put("description", fs.description)
                obj.put("isCompleted", fs.isCompleted)
                obj.put("notes", fs.notes)
                if (fs.linkedEvidenceId != null) obj.put("linkedEvidenceId", fs.linkedEvidenceId)
                if (fs.linkedSubclaimId != null) obj.put("linkedSubclaimId", fs.linkedSubclaimId)
                if (fs.linkedDiscrepancyId != null) obj.put("linkedDiscrepancyId", fs.linkedDiscrepancyId)
                arr.put(obj)
            }
            root.put("followUpSteps", arr)
        }

        // Phase 8: Teach It Back
        val tbObj = JSONObject()
        tbObj.put("claimAssertionSummary", dossier.teachItBack.claimAssertionSummary)
        tbObj.put("evidenceEstablishedSummary", dossier.teachItBack.evidenceEstablishedSummary)
        tbObj.put("keyAssumptionsSummary", dossier.teachItBack.keyAssumptionsSummary)
        tbObj.put("strongestCounterargumentSummary", dossier.teachItBack.strongestCounterargumentSummary)
        tbObj.put("remainingUncertaintySummary", dossier.teachItBack.remainingUncertaintySummary)
        tbObj.put("changeConditionSummary", dossier.teachItBack.changeConditionSummary)
        tbObj.put("selfChecklistFairRepresentation", dossier.teachItBack.selfChecklistFairRepresentation)
        tbObj.put("selfChecklistDistinguishedTextFromOpinion", dossier.teachItBack.selfChecklistDistinguishedTextFromOpinion)
        tbObj.put("selfChecklistAddressedStrongestCountercase", dossier.teachItBack.selfChecklistAddressedStrongestCountercase)
        tbObj.put("selfChecklistPreservedOpenQuestions", dossier.teachItBack.selfChecklistPreservedOpenQuestions)
        root.put("teachItBack", tbObj)

        // Phase 11: Hermeneutical Frameworks
        if (dossier.hermeneuticalFrameworks.isNotEmpty()) {
            val arr = JSONArray()
            dossier.hermeneuticalFrameworks.forEach { hf ->
                val obj = JSONObject()
                obj.put("id", hf.id)
                obj.put("frameworkType", hf.frameworkType.name)
                if (hf.customFrameworkName != null) obj.put("customFrameworkName", hf.customFrameworkName)
                obj.put("methodDescription", hf.methodDescription)
                obj.put("interpretiveQuestion", hf.interpretiveQuestion)
                obj.put("prioritizedEvidence", hf.prioritizedEvidence)
                val aArr = JSONArray()
                hf.requiredAssumptions.forEach { aArr.put(it) }
                obj.put("requiredAssumptions", aArr)
                obj.put("importantLimitations", hf.importantLimitations)
                obj.put("alternativeApproaches", hf.alternativeApproaches)
                val sArr = JSONArray()
                hf.relevantSourceIds.forEach { sArr.put(it) }
                obj.put("relevantSourceIds", sArr)
                obj.put("unresolvedQuestions", hf.unresolvedQuestions)
                if (hf.historicalDevelopmentSource != null) obj.put("historicalDevelopmentSource", hf.historicalDevelopmentSource)
                obj.put("isHistoricalAttributionVerified", hf.isHistoricalAttributionVerified)
                arr.put(obj)
            }
            root.put("hermeneuticalFrameworks", arr)
        }

        // Phase 11: Interpretive Operations
        if (dossier.interpretiveOperations.isNotEmpty()) {
            val arr = JSONArray()
            dossier.interpretiveOperations.forEach { io ->
                val obj = JSONObject()
                obj.put("id", io.id)
                obj.put("operation", io.operation.name)
                obj.put("userQuestionAnswered", io.userQuestionAnswered)
                obj.put("userEvidenceRequired", io.userEvidenceRequired)
                obj.put("userWhatItCanEstablish", io.userWhatItCanEstablish)
                obj.put("userWhatItCannotEstablish", io.userWhatItCannotEstablish)
                arr.put(obj)
            }
            root.put("interpretiveOperations", arr)
        }

        // Phase 11: Interpretation Comparisons Matrix
        if (dossier.interpretationComparisons.isNotEmpty()) {
            val arr = JSONArray()
            dossier.interpretationComparisons.forEach { ic ->
                val obj = JSONObject()
                obj.put("id", ic.id)
                obj.put("title", ic.title)
                obj.put("centralInterpretation", ic.centralInterpretation)
                val toArr = JSONArray()
                ic.textualObservations.forEach { toArr.put(it) }
                obj.put("textualObservations", toArr)
                obj.put("contextualArgument", ic.contextualArgument)
                val mArr = JSONArray()
                ic.interpretiveMethods.forEach { mArr.put(it.name) }
                obj.put("interpretiveMethods", mArr)
                val assArr = JSONArray()
                ic.assumptions.forEach { assArr.put(it) }
                obj.put("assumptions", assArr)
                val seArr = JSONArray()
                ic.supportingEvidence.forEach { seArr.put(it) }
                obj.put("supportingEvidence", seArr)
                val ceArr = JSONArray()
                ic.challengingEvidence.forEach { ceArr.put(it) }
                obj.put("challengingEvidence", ceArr)
                obj.put("explanatoryScope", ic.explanatoryScope)
                obj.put("explanatoryLimitations", ic.explanatoryLimitations)
                obj.put("alternativeExplanations", ic.alternativeExplanations)
                obj.put("sourceProvenance", ic.sourceProvenance)
                obj.put("remainingUncertainty", ic.remainingUncertainty)
                obj.put("fairSummarySteelman", ic.fairSummarySteelman)
                obj.put("defenderStrongestEvidence", ic.defenderStrongestEvidence)
                obj.put("defenderJustifiedAssumptions", ic.defenderJustifiedAssumptions)
                obj.put("strongestObjectionToAddress", ic.strongestObjectionToAddress)
                obj.put("unfairRepresentationCaveat", ic.unfairRepresentationCaveat)
                if (ic.historicalAttribution != null) {
                    val ha = ic.historicalAttribution
                    val haObj = JSONObject()
                    haObj.put("traditionCategory", ha.traditionCategory.name)
                    haObj.put("attributedInterpreterOrCommunity", ha.attributedInterpreterOrCommunity)
                    haObj.put("relevantWorkOrDocument", ha.relevantWorkOrDocument)
                    if (ha.dateOrPeriod != null) haObj.put("dateOrPeriod", ha.dateOrPeriod)
                    haObj.put("exactInterpretiveClaim", ha.exactInterpretiveClaim)
                    haObj.put("supportingCitation", ha.supportingCitation)
                    haObj.put("sourceExaminationStatus", ha.sourceExaminationStatus.name)
                    haObj.put("isAttributionDisputed", ha.isAttributionDisputed)
                    haObj.put("disputeNotes", ha.disputeNotes)
                    haObj.put("knownQualificationsOrInternalDiversity", ha.knownQualificationsOrInternalDiversity)
                    haObj.put("unverifiedAspects", ha.unverifiedAspects)
                    obj.put("historicalAttribution", haObj)
                }
                arr.put(obj)
            }
            root.put("interpretationComparisons", arr)
        }

        // Phase 11: Canonical Synthesis
        val csObj = JSONObject()
        csObj.put("passageWording", dossier.canonicalSynthesis.passageWording)
        csObj.put("immediateLiteraryContext", dossier.canonicalSynthesis.immediateLiteraryContext)
        csObj.put("argumentOfBiblicalBook", dossier.canonicalSynthesis.argumentOfBiblicalBook)
        csObj.put("historicalCulturalSetting", dossier.canonicalSynthesis.historicalCulturalSetting)
        csObj.put("genreAndLiteraryFeatures", dossier.canonicalSynthesis.genreAndLiteraryFeatures)
        val intertextualArr = JSONArray()
        dossier.canonicalSynthesis.intertextualConnections.forEach { conn ->
            val o = JSONObject()
            o.put("id", conn.id)
            o.put("sourcePassage", conn.sourcePassage)
            o.put("targetPassage", conn.targetPassage)
            o.put("connectionType", conn.connectionType.name)
            o.put("relationshipExplanation", conn.relationshipExplanation)
            o.put("isLiteraryDependenceDemonstrated", conn.isLiteraryDependenceDemonstrated)
            o.put("examinationStatus", conn.examinationStatus)
            intertextualArr.put(o)
        }
        csObj.put("intertextualConnections", intertextualArr)
        csObj.put("theologicalSynthesis", dossier.canonicalSynthesis.theologicalSynthesis)
        csObj.put("contemporaryApplication", dossier.canonicalSynthesis.contemporaryApplication)
        csObj.put("limitationsNotice", dossier.canonicalSynthesis.limitationsNotice)
        root.put("canonicalSynthesis", csObj)

        // Phase 11: Visual Argument Tree
        val vatObj = JSONObject()
        if (dossier.visualArgumentTree.interpretationId != null) vatObj.put("interpretationId", dossier.visualArgumentTree.interpretationId)
        vatObj.put("treeTitle", dossier.visualArgumentTree.treeTitle)
        vatObj.put("logicalValidityNotice", dossier.visualArgumentTree.logicalValidityNotice)
        val vatNodesArr = JSONArray()
        dossier.visualArgumentTree.nodes.forEach { node ->
            val no = JSONObject()
            no.put("id", node.id)
            no.put("nodeType", node.nodeType.name)
            no.put("title", node.title)
            no.put("text", node.text)
            val pArr = JSONArray()
            node.parentNodeIds.forEach { pArr.put(it) }
            no.put("parentNodeIds", pArr)
            no.put("isBridgeDisputed", node.isBridgeDisputed)
            no.put("isPremiseMissingEvidence", node.isPremiseMissingEvidence)
            no.put("explanatoryNote", node.explanatoryNote)
            vatNodesArr.put(no)
        }
        vatObj.put("nodes", vatNodesArr)
        root.put("visualArgumentTree", vatObj)

        // Phase 11: Cross-Investigation Knowledge Links
        if (dossier.crossInvestigationLinks.isNotEmpty()) {
            val arr = JSONArray()
            dossier.crossInvestigationLinks.forEach { link ->
                val obj = JSONObject()
                obj.put("id", link.id)
                obj.put("targetDossierId", link.targetDossierId)
                obj.put("targetDossierTitle", link.targetDossierTitle)
                obj.put("relationshipType", link.relationshipType.name)
                obj.put("explanation", link.explanation)
                obj.put("createdTimestampEpochMs", link.createdTimestampEpochMs)
                arr.put(obj)
            }
            root.put("crossInvestigationLinks", arr)
        }

        // Phase 11: Comparative Assessment
        if (dossier.comparativeAssessment != null) {
            val ca = dossier.comparativeAssessment
            val caObj = JSONObject()
            caObj.put("selectedStatement", ca.selectedStatement.name)
            caObj.put("interpretationAName", ca.interpretationAName)
            caObj.put("interpretationBName", ca.interpretationBName)
            caObj.put("principalReason", ca.principalReason)
            caObj.put("mostImportantEvidence", ca.mostImportantEvidence)
            caObj.put("strongestUnresolvedObjection", ca.strongestUnresolvedObjection)
            caObj.put("importantMethodologicalAssumptions", ca.importantMethodologicalAssumptions)
            caObj.put("degreeOfUncertainty", ca.degreeOfUncertainty)
            caObj.put("whatCouldChangeComparison", ca.whatCouldChangeComparison)
            caObj.put("antiPrestigeNotice", ca.antiPrestigeNotice)
            root.put("comparativeAssessment", caObj)
        }

        // Phase 14: AI-Assisted Proposals
        if (dossier.aiProposals.isNotEmpty()) {
            val arr = JSONArray()
            dossier.aiProposals.forEach { env ->
                arr.put(AiProposalJsonSerializer.envelopeToJson(env))
            }
            root.put("aiProposals", arr)
        }

        root.put("educationalNotice", dossier.educationalNotice)

        return root.toString(2)
    }

    override fun importFromJson(jsonString: String): InvestigationDossier? {
        return when (val res = importFromJsonDetailed(jsonString)) {
            is DossierJsonParseResult.Success -> res.dossier
            is DossierJsonParseResult.Failure -> null
        }
    }

    override fun importFromJsonDetailed(jsonString: String): DossierJsonParseResult {
        if (jsonString.isBlank()) {
            return DossierJsonParseResult.Failure(
                userMessage = "The imported dossier content is empty.",
                errorCode = DossierParseErrorCode.EMPTY_INPUT
            )
        }
        if (jsonString.length > 5_000_000) {
            return DossierJsonParseResult.Failure(
                userMessage = "The dossier file exceeds the maximum allowed size (5 MB).",
                errorCode = DossierParseErrorCode.TOO_LARGE
            )
        }
        return try {
            val root = try {
                JSONObject(jsonString)
            } catch (_: Exception) {
                return DossierJsonParseResult.Failure(
                    userMessage = "The file does not contain valid JSON syntax.",
                    errorCode = DossierParseErrorCode.MALFORMED_JSON
                )
            }

            val id = root.optString("id", "").ifBlank { UUID.randomUUID().toString() }
            val schema = root.optString("schemaVersion", "1.0.0")
            if (schema.isNotBlank() && !schema.startsWith("1.")) {
                return DossierJsonParseResult.Failure(
                    userMessage = "Unsupported dossier schema version '$schema'. This version supports v1.x dossiers.",
                    errorCode = DossierParseErrorCode.UNSUPPORTED_SCHEMA
                )
            }
            val createdAt = root.optLong("createdAtEpochMs", System.currentTimeMillis())
            val modifiedAt = root.optLong("lastModifiedEpochMs", System.currentTimeMillis())
            val campaign = root.optString("sourceCampaignId", "learn_to_see")
            val levelNum = root.optInt("sourceLevelNumber", 12)
            val levelTitle = root.optString("sourceLevelTitle", "The Transfer Test")
            val isDraft = root.optBoolean("isFromUnfinishedDraft", false)

            val title = root.optNullableString("title")
            val statusStr = root.optString("status", InvestigationStatus.ASSESSMENT_PROVISIONAL.name)
            val status = runCatching { InvestigationStatus.valueOf(statusStr) }.getOrDefault(InvestigationStatus.ASSESSMENT_PROVISIONAL)
            val tags = mutableListOf<String>()
            val tagsArr = root.optJSONArray("tags")
            if (tagsArr != null) {
                for (i in 0 until tagsArr.length()) {
                    tags.add(tagsArr.getString(i))
                }
            }
            val userNotes = root.optNullableString("userNotes")

            val history = mutableListOf<DossierHistoryEntry>()
            val histArr = root.optJSONArray("revisionHistory")
            if (histArr != null) {
                for (i in 0 until histArr.length()) {
                    val hObj = histArr.getJSONObject(i)
                    history.add(
                        DossierHistoryEntry(
                            id = hObj.optString("id", UUID.randomUUID().toString()),
                            dossierId = hObj.optString("dossierId", id),
                            timestampEpochMs = hObj.optLong("timestampEpochMs", System.currentTimeMillis()),
                            fieldChanged = hObj.optString("fieldChanged", "UNKNOWN"),
                            previousValue = hObj.optNullableString("previousValue"),
                            newValue = hObj.optNullableString("newValue"),
                            changeOrigin = hObj.optString("changeOrigin", "PLAYER_EDIT")
                        )
                    )
                }
            }

            if (!root.has("originalClaimText") || root.isNull("originalClaimText")) {
                return DossierJsonParseResult.Failure(
                    userMessage = "Missing required field 'originalClaimText' in dossier JSON.",
                    errorCode = DossierParseErrorCode.MISSING_REQUIRED_FIELD
                )
            }
            val claim = root.getString("originalClaimText")
            if (claim.isBlank()) {
                return DossierJsonParseResult.Failure(
                    userMessage = "Required field 'originalClaimText' cannot be blank.",
                    errorCode = DossierParseErrorCode.MISSING_REQUIRED_FIELD
                )
            }

            val subclaims = mutableListOf<String>()
            val subclaimsArr = root.optJSONArray("decomposedSubclaims")
            if (subclaimsArr != null) {
                for (i in 0 until subclaimsArr.length()) {
                    subclaims.add(subclaimsArr.getString(i))
                }
            }

            val terms = mutableListOf<DossierTermItem>()
            val termsArr = root.optJSONArray("keyTermsToDefine")
            if (termsArr != null) {
                for (i in 0 until termsArr.length()) {
                    val tObj = termsArr.getJSONObject(i)
                    terms.add(
                        DossierTermItem(
                            term = tObj.getString("term"),
                            definitionOrDistinction = tObj.optNullableString("definition"),
                            provenance = parseProvenance(tObj.optString("provenance"))
                        )
                    )
                }
            }

            val evidence = mutableListOf<DossierEntryItem>()
            val evArr = root.optJSONArray("evidenceToExamine")
            if (evArr != null) {
                for (i in 0 until evArr.length()) {
                    val eObj = evArr.getJSONObject(i)
                    evidence.add(
                        DossierEntryItem(
                            content = eObj.getString("content"),
                            provenance = parseProvenance(eObj.optString("provenance")),
                            isVerified = eObj.optBoolean("isVerified", false)
                        )
                    )
                }
            }

            val context = mutableListOf<DossierEntryItem>()
            val ctxArr = root.optJSONArray("contextualQuestions")
            if (ctxArr != null) {
                for (i in 0 until ctxArr.length()) {
                    val cObj = ctxArr.getJSONObject(i)
                    context.add(
                        DossierEntryItem(
                            content = cObj.getString("content"),
                            provenance = parseProvenance(cObj.optString("provenance"))
                        )
                    )
                }
            }

            val assumptions = mutableListOf<DossierEntryItem>()
            val assArr = root.optJSONArray("identifiedAssumptions")
            if (assArr != null) {
                for (i in 0 until assArr.length()) {
                    val aObj = assArr.getJSONObject(i)
                    assumptions.add(
                        DossierEntryItem(
                            content = aObj.getString("content"),
                            provenance = parseProvenance(aObj.optString("provenance"))
                        )
                    )
                }
            }

            val steelman = if (root.has("strongestSupportingArgument")) {
                val sObj = root.getJSONObject("strongestSupportingArgument")
                DossierEntryItem(
                    content = sObj.getString("content"),
                    provenance = parseProvenance(sObj.optString("provenance"))
                )
            } else null

            val countercase = if (root.has("strongestCounterargument")) {
                val cObj = root.getJSONObject("strongestCounterargument")
                DossierEntryItem(
                    content = cObj.getString("content"),
                    provenance = parseProvenance(cObj.optString("provenance"))
                )
            } else null

            val conclusion = if (root.has("provisionalConclusion")) {
                val pcObj = root.getJSONObject("provisionalConclusion")
                val confStr = pcObj.optNullableString("confidenceRating")
                val uncertStr = pcObj.optNullableString("uncertaintyReason")
                DossierProvisionalConclusion(
                    verdictText = pcObj.getString("verdictText"),
                    isProvisional = pcObj.optBoolean("isProvisional", true),
                    confidenceRating = confStr?.let { runCatching { ConfidenceLevel.valueOf(it) }.getOrNull() },
                    uncertaintyReason = uncertStr?.let { runCatching { IDontKnowReason.valueOf(it) }.getOrNull() },
                    provenance = parseProvenance(pcObj.optString("provenance"))
                )
            } else null

            val nextSteps = mutableListOf<DossierEntryItem>()
            val nsArr = root.optJSONArray("nextInvestigativeSteps")
            if (nsArr != null) {
                for (i in 0 until nsArr.length()) {
                    val nsObj = nsArr.getJSONObject(i)
                    nextSteps.add(
                        DossierEntryItem(
                            content = nsObj.getString("content"),
                            provenance = parseProvenance(nsObj.optString("provenance"))
                        )
                    )
                }
            }

            val unresolved = mutableListOf<DossierEntryItem>()
            val uArr = root.optJSONArray("unresolvedQuestions")
            if (uArr != null) {
                for (i in 0 until uArr.length()) {
                    val uObj = uArr.getJSONObject(i)
                    unresolved.add(
                        DossierEntryItem(
                            content = uObj.getString("content"),
                            provenance = parseProvenance(uObj.optString("provenance"))
                        )
                    )
                }
            }

            val scoreMetadata = if (root.has("gameScoreMetadata")) {
                val sm = root.getJSONObject("gameScoreMetadata")
                DossierScoreMetadata(
                    scoreEarned = sm.getInt("scoreEarned"),
                    isMastered = sm.getBoolean("isMastered"),
                    maxScore = sm.optInt("maxScore", 100)
                )
            } else null

            val gameFeedback = if (root.has("gameGeneratedFeedback")) {
                val gf = root.getJSONObject("gameGeneratedFeedback")
                val indicators = mutableListOf<String>()
                val indArr = gf.optJSONArray("observableIndicators")
                if (indArr != null) {
                    for (i in 0 until indArr.length()) {
                        indicators.add(indArr.getString(i))
                    }
                }
                DossierGameFeedback(
                    structuralCompleteness = gf.getString("structuralCompleteness"),
                    observableIndicators = indicators,
                    calibrationMessage = gf.optNullableString("calibrationMessage"),
                    limitationsNotice = gf.optString("limitationsNotice", "")
                )
            } else null

            val workingClaim = root.optNullableString("workingClaimText")

            // Rich Subclaims
            val richSubclaims = mutableListOf<DecomposedSubclaimItem>()
            val rscArr = root.optJSONArray("richSubclaims")
            if (rscArr != null) {
                for (i in 0 until rscArr.length()) {
                    val scObj = rscArr.getJSONObject(i)
                    val cStr = scObj.optString("classification", SubclaimClassification.FACTUAL.name)
                    val classif = runCatching { SubclaimClassification.valueOf(cStr) }.getOrDefault(SubclaimClassification.FACTUAL)
                    richSubclaims.add(
                        DecomposedSubclaimItem(
                            id = scObj.optString("id", UUID.randomUUID().toString()),
                            wording = scObj.getString("wording"),
                            whyItMatters = scObj.optString("whyItMatters", ""),
                            classification = classif,
                            evidenceNeeded = scObj.optString("evidenceNeeded", ""),
                            openQuestions = scObj.optString("openQuestions", ""),
                            provenance = parseProvenance(scObj.optNullableString("provenance")),
                            isAiAssistedOrigin = scObj.optBoolean("isAiAssistedOrigin", false),
                            isUserReviewed = scObj.optBoolean("isUserReviewed", true),
                            aiModelIdentifier = scObj.optNullableString("aiModelIdentifier")
                        )
                    )
                }
            }

            // Rich Defined Terms
            val richTerms = mutableListOf<DefinedTermItem>()
            val rdtArr = root.optJSONArray("richDefinedTerms")
            if (rdtArr != null) {
                for (i in 0 until rdtArr.length()) {
                    val dtObj = rdtArr.getJSONObject(i)
                    val altList = mutableListOf<String>()
                    val altArr = dtObj.optJSONArray("alternativeMeanings")
                    if (altArr != null) {
                        for (j in 0 until altArr.length()) altList.add(altArr.getString(j))
                    }
                    richTerms.add(
                        DefinedTermItem(
                            id = dtObj.optString("id", UUID.randomUUID().toString()),
                            term = dtObj.getString("term"),
                            proposedMeaning = dtObj.optString("proposedMeaning", ""),
                            alternativeMeanings = altList,
                            whyDistinctionMatters = dtObj.optString("whyDistinctionMatters", ""),
                            sourceOrProvenance = dtObj.optString("sourceOrProvenance", "Supplied by User"),
                            isUnresolved = dtObj.optBoolean("isUnresolved", false),
                            provenance = parseProvenance(dtObj.optNullableString("provenance")),
                            isAiAssistedOrigin = dtObj.optBoolean("isAiAssistedOrigin", false)
                        )
                    )
                }
            }

            // Evidence Ledger
            val ledger = mutableListOf<EvidenceLedgerItem>()
            val elArr = root.optJSONArray("evidenceLedger")
            if (elArr != null) {
                for (i in 0 until elArr.length()) {
                    val elObj = elArr.getJSONObject(i)
                    val catStr = elObj.optString("category", EvidenceCategory.SUPPORTING.name)
                    val cat = runCatching { EvidenceCategory.valueOf(catStr) }.getOrDefault(EvidenceCategory.SUPPORTING)
                    val vsStr = elObj.optString("verificationStatus", EvidenceVerificationStatus.UNVERIFIED.name)
                    val vs = runCatching { EvidenceVerificationStatus.valueOf(vsStr) }.getOrDefault(EvidenceVerificationStatus.UNVERIFIED)
                    val scStr = elObj.optString("sourceClassification", SourceClassificationType.BIBLICAL_TEXT.name)
                    val sClass = runCatching { SourceClassificationType.valueOf(scStr) }.getOrDefault(SourceClassificationType.BIBLICAL_TEXT)
                    val samStr = elObj.optString("sourceAccessMethod", SourceAccessMethod.DETAILS_ENTERED_CONTENT_NOT_EXAMINED.name)
                    val sAccess = runCatching { SourceAccessMethod.valueOf(samStr) }.getOrDefault(SourceAccessMethod.DETAILS_ENTERED_CONTENT_NOT_EXAMINED)
                    val qccStr = elObj.optString("quotationContentCheck", QuotationContentCheckStatus.UNCHECKED.name)
                    val qcc = runCatching { QuotationContentCheckStatus.valueOf(qccStr) }.getOrDefault(QuotationContentCheckStatus.UNCHECKED)
                    val ccStr = elObj.optString("contextCheck", ContextCheckStatus.NOT_EXAMINED.name)
                    val cCheck = runCatching { ContextCheckStatus.valueOf(ccStr) }.getOrDefault(ContextCheckStatus.NOT_EXAMINED)
                    val crStr = elObj.optString("claimRelevance", ClaimRelevanceLevel.RELATIONSHIP_UNCLEAR.name)
                    val cRel = runCatching { ClaimRelevanceLevel.valueOf(crStr) }.getOrDefault(ClaimRelevanceLevel.RELATIONSHIP_UNCLEAR)
                    ledger.add(
                        EvidenceLedgerItem(
                            id = elObj.optString("id", UUID.randomUUID().toString()),
                            description = elObj.getString("description"),
                            propositionRelatesTo = elObj.optString("propositionRelatesTo", ""),
                            category = cat,
                            sourceTitle = elObj.optNullableString("sourceTitle"),
                            authorOrInstitution = elObj.optNullableString("authorOrInstitution"),
                            publicationOrCompositionDate = elObj.optNullableString("publicationOrCompositionDate"),
                            passageOrPageLocation = elObj.optNullableString("passageOrPageLocation"),
                            sourceType = elObj.optString("sourceType", "Biblical Text"),
                            verificationStatus = vs,
                            userInterpretation = elObj.optString("userInterpretation", ""),
                            limitationsOrQuestions = elObj.optString("limitationsOrQuestions", ""),
                            explanatoryNote = elObj.optString("explanatoryNote", ""),
                            provenance = parseProvenance(elObj.optString("provenance")),
                            publisherOrInstitution = elObj.optNullableString("publisherOrInstitution"),
                            editionOrVersion = elObj.optNullableString("editionOrVersion"),
                            dateAccessedOrExamined = elObj.optNullableString("dateAccessedOrExamined"),
                            bibliographicNotes = elObj.optString("bibliographicNotes", ""),
                            sourceClassification = sClass,
                            sourceAccessMethod = sAccess,
                            quotationContentCheck = qcc,
                            actualQuotationOrPassageExamined = elObj.optNullableString("actualQuotationOrPassageExamined"),
                            quotationLocation = elObj.optNullableString("quotationLocation"),
                            quotationDifferencesNotes = elObj.optString("quotationDifferencesNotes", ""),
                            contextCheck = cCheck,
                            contextFindingsNotes = elObj.optString("contextFindingsNotes", ""),
                            claimRelevance = cRel,
                            relevanceExplanation = elObj.optString("relevanceExplanation", ""),
                            isUserReportedCheck = elObj.optBoolean("isUserReportedCheck", false),
                            linkedSubclaimId = elObj.optNullableString("linkedSubclaimId")
                        )
                    )
                }
            }

            // Source Discrepancies
            val discrepancies = mutableListOf<SourceDiscrepancyItem>()
            val sdArr = root.optJSONArray("sourceDiscrepancies")
            if (sdArr != null) {
                for (i in 0 until sdArr.length()) {
                    val dObj = sdArr.getJSONObject(i)
                    discrepancies.add(
                        SourceDiscrepancyItem(
                            id = dObj.optString("id", UUID.randomUUID().toString()),
                            evidenceId = dObj.optNullableString("evidenceId"),
                            sourceTitle = dObj.getString("sourceTitle"),
                            description = dObj.getString("description"),
                            expected = dObj.optString("expected", ""),
                            actuallyObserved = dObj.optString("actuallyObserved", ""),
                            isResolved = dObj.optBoolean("isResolved", false),
                            furtherExaminationNeeded = dObj.optString("furtherExaminationNeeded", ""),
                            userInterpretation = dObj.optString("userInterpretation", ""),
                            notes = dObj.optString("notes", ""),
                            timestampEpochMs = dObj.optLong("timestampEpochMs", System.currentTimeMillis())
                        )
                    )
                }
            }

            // Scripture Contexts
            val scriptureList = mutableListOf<ScriptureContextItem>()
            val scArr = root.optJSONArray("scriptureContexts")
            if (scArr != null) {
                for (i in 0 until scArr.length()) {
                    val sObj = scArr.getJSONObject(i)
                    scriptureList.add(
                        ScriptureContextItem(
                            id = sObj.optString("id", UUID.randomUUID().toString()),
                            book = sObj.getString("book"),
                            chapterAndVerse = sObj.getString("chapterAndVerse"),
                            translation = sObj.optNullableString("translation"),
                            immediateLiteraryContext = sObj.optString("immediateLiteraryContext", ""),
                            widerBookContext = sObj.optString("widerBookContext", ""),
                            historicalCulturalContext = sObj.optString("historicalCulturalContext", ""),
                            canonicalConnections = sObj.optString("canonicalConnections", ""),
                            interpretationsConsidered = sObj.optString("interpretationsConsidered", ""),
                            questionsRequiringStudy = sObj.optString("questionsRequiringStudy", ""),
                            isTextVerified = sObj.optBoolean("isTextVerified", false),
                            exactWordingExamined = sObj.optNullableString("exactWordingExamined"),
                            isWordingExaminedByUser = sObj.optBoolean("isWordingExaminedByUser", false),
                            applicationTextWarning = sObj.optString("applicationTextWarning", "Biblical text entered here is recorded by the user for study. TRUTH LENS™ does not independently authenticate translations, textual variants, or historical provenance."),
                            proposedCanonicalConnection = sObj.optString("proposedCanonicalConnection", ""),
                            applicationToClaim = sObj.optString("applicationToClaim", "")
                        )
                    )
                }
            }

            // Argument Map
            val argMap = if (root.has("argumentMap")) {
                val amObj = root.getJSONObject("argumentMap")
                val premises = mutableListOf<ArgumentPremiseItem>()
                val pArr = amObj.optJSONArray("premises")
                if (pArr != null) {
                    for (i in 0 until pArr.length()) {
                        val pObj = pArr.getJSONObject(i)
                        premises.add(
                            ArgumentPremiseItem(
                                id = pObj.optString("id", UUID.randomUUID().toString()),
                                statement = pObj.getString("statement"),
                                isBridgeAssumption = pObj.optBoolean("isBridgeAssumption", false),
                                supportingReason = pObj.optString("supportingReason", "")
                            )
                        )
                    }
                }
                val intermediateConclusions = mutableListOf<String>()
                val icArr = amObj.optJSONArray("intermediateConclusions")
                if (icArr != null) {
                    for (i in 0 until icArr.length()) intermediateConclusions.add(icArr.getString(i))
                }
                val potentialLogicalGaps = mutableListOf<String>()
                val lgArr = amObj.optJSONArray("potentialLogicalGaps")
                if (lgArr != null) {
                    for (i in 0 until lgArr.length()) potentialLogicalGaps.add(lgArr.getString(i))
                }
                val alternativeExplanations = mutableListOf<String>()
                val aeArr = amObj.optJSONArray("alternativeExplanations")
                if (aeArr != null) {
                    for (i in 0 until aeArr.length()) alternativeExplanations.add(aeArr.getString(i))
                }
                ArgumentStructureMap(
                    premises = premises,
                    intermediateConclusions = intermediateConclusions,
                    mainConclusion = amObj.optString("mainConclusion", ""),
                    potentialLogicalGaps = potentialLogicalGaps,
                    alternativeExplanations = alternativeExplanations
                )
            } else ArgumentStructureMap()

            // Steelman
            val steelmanDetails = if (root.has("steelmanDetails")) {
                val stObj = root.getJSONObject("steelmanDetails")
                SteelmanCaseDetails(
                    mainArgument = stObj.optString("mainArgument", ""),
                    strongestEvidence = stObj.optString("strongestEvidence", ""),
                    keyAssumptions = stObj.optString("keyAssumptions", ""),
                    scopeAndQualifications = stObj.optString("scopeAndQualifications", ""),
                    defenderConsiderations = stObj.optString("defenderConsiderations", "")
                )
            } else SteelmanCaseDetails()

            // Countercase
            val countercaseDetails = if (root.has("countercaseDetails")) {
                val ccObj = root.getJSONObject("countercaseDetails")
                CountercaseDetails(
                    centralObjection = ccObj.optString("centralObjection", ""),
                    challengingEvidence = ccObj.optString("challengingEvidence", ""),
                    alternativeInterpretations = ccObj.optString("alternativeInterpretations", ""),
                    missingPremises = ccObj.optString("missingPremises", ""),
                    limitationsOfObjection = ccObj.optString("limitationsOfObjection", ""),
                    questionsNeedingResolution = ccObj.optString("questionsNeedingResolution", "")
                )
            } else CountercaseDetails()

            // Competing Interpretations
            val competingList = mutableListOf<CompetingInterpretationEntry>()
            val ciArr = root.optJSONArray("competingInterpretationsList")
            if (ciArr != null) {
                for (i in 0 until ciArr.length()) {
                    val cObj = ciArr.getJSONObject(i)
                    competingList.add(
                        CompetingInterpretationEntry(
                            id = cObj.optString("id", UUID.randomUUID().toString()),
                            title = cObj.getString("title"),
                            assertion = cObj.optString("assertion", ""),
                            reliedEvidence = cObj.optString("reliedEvidence", ""),
                            requiredAssumptions = cObj.optString("requiredAssumptions", ""),
                            strongestConsideration = cObj.optString("strongestConsideration", ""),
                            principalDifficulty = cObj.optString("principalDifficulty", ""),
                            distinguishingEvidence = cObj.optString("distinguishingEvidence", "")
                        )
                    )
                }
            }

            // Evidential Assessment
            val evidentialAssessment = if (root.has("evidentialAssessment")) {
                val eaObj = root.getJSONObject("evidentialAssessment")
                val catStr = eaObj.optString("category", EvidentialAssessmentCategory.UNVERIFIED.name)
                val cat = runCatching { EvidentialAssessmentCategory.valueOf(catStr) }.getOrDefault(EvidentialAssessmentCategory.UNVERIFIED)
                EvidentialAssessmentDetails(
                    category = cat,
                    centralReason = eaObj.optString("centralReason", ""),
                    keySupportingEvidence = eaObj.optString("keySupportingEvidence", ""),
                    strongestCounterevidence = eaObj.optString("strongestCounterevidence", ""),
                    remainingUncertainty = eaObj.optString("remainingUncertainty", ""),
                    limitations = eaObj.optString("limitations", ""),
                    whatCouldChangeAssessment = eaObj.optString("whatCouldChangeAssessment", ""),
                    isProvisional = eaObj.optBoolean("isProvisional", true)
                )
            } else null

            // Follow Up Steps
            val followUpSteps = mutableListOf<InvestigativeFollowUpStep>()
            val fsArr = root.optJSONArray("followUpSteps")
            if (fsArr != null) {
                for (i in 0 until fsArr.length()) {
                    val fObj = fsArr.getJSONObject(i)
                    followUpSteps.add(
                        InvestigativeFollowUpStep(
                            id = fObj.optString("id", UUID.randomUUID().toString()),
                            description = fObj.getString("description"),
                            isCompleted = fObj.optBoolean("isCompleted", false),
                            notes = fObj.optString("notes", ""),
                            linkedEvidenceId = fObj.optNullableString("linkedEvidenceId"),
                            linkedSubclaimId = fObj.optNullableString("linkedSubclaimId"),
                            linkedDiscrepancyId = fObj.optNullableString("linkedDiscrepancyId")
                        )
                    )
                }
            }

            // Teach It Back
            val teachItBack = if (root.has("teachItBack")) {
                val tbObj = root.getJSONObject("teachItBack")
                TeachItBackSynthesis(
                    claimAssertionSummary = tbObj.optString("claimAssertionSummary", ""),
                    evidenceEstablishedSummary = tbObj.optString("evidenceEstablishedSummary", ""),
                    keyAssumptionsSummary = tbObj.optString("keyAssumptionsSummary", ""),
                    strongestCounterargumentSummary = tbObj.optString("strongestCounterargumentSummary", ""),
                    remainingUncertaintySummary = tbObj.optString("remainingUncertaintySummary", ""),
                    changeConditionSummary = tbObj.optString("changeConditionSummary", ""),
                    selfChecklistFairRepresentation = tbObj.optBoolean("selfChecklistFairRepresentation", false),
                    selfChecklistDistinguishedTextFromOpinion = tbObj.optBoolean("selfChecklistDistinguishedTextFromOpinion", false),
                    selfChecklistAddressedStrongestCountercase = tbObj.optBoolean("selfChecklistAddressedStrongestCountercase", false),
                    selfChecklistPreservedOpenQuestions = tbObj.optBoolean("selfChecklistPreservedOpenQuestions", false)
                )
            } else TeachItBackSynthesis()

            // Phase 11: Hermeneutical Frameworks
            val frameworks = mutableListOf<HermeneuticalFrameworkItem>()
            val hfArr = root.optJSONArray("hermeneuticalFrameworks")
            if (hfArr != null) {
                for (i in 0 until hfArr.length()) {
                    val hObj = hfArr.getJSONObject(i)
                    val fTypeStr = hObj.optString("frameworkType", HermeneuticalFrameworkType.NOT_YET_IDENTIFIED.name)
                    val fType = runCatching { HermeneuticalFrameworkType.valueOf(fTypeStr) }.getOrDefault(HermeneuticalFrameworkType.NOT_YET_IDENTIFIED)
                    val reqAss = mutableListOf<String>()
                    val raArr = hObj.optJSONArray("requiredAssumptions")
                    if (raArr != null) {
                        for (j in 0 until raArr.length()) reqAss.add(raArr.getString(j))
                    }
                    val sIds = mutableListOf<String>()
                    val sArr = hObj.optJSONArray("relevantSourceIds")
                    if (sArr != null) {
                        for (j in 0 until sArr.length()) sIds.add(sArr.getString(j))
                    }
                    frameworks.add(
                        HermeneuticalFrameworkItem(
                            id = hObj.optString("id", UUID.randomUUID().toString()),
                            frameworkType = fType,
                            customFrameworkName = hObj.optNullableString("customFrameworkName"),
                            methodDescription = hObj.optString("methodDescription", ""),
                            interpretiveQuestion = hObj.optString("interpretiveQuestion", ""),
                            prioritizedEvidence = hObj.optString("prioritizedEvidence", ""),
                            requiredAssumptions = reqAss,
                            importantLimitations = hObj.optString("importantLimitations", ""),
                            alternativeApproaches = hObj.optString("alternativeApproaches", ""),
                            relevantSourceIds = sIds,
                            unresolvedQuestions = hObj.optString("unresolvedQuestions", ""),
                            historicalDevelopmentSource = hObj.optNullableString("historicalDevelopmentSource"),
                            isHistoricalAttributionVerified = hObj.optBoolean("isHistoricalAttributionVerified", false)
                        )
                    )
                }
            }

            // Phase 11: Interpretive Operations
            val operations = mutableListOf<InterpretiveOperationRecord>()
            val ioArr = root.optJSONArray("interpretiveOperations")
            if (ioArr != null) {
                for (i in 0 until ioArr.length()) {
                    val ioObj = ioArr.getJSONObject(i)
                    val opStr = ioObj.optString("operation", InterpretiveOperationType.ORDINARY_SENSE_IN_CONTEXT.name)
                    val op = runCatching { InterpretiveOperationType.valueOf(opStr) }.getOrDefault(InterpretiveOperationType.ORDINARY_SENSE_IN_CONTEXT)
                    operations.add(
                        InterpretiveOperationRecord(
                            id = ioObj.optString("id", UUID.randomUUID().toString()),
                            operation = op,
                            userQuestionAnswered = ioObj.optString("userQuestionAnswered", ""),
                            userEvidenceRequired = ioObj.optString("userEvidenceRequired", ""),
                            userWhatItCanEstablish = ioObj.optString("userWhatItCanEstablish", ""),
                            userWhatItCannotEstablish = ioObj.optString("userWhatItCannotEstablish", "")
                        )
                    )
                }
            }

            // Phase 11: Interpretation Comparisons Matrix
            val comparisons = mutableListOf<InterpretationComparisonRecord>()
            val compArr = root.optJSONArray("interpretationComparisons")
            if (compArr != null) {
                for (i in 0 until compArr.length()) {
                    val cObj = compArr.getJSONObject(i)
                    val toList = mutableListOf<String>()
                    val toArr = cObj.optJSONArray("textualObservations")
                    if (toArr != null) {
                        for (j in 0 until toArr.length()) toList.add(toArr.getString(j))
                    }
                    val mList = mutableListOf<InterpretiveOperationType>()
                    val mArr = cObj.optJSONArray("interpretiveMethods")
                    if (mArr != null) {
                        for (j in 0 until mArr.length()) {
                            runCatching { InterpretiveOperationType.valueOf(mArr.getString(j)) }.getOrNull()?.let { mList.add(it) }
                        }
                    }
                    val assList = mutableListOf<String>()
                    val assArr = cObj.optJSONArray("assumptions")
                    if (assArr != null) {
                        for (j in 0 until assArr.length()) assList.add(assArr.getString(j))
                    }
                    val seList = mutableListOf<String>()
                    val seArr = cObj.optJSONArray("supportingEvidence")
                    if (seArr != null) {
                        for (j in 0 until seArr.length()) seList.add(seArr.getString(j))
                    }
                    val ceList = mutableListOf<String>()
                    val ceArr = cObj.optJSONArray("challengingEvidence")
                    if (ceArr != null) {
                        for (j in 0 until ceArr.length()) ceList.add(ceArr.getString(j))
                    }

                    val ha = if (cObj.has("historicalAttribution")) {
                        val haObj = cObj.getJSONObject("historicalAttribution")
                        val tcStr = haObj.optString("traditionCategory", HistoricalTraditionCategory.OTHER_OR_UNCLASSIFIED.name)
                        val tc = runCatching { HistoricalTraditionCategory.valueOf(tcStr) }.getOrDefault(HistoricalTraditionCategory.OTHER_OR_UNCLASSIFIED)
                        val samStr = haObj.optString("sourceExaminationStatus", SourceAccessMethod.DETAILS_ENTERED_CONTENT_NOT_EXAMINED.name)
                        val sam = runCatching { SourceAccessMethod.valueOf(samStr) }.getOrDefault(SourceAccessMethod.DETAILS_ENTERED_CONTENT_NOT_EXAMINED)
                        HistoricalTraditionAttribution(
                            traditionCategory = tc,
                            attributedInterpreterOrCommunity = haObj.optString("attributedInterpreterOrCommunity", ""),
                            relevantWorkOrDocument = haObj.optString("relevantWorkOrDocument", ""),
                            dateOrPeriod = haObj.optNullableString("dateOrPeriod"),
                            exactInterpretiveClaim = haObj.optString("exactInterpretiveClaim", ""),
                            supportingCitation = haObj.optString("supportingCitation", ""),
                            sourceExaminationStatus = sam,
                            isAttributionDisputed = haObj.optBoolean("isAttributionDisputed", false),
                            disputeNotes = haObj.optString("disputeNotes", ""),
                            knownQualificationsOrInternalDiversity = haObj.optString("knownQualificationsOrInternalDiversity", ""),
                            unverifiedAspects = haObj.optString("unverifiedAspects", "Source citation is user-recorded; not independently authenticated.")
                        )
                    } else null

                    comparisons.add(
                        InterpretationComparisonRecord(
                            id = cObj.optString("id", UUID.randomUUID().toString()),
                            title = cObj.getString("title"),
                            centralInterpretation = cObj.optString("centralInterpretation", ""),
                            textualObservations = toList,
                            contextualArgument = cObj.optString("contextualArgument", ""),
                            interpretiveMethods = mList,
                            assumptions = assList,
                            supportingEvidence = seList,
                            challengingEvidence = ceList,
                            explanatoryScope = cObj.optString("explanatoryScope", ""),
                            explanatoryLimitations = cObj.optString("explanatoryLimitations", ""),
                            alternativeExplanations = cObj.optString("alternativeExplanations", ""),
                            sourceProvenance = cObj.optString("sourceProvenance", ""),
                            remainingUncertainty = cObj.optString("remainingUncertainty", ""),
                            fairSummarySteelman = cObj.optString("fairSummarySteelman", ""),
                            defenderStrongestEvidence = cObj.optString("defenderStrongestEvidence", ""),
                            defenderJustifiedAssumptions = cObj.optString("defenderJustifiedAssumptions", ""),
                            strongestObjectionToAddress = cObj.optString("strongestObjectionToAddress", ""),
                            unfairRepresentationCaveat = cObj.optString("unfairRepresentationCaveat", ""),
                            historicalAttribution = ha
                        )
                    )
                }
            }

            // Phase 11: Canonical Synthesis
            val canonicalSynthesis = if (root.has("canonicalSynthesis")) {
                val csObj = root.getJSONObject("canonicalSynthesis")
                val conns = mutableListOf<IntertextualConnection>()
                val iconnsArr = csObj.optJSONArray("intertextualConnections")
                if (iconnsArr != null) {
                    for (i in 0 until iconnsArr.length()) {
                        val cObj = iconnsArr.getJSONObject(i)
                        val ctStr = cObj.optString("connectionType", IntertextualConnectionType.THEMATIC_PARALLEL.name)
                        val ct = runCatching { IntertextualConnectionType.valueOf(ctStr) }.getOrDefault(IntertextualConnectionType.THEMATIC_PARALLEL)
                        conns.add(
                            IntertextualConnection(
                                id = cObj.optString("id", UUID.randomUUID().toString()),
                                sourcePassage = cObj.optString("sourcePassage", ""),
                                targetPassage = cObj.optString("targetPassage", ""),
                                connectionType = ct,
                                relationshipExplanation = cObj.optString("relationshipExplanation", ""),
                                isLiteraryDependenceDemonstrated = cObj.optBoolean("isLiteraryDependenceDemonstrated", false),
                                examinationStatus = cObj.optString("examinationStatus", "NOT_YET_EXAMINED")
                            )
                        )
                    }
                }
                CanonicalSynthesisWorkspace(
                    passageWording = csObj.optString("passageWording", ""),
                    immediateLiteraryContext = csObj.optString("immediateLiteraryContext", ""),
                    argumentOfBiblicalBook = csObj.optString("argumentOfBiblicalBook", ""),
                    historicalCulturalSetting = csObj.optString("historicalCulturalSetting", ""),
                    genreAndLiteraryFeatures = csObj.optString("genreAndLiteraryFeatures", ""),
                    intertextualConnections = conns,
                    theologicalSynthesis = csObj.optString("theologicalSynthesis", ""),
                    contemporaryApplication = csObj.optString("contemporaryApplication", ""),
                    limitationsNotice = csObj.optString("limitationsNotice", "Biblical texts and quotations entered here are recorded by the user for examination. TRUTH LENS™ does not independently authenticate translations, textual variants, or historical provenance.")
                )
            } else CanonicalSynthesisWorkspace()

            // Phase 11: Visual Argument Tree
            val visualArgumentTree = if (root.has("visualArgumentTree")) {
                val vatObj = root.getJSONObject("visualArgumentTree")
                val nodes = mutableListOf<ArgumentTreeNode>()
                val nArr = vatObj.optJSONArray("nodes")
                if (nArr != null) {
                    for (i in 0 until nArr.length()) {
                        val no = nArr.getJSONObject(i)
                        val ntStr = no.optString("nodeType", ArgumentNodeType.PREMISE.name)
                        val nt = runCatching { ArgumentNodeType.valueOf(ntStr) }.getOrDefault(ArgumentNodeType.PREMISE)
                        val pList = mutableListOf<String>()
                        val pArr = no.optJSONArray("parentNodeIds")
                        if (pArr != null) {
                            for (j in 0 until pArr.length()) pList.add(pArr.getString(j))
                        }
                        nodes.add(
                            ArgumentTreeNode(
                                id = no.optString("id", UUID.randomUUID().toString()),
                                nodeType = nt,
                                title = no.optString("title", ""),
                                text = no.optString("text", ""),
                                parentNodeIds = pList,
                                isBridgeDisputed = no.optBoolean("isBridgeDisputed", false),
                                isPremiseMissingEvidence = no.optBoolean("isPremiseMissingEvidence", false),
                                explanatoryNote = no.optString("explanatoryNote", "")
                            )
                        )
                    }
                }
                VisualArgumentTree(
                    interpretationId = vatObj.optNullableString("interpretationId"),
                    treeTitle = vatObj.optString("treeTitle", "Argument Tree"),
                    nodes = nodes,
                    logicalValidityNotice = vatObj.optString("logicalValidityNotice", "A visually connected argument diagram demonstrates structural reasoning; it does not prove logical validity or factual truth.")
                )
            } else VisualArgumentTree()

            // Phase 11: Cross-Investigation Knowledge Links
            val crossLinks = mutableListOf<InvestigationKnowledgeLink>()
            val clArr = root.optJSONArray("crossInvestigationLinks")
            if (clArr != null) {
                for (i in 0 until clArr.length()) {
                    val lObj = clArr.getJSONObject(i)
                    val ltStr = lObj.optString("relationshipType", InvestigationLinkType.OTHER.name)
                    val lt = runCatching { InvestigationLinkType.valueOf(ltStr) }.getOrDefault(InvestigationLinkType.OTHER)
                    crossLinks.add(
                        InvestigationKnowledgeLink(
                            id = lObj.optString("id", UUID.randomUUID().toString()),
                            targetDossierId = lObj.getString("targetDossierId"),
                            targetDossierTitle = lObj.optString("targetDossierTitle", "Linked Investigation"),
                            relationshipType = lt,
                            explanation = lObj.optString("explanation", ""),
                            createdTimestampEpochMs = lObj.optLong("createdTimestampEpochMs", System.currentTimeMillis())
                        )
                    )
                }
            }

            // Phase 11: Comparative Assessment
            val comparativeAssessment = if (root.has("comparativeAssessment")) {
                val caObj = root.getJSONObject("comparativeAssessment")
                val csStr = caObj.optString("selectedStatement", ComparativeAssessmentStatement.COMPARISON_INCOMPLETE.name)
                val cs = runCatching { ComparativeAssessmentStatement.valueOf(csStr) }.getOrDefault(ComparativeAssessmentStatement.COMPARISON_INCOMPLETE)
                ComparativeAssessmentDetails(
                    selectedStatement = cs,
                    interpretationAName = caObj.optString("interpretationAName", "Interpretation A"),
                    interpretationBName = caObj.optString("interpretationBName", "Interpretation B"),
                    principalReason = caObj.optString("principalReason", ""),
                    mostImportantEvidence = caObj.optString("mostImportantEvidence", ""),
                    strongestUnresolvedObjection = caObj.optString("strongestUnresolvedObjection", ""),
                    importantMethodologicalAssumptions = caObj.optString("importantMethodologicalAssumptions", ""),
                    degreeOfUncertainty = caObj.optString("degreeOfUncertainty", "High - Preliminary Comparative Analysis"),
                    whatCouldChangeComparison = caObj.optString("whatCouldChangeComparison", ""),
                    antiPrestigeNotice = caObj.optString("antiPrestigeNotice", "Comparative assessment is a user-recorded evaluation of evidential weight and coherence. TRUTH LENS™ does not rank traditions by popularity or assign authoritative scores.")
                )
            } else null

            // Phase 14: AI-Assisted Proposals
            val aiProposals = mutableListOf<AiAssistedProposalEnvelope>()
            val aipArr = root.optJSONArray("aiProposals")
            if (aipArr != null) {
                for (i in 0 until aipArr.length()) {
                    aipArr.optJSONObject(i)?.let { pObj ->
                        AiProposalJsonSerializer.envelopeFromJson(pObj)?.let { aiProposals.add(it) }
                    }
                }
            }

            val parsed = InvestigationDossier(
                id = id,
                schemaVersion = schema,
                createdAtEpochMs = createdAt,
                lastModifiedEpochMs = modifiedAt,
                sourceCampaignId = campaign,
                sourceLevelNumber = levelNum,
                sourceLevelTitle = levelTitle,
                isFromUnfinishedDraft = isDraft,
                title = title,
                status = status,
                tags = tags,
                userNotes = userNotes,
                revisionHistory = history,
                originalClaimText = claim,
                workingClaimText = workingClaim,
                decomposedSubclaims = subclaims,
                keyTermsToDefine = terms,
                richSubclaims = richSubclaims,
                richDefinedTerms = richTerms,
                evidenceLedger = ledger,
                scriptureContexts = scriptureList,
                argumentMap = argMap,
                steelmanDetails = steelmanDetails,
                countercaseDetails = countercaseDetails,
                competingInterpretationsList = competingList,
                evidentialAssessment = evidentialAssessment,
                followUpSteps = followUpSteps,
                teachItBack = teachItBack,
                sourceDiscrepancies = discrepancies,
                hermeneuticalFrameworks = frameworks,
                interpretiveOperations = operations,
                interpretationComparisons = comparisons,
                canonicalSynthesis = canonicalSynthesis,
                visualArgumentTree = visualArgumentTree,
                crossInvestigationLinks = crossLinks,
                comparativeAssessment = comparativeAssessment,
                aiProposals = aiProposals,
                evidenceToExamine = evidence,
                contextualQuestions = context,
                identifiedAssumptions = assumptions,
                strongestSupportingArgument = steelman,
                strongestCounterargument = countercase,
                provisionalConclusion = conclusion,
                nextInvestigativeSteps = nextSteps,
                unresolvedQuestions = unresolved,
                gameGeneratedFeedback = gameFeedback,
                gameScoreMetadata = scoreMetadata,
                educationalNotice = root.optString("educationalNotice", "")
            )
            DossierJsonParseResult.Success(parsed)
        } catch (_: Exception) {
            DossierJsonParseResult.Failure(
                userMessage = "The dossier JSON is missing expected fields or contains an incompatible structure.",
                errorCode = DossierParseErrorCode.MALFORMED_JSON
            )
        }
    }

    private fun parseProvenance(name: String?): DossierProvenanceType {
        if (name == null) return DossierProvenanceType.PLAYER_INPUT
        return try {
            DossierProvenanceType.valueOf(name)
        } catch (e: Exception) {
            DossierProvenanceType.PLAYER_INPUT
        }
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = optString(key)
        return if (value.isEmpty() || value == "null") null else value
    }
}
