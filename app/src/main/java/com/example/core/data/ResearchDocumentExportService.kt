package com.example.core.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.core.model.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

/**
 * Service for generating publication-quality research documents and comparative analyses.
 *
 * Fully offline-first:
 * - Generates comprehensive Markdown research reports
 * - Generates dedicated Competing Interpretations comparison documents
 * - Generates paginated Android Native PDF documents using android.graphics.pdf.PdfDocument
 *
 * RESEARCH INTEGRITY RULES:
 * - Never inflates epistemic certainty
 * - Explicitly preserves all caveat labels:
 *   [NOT YET EXAMINED], [USER-SUPPLIED], [UNVERIFIED], [PROVISIONAL], [INSUFFICIENT EVIDENCE]
 * - Emphasizes: "THE GOAL IS NOT TO ALWAYS HAVE AN ANSWER. THE GOAL IS TO KNOW HOW TO TEST ONE."
 */
class ResearchDocumentExportService(
    private val handoffService: InvestigationHandoffService = InvestigationHandoffServiceImpl()
) {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    // ========================================================================
    // 1. MARKDOWN INVESTIGATION EXPORT
    // ========================================================================

    fun generateInvestigationMarkdown(dossier: InvestigationDossier): String {
        val sb = StringBuilder()
        val createdDate = dateFormat.format(Date(dossier.createdAtEpochMs))
        val modifiedDate = dateFormat.format(Date(dossier.lastModifiedEpochMs))

        // Title and Metadata
        sb.appendLine("# TRUTH LENS™ RESEARCH DOSSIER")
        sb.appendLine("## ${dossier.effectiveTitle}")
        sb.appendLine()
        sb.appendLine("> *\"The goal is not to always have an answer. The goal is to know how to test one.\"*")
        sb.appendLine()

        // Prominent Epistemic Warning Banner
        sb.appendLine("---")
        sb.appendLine("### ⚠️ RESEARCH INTEGRITY & EPISTEMIC STATUS NOTICE")
        sb.appendLine("- **Document Type:** Personal Theological & Epistemological Investigation")
        sb.appendLine("- **Epistemic Classification:** ${dossier.status.label.uppercase()} (PROVISIONAL)")
        sb.appendLine("- **Source Authentication:** USER-RECORDED. Citations, Greek/Hebrew text, and historical attributions are recorded by the user and have NOT been authenticated by automated external authority or remote AI.")
        sb.appendLine("- **Schema Version:** ${dossier.schemaVersion} | **Dossier ID:** `${dossier.id}`")
        sb.appendLine("- **Created:** $createdDate | **Last Revised:** $modifiedDate")
        if (dossier.tags.isNotEmpty()) {
            sb.appendLine("- **Thematic Tags:** ${dossier.tags.joinToString(", ") { "`#$it`" }}")
        }
        sb.appendLine("---")
        sb.appendLine()

        // 1. Core Claims & Research Questions
        sb.appendLine("## 1. CLAIMS & RESEARCH QUESTIONS")
        sb.appendLine("### Original Claim")
        sb.appendLine("> ${dossier.originalClaimText}")
        sb.appendLine()
        if (!dossier.workingClaimText.isNullOrBlank()) {
            sb.appendLine("### Refined Working Claim")
            sb.appendLine("> ${dossier.workingClaimText}")
            sb.appendLine()
        }
        if (dossier.richSubclaims.isNotEmpty()) {
            sb.appendLine("### Decomposed Subclaims & Truth Conditions")
            dossier.richSubclaims.forEachIndexed { idx, sc ->
                val originBadge = if (sc.isAiAssistedOrigin) " `[AI PROPOSAL — USER REVIEWED | ${sc.provenance.label}]`" else ""
                sb.appendLine("${idx + 1}. **[${sc.classification.label.uppercase()}]**$originBadge ${sc.wording}")
                if (sc.whyItMatters.isNotBlank()) sb.appendLine("   - *Why It Matters:* ${sc.whyItMatters}")
                if (sc.evidenceNeeded.isNotBlank()) sb.appendLine("   - *Evidence Needed to Test:* ${sc.evidenceNeeded}")
                if (sc.openQuestions.isNotBlank()) sb.appendLine("   - *Open Question:* ${sc.openQuestions}")
            }
            sb.appendLine()
        }

        // 2. Defined Terms & Semantic Boundaries
        if (dossier.richDefinedTerms.isNotEmpty()) {
            sb.appendLine("## 2. DEFINED TERMS & SEMANTIC BOUNDARIES")
            dossier.richDefinedTerms.forEach { term ->
                sb.appendLine("### Term: `${term.term}`")
                sb.appendLine("- **Proposed Meaning:** ${term.proposedMeaning.ifBlank { "[NOT SPECIFIED]" }}")
                if (term.alternativeMeanings.isNotEmpty()) {
                    sb.appendLine("- **Alternative Meanings:**")
                    term.alternativeMeanings.forEach { m -> sb.appendLine("  - $m") }
                }
                if (term.whyDistinctionMatters.isNotBlank()) {
                    sb.appendLine("- **Why Distinction Matters:** ${term.whyDistinctionMatters}")
                }
                val originSuffix = if (term.isAiAssistedOrigin) " `[AI PROPOSAL — USER REVIEWED | ${term.provenance.label}]`" else ""
                sb.appendLine("- **Provenance:** ${term.sourceOrProvenance}$originSuffix")
                sb.appendLine()
            }
        }

        // 3. Evidence Ledger
        sb.appendLine("## 3. EVIDENCE LEDGER & SOURCE INTEGRITY")
        val ledger = dossier.effectiveEvidenceLedger
        if (ledger.isEmpty()) {
            sb.appendLine("*No evidence items recorded yet. Epistemic status remains INSUFFICIENT EVIDENCE.*")
            sb.appendLine()
        } else {
            ledger.forEachIndexed { idx, item ->
                sb.appendLine("### Evidence Item #${idx + 1}: ${item.description}")
                sb.appendLine("- **Category:** ${item.category.label}")
                sb.appendLine("- **Verification Status:** `[${item.verificationStatus.label.uppercase()}]`")
                sb.appendLine("- **Source Access Method:** `[${item.sourceAccessMethod.label}]`")
                if (!item.sourceTitle.isNullOrBlank()) {
                    sb.appendLine("- **Source:** ${item.sourceTitle}")
                }
                if (!item.authorOrInstitution.isNullOrBlank()) {
                    sb.appendLine("- **Author/Institution:** ${item.authorOrInstitution}")
                }
                if (!item.passageOrPageLocation.isNullOrBlank()) {
                    sb.appendLine("- **Passage/Page:** ${item.passageOrPageLocation}")
                }
                if (item.actualQuotationOrPassageExamined != null) {
                    sb.appendLine("- **Quotation Examined:** \"${item.actualQuotationOrPassageExamined}\" (`${item.quotationContentCheck.label}`)")
                }
                if (item.userInterpretation.isNotBlank()) {
                    sb.appendLine("- **Interpretation:** ${item.userInterpretation}")
                }
                if (item.limitationsOrQuestions.isNotBlank()) {
                    sb.appendLine("- **Limitations/Questions:** ${item.limitationsOrQuestions}")
                }
                if (item.explanatoryNote.isNotBlank()) {
                    sb.appendLine("- **Researcher Notes:** ${item.explanatoryNote}")
                }
                sb.appendLine()
            }
        }

        // 4. Scripture & Context Workspace
        if (dossier.scriptureContexts.isNotEmpty() || dossier.canonicalSynthesis != null) {
            sb.appendLine("## 4. SCRIPTURE CONTEXT & CANONICAL SYNTHESIS")
            dossier.scriptureContexts.forEach { sc ->
                sb.appendLine("### Scripture Reference: ${sc.book} ${sc.chapterAndVerse} (${sc.translation ?: "Original/Study Text"})")
                if (!sc.exactWordingExamined.isNullOrBlank()) {
                    sb.appendLine("> \"${sc.exactWordingExamined}\"")
                }
                if (sc.immediateLiteraryContext.isNotBlank()) sb.appendLine("- **Immediate Literary Context:** ${sc.immediateLiteraryContext}")
                if (sc.widerBookContext.isNotBlank()) sb.appendLine("- **Argument of the Book:** ${sc.widerBookContext}")
                if (sc.historicalCulturalContext.isNotBlank()) sb.appendLine("- **Historical-Cultural Setting:** ${sc.historicalCulturalContext}")
                if (sc.canonicalConnections.isNotBlank()) sb.appendLine("- **Canonical Connections:** ${sc.canonicalConnections}")
                if (sc.applicationToClaim.isNotBlank()) sb.appendLine("- **Application to Claim:** ${sc.applicationToClaim}")
                sb.appendLine()
            }

            dossier.canonicalSynthesis?.let { cs ->
                if (cs.intertextualConnections.isNotEmpty()) {
                    sb.appendLine("### Intertextual Connections & Canonical Trajectories")
                    cs.intertextualConnections.forEach { iconn ->
                        val depStr = if (iconn.isLiteraryDependenceDemonstrated) "Demonstrated Literary Dependence" else "Thematic Motif (No Proven Literary Dependence)"
                        sb.appendLine("- **${iconn.sourcePassage} ➔ ${iconn.targetPassage}** (`${iconn.connectionType.label}`)")
                        sb.appendLine("  - *Status:* `[${iconn.examinationStatus}]` | *Warrant:* $depStr")
                        if (iconn.relationshipExplanation.isNotBlank()) {
                            sb.appendLine("  - *Explanation:* ${iconn.relationshipExplanation}")
                        }
                    }
                    sb.appendLine()
                }
                if (cs.theologicalSynthesis.isNotBlank()) {
                    sb.appendLine("### Canonical Theological Synthesis")
                    sb.appendLine(cs.theologicalSynthesis)
                    sb.appendLine()
                }
            }
        }

        // 5. Argument Structure & Logic Mapping
        dossier.argumentMap?.let { am ->
            sb.appendLine("## 5. ARGUMENT STRUCTURE & INFERENCE MAP")
            if (am.premises.isNotEmpty()) {
                sb.appendLine("### Premises")
                am.premises.forEachIndexed { i, p ->
                    val typeLabel = if (p.isBridgeAssumption) "BRIDGE ASSUMPTION" else "PREMISE"
                    sb.appendLine("${i + 1}. **[$typeLabel]** ${p.statement}")
                    if (p.supportingReason.isNotBlank()) {
                        sb.appendLine("   - *Reason:* ${p.supportingReason}")
                    }
                }
                sb.appendLine()
            }
            if (am.intermediateConclusions.isNotEmpty()) {
                sb.appendLine("### Intermediate Conclusions")
                am.intermediateConclusions.forEachIndexed { i, ic -> sb.appendLine("${i + 1}. $ic") }
                sb.appendLine()
            }
            if (am.mainConclusion.isNotBlank()) {
                sb.appendLine("### Main Conclusion")
                sb.appendLine("> ${am.mainConclusion}")
                sb.appendLine()
            }
        }

        // 6. Hermeneutical Frameworks & Multi-Tradition Comparison
        if (dossier.hermeneuticalFrameworks.isNotEmpty() || dossier.interpretationComparisons.isNotEmpty()) {
            sb.appendLine("## 6. HERMENEUTICAL FRAMEWORKS & INTERPRETIVE COMPARISON")
            if (dossier.hermeneuticalFrameworks.isNotEmpty()) {
                sb.appendLine("### Hermeneutical Frameworks Employed")
                dossier.hermeneuticalFrameworks.forEach { hf ->
                    sb.appendLine("#### Framework: ${hf.frameworkType.label}")
                    sb.appendLine("- **Methodological Description:** ${hf.methodDescription}")
                    if (hf.interpretiveQuestion.isNotBlank()) sb.appendLine("- **Primary Question Asked:** ${hf.interpretiveQuestion}")
                    if (!hf.historicalDevelopmentSource.isNullOrBlank()) {
                        sb.appendLine("- **Historical Source:** ${hf.historicalDevelopmentSource} (Verified: ${hf.isHistoricalAttributionVerified})")
                    }
                    sb.appendLine()
                }
            }

            if (dossier.interpretationComparisons.isNotEmpty()) {
                sb.appendLine("### Multi-Tradition Comparative Matrix")
                dossier.interpretationComparisons.forEach { comp ->
                    sb.appendLine("#### Interpretation: ${comp.title}")
                    if (comp.centralInterpretation.isNotBlank()) sb.appendLine("- **Central Thesis:** ${comp.centralInterpretation}")
                    if (comp.historicalAttribution != null) {
                        val ha = comp.historicalAttribution
                        sb.appendLine("- **Tradition:** ${ha.traditionCategory.label} | **Interpreter:** ${ha.attributedInterpreterOrCommunity}")
                        sb.appendLine("- **Source Status:** `[${ha.sourceExaminationStatus.label}]` (Attribution Disputed: ${ha.isAttributionDisputed})")
                    }
                    if (comp.explanatoryScope.isNotBlank()) sb.appendLine("- **Explanatory Scope (Strengths):** ${comp.explanatoryScope}")
                    if (comp.explanatoryLimitations.isNotBlank()) sb.appendLine("- **Explanatory Limitations (Difficulties):** ${comp.explanatoryLimitations}")
                    if (comp.fairSummarySteelman.isNotBlank()) sb.appendLine("- **Fair Steelman Summary:** ${comp.fairSummarySteelman}")
                    if (comp.strongestObjectionToAddress.isNotBlank()) sb.appendLine("- **Strongest Objection to Address:** ${comp.strongestObjectionToAddress}")
                    sb.appendLine()
                }
            }
        }

        // 7. Steelman & Countercase
        if (dossier.steelmanDetails != null || dossier.countercaseDetails != null) {
            sb.appendLine("## 7. STEELMAN & COUNTERCASE ANALYSIS")
            dossier.steelmanDetails?.let { sm ->
                sb.appendLine("### Steelman (Defender's Strongest Formulation)")
                sb.appendLine(sm.mainArgument.ifBlank { "[NOT YET FORMULATED]" })
                if (sm.strongestEvidence.isNotBlank()) {
                    sb.appendLine("- **Strongest Supporting Evidence:** ${sm.strongestEvidence}")
                }
                if (sm.keyAssumptions.isNotBlank()) {
                    sb.appendLine("- **Key Assumptions:** ${sm.keyAssumptions}")
                }
                sb.appendLine()
            }
            dossier.countercaseDetails?.let { cc ->
                sb.appendLine("### Countercase (Substantive Challenges & Falsification)")
                sb.appendLine(cc.centralObjection.ifBlank { "[NOT YET FORMULATED]" })
                if (cc.challengingEvidence.isNotBlank()) {
                    sb.appendLine("- **Challenging Evidence:** ${cc.challengingEvidence}")
                }
                if (cc.missingPremises.isNotBlank()) {
                    sb.appendLine("- **Missing Premises:** ${cc.missingPremises}")
                }
                sb.appendLine()
            }
        }

        // 8. Calibrated Assessment & Conclusion
        sb.appendLine("## 8. CALIBRATED EVIDENTIAL ASSESSMENT")
        val conclusion = dossier.provisionalConclusion
        if (conclusion != null) {
            sb.appendLine("### Provisional Verdict")
            sb.appendLine("> ${conclusion.verdictText}")
            sb.appendLine()
            sb.appendLine("- **Epistemic Quality:** PROVISIONAL — Subject to future revision upon discovery of new evidence.")
            sb.appendLine()
        }

        dossier.comparativeAssessment?.let { ca ->
            sb.appendLine("### Comparative Evaluation Across Traditions")
            sb.appendLine("- **Evaluation Statement:** **${ca.selectedStatement.label}**")
            sb.appendLine("- **Explanation:** ${ca.selectedStatement.description}")
            if (ca.principalReason.isNotBlank()) sb.appendLine("- **Principal Reason:** ${ca.principalReason}")
            if (ca.strongestUnresolvedObjection.isNotBlank()) sb.appendLine("- **Strongest Unresolved Objection:** ${ca.strongestUnresolvedObjection}")
            if (ca.whatCouldChangeComparison.isNotBlank()) sb.appendLine("- **What Could Alter Comparison:** ${ca.whatCouldChangeComparison}")
            sb.appendLine("- **Anti-Prestige Safeguard:** ${ca.antiPrestigeNotice}")
            sb.appendLine()
        }

        // 9. Cross-Investigation Knowledge Links
        if (dossier.crossInvestigationLinks.isNotEmpty()) {
            sb.appendLine("## 9. CROSS-INVESTIGATION KNOWLEDGE NETWORK")
            dossier.crossInvestigationLinks.forEach { link ->
                sb.appendLine("- **Linked To:** \"${link.targetDossierTitle}\" (`${link.relationshipType.label}`)")
                if (link.explanation.isNotBlank()) {
                    sb.appendLine("  - *Relationship Explanation:* ${link.explanation}")
                }
            }
            sb.appendLine()
        }

        // 10. Investigative Next Steps
        if (dossier.followUpSteps.isNotEmpty() || dossier.unresolvedQuestions.isNotEmpty()) {
            sb.appendLine("## 10. UNRESOLVED QUESTIONS & NEXT STEPS")
            if (dossier.unresolvedQuestions.isNotEmpty()) {
                sb.appendLine("### Open Questions")
                dossier.unresolvedQuestions.forEach { q -> sb.appendLine("- $q") }
                sb.appendLine()
            }
            if (dossier.followUpSteps.isNotEmpty()) {
                sb.appendLine("### Actionable Next Steps")
                dossier.followUpSteps.forEachIndexed { i, s ->
                    val status = if (s.isCompleted) "[COMPLETED]" else "[PENDING]"
                    sb.appendLine("${i + 1}. **$status** ${s.description}")
                    if (s.notes.isNotBlank()) {
                        sb.appendLine("   - *Notes:* ${s.notes}")
                    }
                }
                sb.appendLine()
            }
        }

        // 11. Revision Audit History
        if (dossier.revisionHistory.isNotEmpty()) {
            sb.appendLine("## 11. REVISION AUDIT TRAIL")
            dossier.revisionHistory.forEach { entry ->
                val dateStr = dateFormat.format(Date(entry.timestampEpochMs))
                sb.appendLine("- **$dateStr** [${entry.changeOrigin}]: ${entry.fieldChanged}")
                if (!entry.previousValue.isNullOrBlank()) sb.appendLine("  - *Prior:* ${entry.previousValue}")
                if (!entry.newValue.isNullOrBlank()) sb.appendLine("  - *Updated:* ${entry.newValue}")
            }
            sb.appendLine()
        }

        // 12. AI-Assisted Proposal Audit Log (Unverified Analytical Proposals Only)
        if (dossier.aiProposals.isNotEmpty()) {
            sb.appendLine("## 12. AI-ASSISTED PROPOSAL AUDIT LOG")
            sb.appendLine("> *Note: AI outputs are unverified analytical proposals requiring explicit user review. They never authenticate sources or establish doctrine.*")
            sb.appendLine()
            dossier.aiProposals.forEachIndexed { idx, env ->
                val ts = dateFormat.format(Date(env.timestampEpochMs))
                val modelVer = env.modelVersion?.let { " ($it)" } ?: ""
                sb.appendLine("### Proposal #${idx + 1}: ${env.capability.label} (`${env.reviewState.label}`)")
                sb.appendLine(
                    "- **Provider / Model / Versions:** ${env.modelProvider} · ${env.providerModelIdentifier}$modelVer | " +
                        "Backend: ${env.backendVersion} | Prompt: ${env.promptVersion} | " +
                        "Schema: req v${env.requestSchemaVersion} / resp v${env.responseSchemaVersion} | **Recorded:** $ts"
                )
                sb.appendLine("- **Submitted Input:** ${env.submittedInput}")
                sb.appendLine("- **Main Claim (AI Proposal):** ${env.proposal.mainClaim.statement} (`${env.proposal.mainClaim.provenance.label}`)")
                if (env.userReviewNotes.isNotBlank()) {
                    sb.appendLine("- **User Review Notes:** ${env.userReviewNotes}")
                }
                sb.appendLine()
            }
        }

        return sb.toString()
    }

    // ========================================================================
    // 2. MARKDOWN COMPETING INTERPRETATIONS COMPARISON EXPORT
    // ========================================================================

    fun generateComparisonMarkdown(dossier: InvestigationDossier): String {
        val sb = StringBuilder()
        val createdDate = dateFormat.format(Date(dossier.createdAtEpochMs))

        sb.appendLine("# TRUTH LENS™ MULTI-TRADITION COMPARISON REPORT")
        sb.appendLine("## ${dossier.effectiveTitle}")
        sb.appendLine()
        sb.appendLine("> *\"A fair investigation requires stating competing interpretations at their strongest before drawing conclusions.\"*")
        sb.appendLine()

        // Epistemic Warning Banner
        sb.appendLine("---")
        sb.appendLine("### ⚠️ COMPARATIVE INTEGRITY & NEUTRALITY SAFEGUARD")
        sb.appendLine("- **Investigation Subject:** ${dossier.workingClaimText ?: dossier.originalClaimText}")
        sb.appendLine("- **Evaluation Standard:** Evidential coherence, explanatory scope, and lexical fidelity.")
        sb.appendLine("- **Anti-Prestige Safeguard:** TRUTH LENS™ does not rank traditions by popularity or assign authoritative scores. Citations and historical descriptions are user-recorded and not independently authenticated.")
        sb.appendLine("- **Generated:** $createdDate | **Dossier ID:** `${dossier.id}`")
        sb.appendLine("---")
        sb.appendLine()

        val comparisons = dossier.interpretationComparisons
        if (comparisons.isEmpty() && dossier.competingInterpretationsList.isEmpty()) {
            sb.appendLine("*No competing interpretations have been recorded in this dossier yet.*")
            sb.appendLine()
            return sb.toString()
        }

        // 1. Comparative Matrix
        sb.appendLine("## 1. COMPETING INTERPRETATIONS MATRIX")
        sb.appendLine()

        if (comparisons.isNotEmpty()) {
            comparisons.forEachIndexed { idx, comp ->
                sb.appendLine("### Tradition ${('A'.code + idx).toChar()}: ${comp.title}")
                if (comp.centralInterpretation.isNotBlank()) {
                    sb.appendLine("**Central Thesis:**")
                    sb.appendLine("> ${comp.centralInterpretation}")
                    sb.appendLine()
                }

                if (comp.historicalAttribution != null) {
                    val ha = comp.historicalAttribution
                    sb.appendLine("**Historical & Confessional Attribution:**")
                    sb.appendLine("- **Tradition:** ${ha.traditionCategory.label}")
                    sb.appendLine("- **Key Interpreter/Document:** ${ha.attributedInterpreterOrCommunity}")
                    if (!ha.dateOrPeriod.isNullOrBlank()) sb.appendLine("- **Period/Date:** ${ha.dateOrPeriod}")
                    sb.appendLine("- **Source Examination Status:** `[${ha.sourceExaminationStatus.label}]`")
                    if (ha.isAttributionDisputed) {
                        sb.appendLine("- ⚠️ **ATTRIBUTION DISPUTE WARNING:** ${ha.disputeNotes.ifBlank { "Scholars dispute this attribution" }}")
                    }
                    sb.appendLine()
                }

                sb.appendLine("**Explanatory Scope vs. Difficulties:**")
                sb.appendLine("- **What this interpretation explains well:** ${comp.explanatoryScope.ifBlank { "[NOT SPECIFIED]" }}")
                sb.appendLine("- **Unaddressed textual difficulties / limitations:** ${comp.explanatoryLimitations.ifBlank { "[NOT SPECIFIED]" }}")
                sb.appendLine()

                if (comp.fairSummarySteelman.isNotBlank()) {
                    sb.appendLine("**Fair Steelman Formulation (Defender's Best Case):**")
                    sb.appendLine("> ${comp.fairSummarySteelman}")
                    sb.appendLine()
                }

                if (comp.strongestObjectionToAddress.isNotBlank()) {
                    sb.appendLine("**Primary Objection to Address:**")
                    sb.appendLine("- ${comp.strongestObjectionToAddress}")
                    sb.appendLine()
                }

                if (comp.interpretiveMethods.isNotEmpty()) {
                    sb.appendLine("**Interpretive Operations Utilized:**")
                    comp.interpretiveMethods.forEach { op ->
                        sb.appendLine("- ${op.label} *(${op.stageCategory.label})*")
                    }
                    sb.appendLine()
                }

                sb.appendLine("---")
                sb.appendLine()
            }
        } else {
            // Fallback to Phase 8 competing interpretations list
            dossier.competingInterpretationsList.forEachIndexed { idx, entry ->
                sb.appendLine("### Reading ${idx + 1}: ${entry.title}")
                sb.appendLine("**Core Assertion:** ${entry.assertion}")
                if (entry.reliedEvidence.isNotBlank()) {
                    sb.appendLine("**Relied Evidence:** ${entry.reliedEvidence}")
                }
                if (entry.strongestConsideration.isNotBlank()) {
                    sb.appendLine("**Strongest Consideration:** ${entry.strongestConsideration}")
                }
                if (entry.principalDifficulty.isNotBlank()) {
                    sb.appendLine("**Principal Difficulty:** ${entry.principalDifficulty}")
                }
                sb.appendLine()
            }
        }

        // 2. Comparative Synthesis & Epistemic Verdict
        sb.appendLine("## 2. COMPARATIVE SYNTHESIS & CALIBRATED VERDICT")
        dossier.comparativeAssessment?.let { ca ->
            sb.appendLine("### Assessment Conclusion")
            sb.appendLine("### **${ca.selectedStatement.label}**")
            sb.appendLine("> ${ca.selectedStatement.description}")
            sb.appendLine()
            if (ca.principalReason.isNotBlank()) {
                sb.appendLine("- **Principal Reason:** ${ca.principalReason}")
            }
            if (ca.mostImportantEvidence.isNotBlank()) {
                sb.appendLine("- **Key Evidential Differentiators:** ${ca.mostImportantEvidence}")
            }
            if (ca.strongestUnresolvedObjection.isNotBlank()) {
                sb.appendLine("- **Strongest Unresolved Objection Across Readings:** ${ca.strongestUnresolvedObjection}")
            }
            if (ca.degreeOfUncertainty.isNotBlank()) {
                sb.appendLine("- **Degree of Uncertainty:** ${ca.degreeOfUncertainty}")
            }
            if (ca.whatCouldChangeComparison.isNotBlank()) {
                sb.appendLine("- **Falsification / Alteration Conditions:** ${ca.whatCouldChangeComparison}")
            }
            sb.appendLine()
        } ?: run {
            sb.appendLine("*Comparative assessment not yet finalized. Comparison remains INCOMPLETE.*")
            sb.appendLine()
        }

        return sb.toString()
    }

    // ========================================================================
    // 3. ANDROID NATIVE PDF GENERATION (android.graphics.pdf.PdfDocument)
    // ========================================================================

    fun generateInvestigationPdf(context: Context, dossier: InvestigationDossier, outputFile: File): File {
        val markdown = generateInvestigationMarkdown(dossier)
        renderMarkdownToPdf(markdown, dossier.effectiveTitle, outputFile)
        return outputFile
    }

    fun generateComparisonPdf(context: Context, dossier: InvestigationDossier, outputFile: File): File {
        val markdown = generateComparisonMarkdown(dossier)
        renderMarkdownToPdf(markdown, "Comparative Analysis: ${dossier.effectiveTitle}", outputFile)
        return outputFile
    }

    private fun renderMarkdownToPdf(markdown: String, documentTitle: String, outputFile: File) {
        val pageWidth = 595 // Standard A4 points (72 DPI)
        val pageHeight = 842
        val margin = 40f
        val contentWidth = (pageWidth - (margin * 2)).toInt()

        val pdfDoc = PdfDocument()
        try {
            // Formatting paints
            val textPaint = TextPaint().apply {
                color = Color.rgb(20, 30, 45) // Deep Slate
                textSize = 10f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                isAntiAlias = true
            }

            val h1Paint = TextPaint().apply {
                color = Color.rgb(15, 23, 42) // Dark Navy
                textSize = 16f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                isAntiAlias = true
            }

            val h2Paint = TextPaint().apply {
                color = Color.rgb(30, 58, 138) // Deep Blue
                textSize = 13f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                isAntiAlias = true
            }

            val h3Paint = TextPaint().apply {
                color = Color.rgb(51, 65, 85) // Slate Bold
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }

            val bannerPaint = Paint().apply {
                color = Color.rgb(241, 245, 249) // Slate 100
                style = Paint.Style.FILL
            }

            val bannerBorderPaint = Paint().apply {
                color = Color.rgb(217, 119, 6) // Amber Border
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            }

            val topStartY = margin + 10f
            val maxContentBottom = pageHeight - margin - 18f
            var pageNumber = 1
            var currentPageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            var currentPage = pdfDoc.startPage(currentPageInfo)
            var canvas = currentPage.canvas
            var currentY = topStartY

            fun drawHeaderAndFooter(c: Canvas, pageNum: Int) {
                val footerPaint = TextPaint().apply {
                    color = Color.rgb(100, 116, 139)
                    textSize = 8f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }
                c.drawText("TRUTH LENS™ BEREAN NOTEBOOK — $documentTitle", margin, margin - 15f, footerPaint)
                c.drawText("Page $pageNum · Offline-First Research Dossier · Epistemic Status: PROVISIONAL", margin, pageHeight - margin + 15f, footerPaint)
            }

            fun startNewPage() {
                pdfDoc.finishPage(currentPage)
                pageNumber++
                currentPageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                currentPage = pdfDoc.startPage(currentPageInfo)
                canvas = currentPage.canvas
                currentY = topStartY
                drawHeaderAndFooter(canvas, pageNumber)
            }

            fun ensureSpace(requiredHeight: Float) {
                if (currentY + requiredHeight > maxContentBottom && currentY > topStartY + 1f) {
                    startNewPage()
                }
            }

            fun drawPaginatedText(text: String, paint: TextPaint, width: Int, lineMult: Float, spacingBefore: Float, spacingAfter: Float) {
                if (text.isEmpty()) return
                val fullLayout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, lineMult)
                    .build()

                // If the entire block fits on this page, draw in one pass
                if (currentY + spacingBefore + fullLayout.height <= maxContentBottom) {
                    currentY += spacingBefore
                    fullLayout.draw(canvas, margin, currentY)
                    currentY += fullLayout.height + spacingAfter
                    return
                }

                // If it fits on a fresh page, move to the next page first
                val printableHeight = maxContentBottom - topStartY
                if (fullLayout.height + spacingBefore <= printableHeight) {
                    startNewPage()
                    currentY += spacingBefore
                    fullLayout.draw(canvas, margin, currentY)
                    currentY += fullLayout.height + spacingAfter
                    return
                }

                // Oversized paragraph: split line-by-line across pages without footer overlap
                currentY += spacingBefore
                for (lineIdx in 0 until fullLayout.lineCount) {
                    val lineHeight = (fullLayout.getLineBottom(lineIdx) - fullLayout.getLineTop(lineIdx)).toFloat()
                    ensureSpace(lineHeight)
                    val start = fullLayout.getLineStart(lineIdx)
                    val end = fullLayout.getLineEnd(lineIdx)
                    val lineText = text.substring(start, end)
                    val singleLayout = StaticLayout.Builder.obtain(lineText, 0, lineText.length, paint, width)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .build()
                    singleLayout.draw(canvas, margin, currentY)
                    currentY += lineHeight
                }
                currentY += spacingAfter
            }

            drawHeaderAndFooter(canvas, pageNumber)

            val lines = markdown.lines()
            var i = 0
            while (i < lines.size) {
                val rawLine = lines[i]
                val line = rawLine.trim()

                if (line.isEmpty()) {
                    currentY += 6f
                    if (currentY > maxContentBottom) {
                        startNewPage()
                    }
                    i++
                    continue
                }

                when {
                    line.startsWith("# ") -> {
                        val text = line.removePrefix("# ")
                        drawPaginatedText(text, h1Paint, contentWidth, 1.1f, spacingBefore = 8f, spacingAfter = 6f)
                    }
                    line.startsWith("## ") -> {
                        val text = line.removePrefix("## ")
                        drawPaginatedText(text, h2Paint, contentWidth, 1.05f, spacingBefore = 10f, spacingAfter = 4f)
                    }
                    line.startsWith("### ") -> {
                        val text = line.removePrefix("### ")
                        drawPaginatedText(text, h3Paint, contentWidth, 1.05f, spacingBefore = 6f, spacingAfter = 3f)
                    }
                    line.startsWith("⚠️") || line.contains("RESEARCH INTEGRITY") || line.contains("COMPARATIVE INTEGRITY") -> {
                        val bannerLayout = StaticLayout.Builder.obtain(line, 0, line.length, h3Paint, (contentWidth - 8).coerceAtLeast(100))
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .setLineSpacing(0f, 1.1f)
                            .build()
                        val boxHeight = bannerLayout.height + 8f
                        ensureSpace(boxHeight + 6f)
                        val rect = RectF(margin - 4f, currentY - 2f, margin + contentWidth + 4f, currentY + boxHeight)
                        canvas.drawRoundRect(rect, 4f, 4f, bannerPaint)
                        canvas.drawRoundRect(rect, 4f, 4f, bannerBorderPaint)
                        bannerLayout.draw(canvas, margin, currentY + 2f)
                        currentY += boxHeight + 6f
                    }
                    else -> {
                        drawPaginatedText(line, textPaint, contentWidth, 1.15f, spacingBefore = 0f, spacingAfter = 3f)
                    }
                }
                i++
            }

            pdfDoc.finishPage(currentPage)

            outputFile.parentFile?.mkdirs()
            FileOutputStream(outputFile).use { out ->
                pdfDoc.writeTo(out)
            }
        } catch (e: IllegalStateException) {
            // Native Skia PDF backend is unavailable in headless JVM / Robolectric legacy mode
            renderMarkdownToPdfFallback(markdown, documentTitle, outputFile)
        } catch (e: UnsatisfiedLinkError) {
            renderMarkdownToPdfFallback(markdown, documentTitle, outputFile)
        } finally {
            try {
                pdfDoc.close()
            } catch (_: Exception) {
                // Already closed or uninitialized native pointer
            }
        }
    }

    /**
     * Standards-compliant pure-Kotlin PDF-1.4 paginated document generator used as a safe
     * fallback when the native Android Skia PDF runtime is unavailable (e.g. JVM unit tests).
     */
    private fun renderMarkdownToPdfFallback(markdown: String, documentTitle: String, outputFile: File) {
        fun escapePdfText(input: String): String {
            val ascii = input
                .replace("™", "(TM)")
                .replace("⚠️", "[!]")
                .replace("➔", "->")
                .replace("—", "--")
                .replace("·", "|")
                .replace("“", "\"")
                .replace("”", "\"")
                .replace("’", "'")
                .replace(Regex("[^\\x20-\\x7E]"), " ")
            return ascii
                .replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)")
        }

        fun wrapLine(line: String, maxChars: Int = 88): List<String> {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return listOf("")
            if (trimmed.length <= maxChars) return listOf(trimmed)
            val result = mutableListOf<String>()
            var remaining = trimmed
            while (remaining.length > maxChars) {
                var splitIdx = remaining.lastIndexOf(' ', maxChars)
                if (splitIdx <= 0) splitIdx = maxChars
                result.add(remaining.substring(0, splitIdx).trim())
                remaining = remaining.substring(splitIdx).trim()
            }
            if (remaining.isNotEmpty()) result.add(remaining)
            return result
        }

        val wrappedLines = markdown.lines().flatMap { wrapLine(it) }
        val linesPerPage = 48
        val pages = wrappedLines.chunked(linesPerPage).ifEmpty { listOf(listOf(documentTitle)) }

        val objects = mutableListOf<String>()
        // Object 1: Catalog
        // Object 2: Pages
        // Object 3: Font (Helvetica)
        // Object 4: Bold Font (Helvetica-Bold)
        // Remaining objects: Page + Content stream pairs

        val pageObjectNumbers = mutableListOf<Int>()
        val contentObjectNumbers = mutableListOf<Int>()
        var nextObjNum = 5
        for (idx in pages.indices) {
            pageObjectNumbers.add(nextObjNum++)
            contentObjectNumbers.add(nextObjNum++)
        }

        val kidsRef = pageObjectNumbers.joinToString(" ") { "$it 0 R" }
        objects.add("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")
        objects.add("2 0 obj\n<< /Type /Pages /Kids [ $kidsRef ] /Count ${pages.size} >>\nendobj\n")
        objects.add("3 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n")
        objects.add("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n")

        pages.forEachIndexed { pageIndex, pageLines ->
            val pageObjNum = pageObjectNumbers[pageIndex]
            val contentObjNum = contentObjectNumbers[pageIndex]

            val streamBuilder = StringBuilder()
            streamBuilder.append("BT\n")
            // Header
            streamBuilder.append("/F2 8 Tf 40 815 Td (${escapePdfText("TRUTH LENS(TM) BEREAN NOTEBOOK -- $documentTitle")}) Tj\n")
            var currentY = 785
            pageLines.forEach { raw ->
                val isHeading = raw.startsWith("#")
                val font = if (isHeading) "/F2 11 Tf" else "/F1 9.5 Tf"
                val clean = raw.removePrefix("### ").removePrefix("## ").removePrefix("# ")
                streamBuilder.append("1 0 0 1 40 $currentY Tm $font (${escapePdfText(clean)}) Tj\n")
                currentY -= 15
            }
            // Footer
            streamBuilder.append("1 0 0 1 40 25 Tm /F1 8 Tf (${escapePdfText("Page ${pageIndex + 1} of ${pages.size} | Offline-First Research Dossier | Epistemic Status: PROVISIONAL")}) Tj\n")
            streamBuilder.append("ET\n")

            val streamContent = streamBuilder.toString()
            val streamLength = streamContent.toByteArray(Charsets.US_ASCII).size

            objects.add(
                "$pageObjNum 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] " +
                    "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents $contentObjNum 0 R >>\nendobj\n"
            )
            objects.add(
                "$contentObjNum 0 obj\n<< /Length $streamLength >>\nstream\n$streamContent\nendstream\nendobj\n"
            )
        }

        val pdfBuilder = StringBuilder()
        pdfBuilder.append("%PDF-1.4\n")
        val offsets = mutableListOf<Int>()
        objects.forEach { obj ->
            offsets.add(pdfBuilder.length)
            pdfBuilder.append(obj)
        }
        val xrefOffset = pdfBuilder.length
        pdfBuilder.append("xref\n")
        pdfBuilder.append("0 ${objects.size + 1}\n")
        pdfBuilder.append("0000000000 65535 f \n")
        offsets.forEach { offset ->
            pdfBuilder.append(String.format(Locale.US, "%010d 00000 n \n", offset))
        }
        pdfBuilder.append("trailer\n")
        pdfBuilder.append("<< /Size ${objects.size + 1} /Root 1 0 R >>\n")
        pdfBuilder.append("startxref\n")
        pdfBuilder.append("$xrefOffset\n")
        pdfBuilder.append("%%EOF\n")

        outputFile.parentFile?.mkdirs()
        outputFile.writeBytes(pdfBuilder.toString().toByteArray(Charsets.US_ASCII))
    }
}

private fun StaticLayout.draw(canvas: Canvas, x: Float, y: Float) {
    canvas.save()
    canvas.translate(x, y)
    this.draw(canvas)
    canvas.restore()
}
