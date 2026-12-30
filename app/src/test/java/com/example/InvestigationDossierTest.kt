package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.InvestigationHandoffService
import com.example.core.data.InvestigationHandoffServiceImpl
import com.example.core.data.TruthLensRepository
import com.example.core.model.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InvestigationDossierTest {

    private lateinit var handoffService: InvestigationHandoffService
    private lateinit var repository: TruthLensRepository
    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        repository = TruthLensRepository(context)
        handoffService = InvestigationHandoffServiceImpl()
    }

    @Test
    fun testOriginalClaimPreservationExact() {
        val originalClaim = "Because Christians have the Holy Spirit, every spiritual impression a Christian receives should be treated as God's direct revelation."
        val draft = TransferTestDraft(
            claimInput = originalClaim,
            selectedKeyTerms = setOf("Holy Spirit", "spiritual impression", "direct revelation"),
            customTermInput = "inner prompting",
            evidenceInput = "Subjective experience; 1 Cor 2:12",
            contextInput = "1 Thessalonians 5:20-21 commands testing prophesies",
            assumptionsInput = "Assumes the Holy Spirit speaks exclusively through unmediated subjective impressions",
            steelmanInput = "Believers desire prompt sensitivity to the Holy Spirit's guidance",
            countercaseInput = "Human emotions and thoughts can easily be confused with divine speech",
            conclusionCategory = "Requires Nuance",
            nextStepInput = "Examine 1 John 4:1 on testing the spirits"
        )

        val feedback = FeedbackResult(
            whatYouSaw = "Clear identification of the central claim",
            whatYouMissed = "Could explore historical analogies",
            whyItMatters = "Testing impressions protects against presumption",
            tryThisNext = "Study 1 Thessalonians 5:21",
            scoreEarned = 92,
            isMastered = true,
            transferBreakdown = TransferTestEvaluationBreakdown(
                completedSectionsCount = 8,
                structuralCompletionSummary = "All 8 core transfer dimensions addressed with depth",
                reasoningIndicators = listOf("Distinguished text from impression", "Steelman articulated fairly"),
                evaluationLimitationsDisclaimer = "Evaluates discernment structure, not divine speech",
                selfCalibrationFeedback = "High confidence matched rigorous analytical output"
            )
        )

        val dossier = handoffService.prepareDossierFromTransferDraft(
            draft = draft,
            levelNumber = 12,
            feedback = feedback,
            confidence = ConfidenceLevel.VERY_CONFIDENT
        )

        // Exact claim wording must be preserved without alteration or trimming
        assertEquals(originalClaim, dossier.originalClaimText)
        assertEquals("1.0.0", dossier.schemaVersion)
        assertEquals(12, dossier.sourceLevelNumber)
        assertFalse(dossier.isFromUnfinishedDraft)
    }

    @Test
    fun testMissingOptionalFieldsHandledWithoutFabrication() {
        // Player only entered a claim and nothing else
        val minimalDraft = TransferTestDraft(
            claimInput = "God promises every believer material wealth.",
            selectedKeyTerms = emptySet(),
            customTermInput = "",
            evidenceInput = "",
            contextInput = "",
            assumptionsInput = "",
            steelmanInput = "",
            countercaseInput = "",
            conclusionCategory = "",
            nextStepInput = ""
        )

        val dossier = handoffService.prepareDossierFromTransferDraft(
            draft = minimalDraft,
            levelNumber = 12,
            feedback = null
        )

        // Verifies no fabricated answers were injected
        assertTrue("Terms should be empty when unsupplied", dossier.keyTermsToDefine.isEmpty())
        assertTrue("Evidence should be empty when unsupplied", dossier.evidenceToExamine.isEmpty())
        assertTrue("Context should be empty when unsupplied", dossier.contextualQuestions.isEmpty())
        assertTrue("Assumptions should be empty when unsupplied", dossier.identifiedAssumptions.isEmpty())
        assertNull("Steelman should be null when unsupplied", dossier.strongestSupportingArgument)
        assertNull("Countercase should be null when unsupplied", dossier.strongestCounterargument)
        assertNull("Game feedback should be null when feedback is omitted", dossier.gameGeneratedFeedback)
        assertNull("Conclusion should be null when omitted", dossier.provisionalConclusion)
        assertTrue(dossier.isFromUnfinishedDraft)

        val humanReadable = handoffService.formatHumanReadableExport(dossier)
        // Check that absent fields explicitly say [None supplied by player]
        assertTrue(humanReadable.contains("[None supplied by player]"))
    }

    @Test
    fun testProvenanceClassificationIsolation() {
        val draft = TransferTestDraft(
            claimInput = "Suffering always results from personal sin.",
            selectedKeyTerms = setOf("Suffering", "Personal sin"),
            customTermInput = "",
            evidenceInput = "John 9:1-3 shows this is not always true",
            contextInput = "Job 1-2 shows innocent suffering",
            assumptionsInput = "Moral cause-and-effect operates mechanically in every case",
            steelmanInput = "Galatians 6:7 states a person reaps what they sow",
            countercaseInput = "Jesus explicitly rejected this assumption in John 9:3 and Luke 13:1-5",
            conclusionCategory = "Demonstrated False",
            nextStepInput = "Study the Book of Job and John 9"
        )

        val feedback = FeedbackResult(
            whatYouSaw = "Accurate counter-examples cited",
            whatYouMissed = "Could discuss redemptive suffering in Romans 8",
            whyItMatters = "Prevents false guilt and theological cruelty",
            tryThisNext = "Compare Job 42 with John 9",
            scoreEarned = 96,
            isMastered = true,
            transferBreakdown = TransferTestEvaluationBreakdown(
                completedSectionsCount = 8,
                structuralCompletionSummary = "Exemplary transfer depth",
                reasoningIndicators = listOf("Canonical counter-examples", "Clear premise challenge"),
                evaluationLimitationsDisclaimer = "Evaluates discernment structure",
                selfCalibrationFeedback = "Well-calibrated"
            )
        )

        val dossier = handoffService.prepareDossierFromTransferDraft(
            draft = draft,
            levelNumber = 12,
            feedback = feedback,
            confidence = ConfidenceLevel.VERY_CONFIDENT
        )

        // Player entries have PLAYER_INPUT provenance
        dossier.keyTermsToDefine.forEach {
            assertEquals(DossierProvenanceType.PLAYER_INPUT, it.provenance)
        }
        dossier.evidenceToExamine.forEach {
            assertEquals(DossierProvenanceType.PLAYER_INPUT, it.provenance)
            assertFalse("Player citation must NOT be auto-verified", it.isVerified)
        }
        dossier.identifiedAssumptions.forEach {
            assertEquals(DossierProvenanceType.PLAYER_INPUT, it.provenance)
        }
        assertNotNull(dossier.strongestSupportingArgument)
        assertEquals(DossierProvenanceType.PLAYER_INPUT, dossier.strongestSupportingArgument?.provenance)

        // Game feedback is isolated in gameGeneratedFeedback with game score
        assertNotNull(dossier.gameGeneratedFeedback)
        assertEquals(96, dossier.gameScoreMetadata?.scoreEarned)
        assertTrue(dossier.gameScoreMetadata?.isMastered == true)
    }

    @Test
    fun testProvisionalConclusionPreservation() {
        val draft = TransferTestDraft(
            claimInput = "Tithing 10% of gross income is strictly mandated for New Testament Christians.",
            conclusionCategory = "Requires Nuance",
            nextStepInput = "Compare Melchizedek, Levitical tithes, and 2 Cor 9:7 cheerful giving."
        )

        val dossier = handoffService.prepareDossierFromTransferDraft(
            draft = draft,
            levelNumber = 12,
            feedback = null,
            confidence = ConfidenceLevel.MODERATELY_CONFIDENT
        )

        // Provisional conclusion must be marked provisional
        assertNotNull(dossier.provisionalConclusion)
        val conclusion = dossier.provisionalConclusion!!
        assertTrue("Conclusion must be explicitly provisional", conclusion.isProvisional)
        assertEquals("Requires Nuance", conclusion.verdictText)
        assertEquals(ConfidenceLevel.MODERATELY_CONFIDENT, conclusion.confidenceRating)
        assertEquals(DossierProvenanceType.PLAYER_INPUT, conclusion.provenance)
    }

    @Test
    fun testUnverifiedPlayerCitationNotMarkedVerified() {
        val draft = TransferTestDraft(
            claimInput = "Test claim",
            evidenceInput = "Genesis 1:1, Romans 8:28"
        )

        val dossier = handoffService.prepareDossierFromTransferDraft(
            draft = draft,
            levelNumber = 12,
            feedback = null
        )
        val evidenceItem = dossier.evidenceToExamine.first()

        assertFalse("Player citations must never be marked verified automatically", evidenceItem.isVerified)
        val exportText = handoffService.formatHumanReadableExport(dossier)
        assertTrue(exportText.contains("Verified: false"))
    }

    @Test
    fun testDossierJsonSerializationAndDeserialization() {
        val draft = TransferTestDraft(
            claimInput = "Because Christians have the Holy Spirit, every impression is divine.",
            selectedKeyTerms = setOf("Holy Spirit", "impression"),
            customTermInput = "inner voice",
            evidenceInput = "Subjective feeling; 1 Cor 2",
            contextInput = "1 John 4:1 commands testing spirits",
            assumptionsInput = "Impression equals revelation",
            steelmanInput = "God does guide believers",
            countercaseInput = "Jeremiah 17:9 warns heart is deceitful",
            conclusionCategory = "Requires Nuance",
            nextStepInput = "Check 1 Thess 5:19-22"
        )

        val feedback = FeedbackResult(
            whatYouSaw = "Strong grasp of testing requirement",
            whatYouMissed = "Could explore historical analogies",
            whyItMatters = "Prevents deception",
            tryThisNext = "Test against scripture",
            scoreEarned = 90,
            isMastered = true
        )

        val originalDossier = handoffService.prepareDossierFromTransferDraft(
            draft = draft,
            levelNumber = 12,
            feedback = feedback,
            confidence = ConfidenceLevel.VERY_CONFIDENT
        )
        val json = handoffService.exportToJson(originalDossier)

        assertNotNull(json)
        assertTrue(json.contains("Because Christians have the Holy Spirit"))
        assertTrue(json.contains("\"schemaVersion\": \"1.0.0\""))

        val deserializedDossier = handoffService.importFromJson(json)
        assertNotNull(deserializedDossier)
        assertEquals(originalDossier.id, deserializedDossier?.id)
        assertEquals(originalDossier.originalClaimText, deserializedDossier?.originalClaimText)
        assertEquals(originalDossier.provisionalConclusion?.isProvisional, deserializedDossier?.provisionalConclusion?.isProvisional)
        assertEquals(originalDossier.evidenceToExamine.size, deserializedDossier?.evidenceToExamine?.size)
        assertEquals(originalDossier.gameScoreMetadata?.scoreEarned, deserializedDossier?.gameScoreMetadata?.scoreEarned)
    }

    @Test
    fun testHumanReadableExportContainsAll15Headings() {
        val draft = TransferTestDraft(
            claimInput = "Faith guarantees immunity to disease.",
            selectedKeyTerms = setOf("Faith", "Immunity"),
            evidenceInput = "James 5:14-15 prayer of faith",
            contextInput = "Paul left Trophimus sick at Miletus (2 Tim 4:20)",
            assumptionsInput = "Healing is always guaranteed unconditionally in this life",
            steelmanInput = "Jesus healed many who came to Him",
            countercaseInput = "Paul had a thorn in the flesh (2 Cor 12:7-9)",
            conclusionCategory = "Demonstrated False",
            nextStepInput = "Examine theology of the cross and 2 Cor 12"
        )

        val dossier = handoffService.prepareDossierFromTransferDraft(
            draft = draft,
            levelNumber = 12,
            feedback = null
        )
        val formatted = handoffService.formatHumanReadableExport(dossier)

        // Must contain structured headings
        assertTrue(formatted.contains("1. DOSSIER METADATA & PROVENANCE"))
        assertTrue(formatted.contains("2. ORIGINAL CLAIM"))
        assertTrue(formatted.contains("3. DEFINITIONS REQUIRING CLARIFICATION"))
        assertTrue(formatted.contains("4. EVIDENCE TO INVESTIGATE"))
        assertTrue(formatted.contains("5. RELEVANT CONTEXT & PASSAGES"))
        assertTrue(formatted.contains("6. IDENTIFIED ASSUMPTIONS"))
        assertTrue(formatted.contains("7. STRONGEST SUPPORTING ARGUMENT (STEELMAN)"))
        assertTrue(formatted.contains("8. STRONGEST COUNTERARGUMENT (COUNTERCASE)"))
        assertTrue(formatted.contains("9. PROVISIONAL CONCLUSION & UNCERTAINTY"))
        assertTrue(formatted.contains("10. NEXT INVESTIGATIVE STEPS"))
        assertTrue(formatted.contains("11. UNRESOLVED QUESTIONS"))
        assertTrue(formatted.contains("12. GAME SCORING & EVALUATION PROVENANCE"))
        assertTrue(formatted.contains("13. EDUCATIONAL AND THEOLOGICAL NOTICE"))
        assertTrue(formatted.contains("14. PROVENANCE DISTINCTION"))
        assertTrue(formatted.contains("15. DEEP LENS™ HANDOFF READINESS"))

        // Educational notice and core motto must be present
        assertTrue(formatted.contains("THE GOAL IS NOT TO ALWAYS HAVE AN ANSWER. THE GOAL IS TO KNOW HOW TO TEST ONE."))
    }

    @Test
    fun testValidationResult() {
        val validDraft = TransferTestDraft(
            claimInput = "Valid claim text",
            conclusionCategory = "Provisionally Supported",
            evidenceInput = "Observational evidence"
        )
        val validDossier = handoffService.prepareDossierFromTransferDraft(
            draft = validDraft,
            levelNumber = 12,
            feedback = null
        )
        val validResult = handoffService.validateDossier(validDossier)
        assertTrue("Valid dossier must pass validation", validResult.isValid)
        assertTrue(validResult.issues.isEmpty())

        val invalidDossier = validDossier.copy(originalClaimText = "")
        val invalidResult = handoffService.validateDossier(invalidDossier)
        assertFalse("Empty claim must fail validation", invalidResult.isValid)
        assertTrue(invalidResult.issues.any { it.contains("claim text cannot be empty") })
    }

    @Test
    fun testDemonstrationDossierContractConforms() {
        val demoJson = DeepLensContract.DEMONSTRATION_DOSSIER_JSON
        val dossier = handoffService.importFromJson(demoJson)
        assertNotNull("Demonstration dossier JSON must parse successfully", dossier)

        dossier?.let {
            val validation = handoffService.validateDossier(it)
            assertTrue("Demonstration dossier must be fully valid: ${validation.issues}", validation.isValid)
            assertEquals("Because Christians have the Holy Spirit, every spiritual impression a Christian receives should be treated as God's direct revelation.", it.originalClaimText)
            assertNotNull(it.provisionalConclusion)
            assertTrue("Demonstration conclusion must be provisional", it.provisionalConclusion!!.isProvisional)
            assertTrue(it.provisionalConclusion!!.verdictText.contains("Requires testing against Scripture"))
            assertEquals(12, it.sourceLevelNumber)
            assertEquals("learn_to_see", it.sourceCampaignId)
            assertEquals(DossierProvenanceType.PLAYER_INPUT, it.keyTermsToDefine.first().provenance)
        }
    }

    @Test
    fun testRepositoryDossierPersistence() {
        val sampleJson = "{\"id\": \"test-id-123\", \"schemaVersion\": \"1.0.0\"}"
        repository.saveLatestDossierJson(sampleJson)

        val retrieved = repository.loadLatestDossierJson()
        assertEquals(sampleJson, retrieved)

        repository.clearLatestDossier()
        val afterClear = repository.loadLatestDossierJson()
        assertNull(afterClear)
    }
}
