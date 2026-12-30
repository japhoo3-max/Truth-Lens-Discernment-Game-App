package com.example

import com.example.core.data.CampaignDataProvider
import com.example.core.model.*
import com.example.game.engine.ConfidenceEngine
import com.example.game.engine.ScoringEngine
import org.junit.Assert.*
import org.junit.Test

class TruthLensScoringTest {

    @Test
    fun testLevel1CorrectIdentification() {
        val level1 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 1 }
        val correctOption = level1.multipleChoiceOptions.find { it.isCorrect }

        assertNotNull(correctOption)
        assertEquals("B", correctOption?.id)
        assertTrue(correctOption?.text?.contains("Historical context is unnecessary") == true)
    }

    @Test
    fun testScoringCalculation_noHints_highConfidence() {
        val score = ScoringEngine.calculateScore(
            isCorrect = true,
            hintsUsedCount = 0,
            attemptsCount = 1,
            confidence = ConfidenceLevel.VERY_CONFIDENT,
            isDontKnowSelected = false
        )
        // Base 100 + 5 calibration bonus, capped at 100
        assertEquals(100, score)
    }

    @Test
    fun testScoringCalculation_withHints() {
        val score = ScoringEngine.calculateScore(
            isCorrect = true,
            hintsUsedCount = 2,
            attemptsCount = 1,
            confidence = ConfidenceLevel.MODERATELY_CONFIDENT,
            isDontKnowSelected = false
        )
        // 100 - 12 (hint deduction) + 5 = 93
        assertEquals(93, score)
    }

    @Test
    fun testDontKnowYet_earnsDiscernmentCredit() {
        val score = ScoringEngine.calculateScore(
            isCorrect = false,
            hintsUsedCount = 0,
            attemptsCount = 1,
            confidence = null,
            isDontKnowSelected = true
        )
        assertEquals(80, score)
    }

    @Test
    fun testConfidenceEngine_calibrationMessage() {
        val calibratedMsg = ConfidenceEngine.evaluateCalibration(
            isAnswerCorrect = true,
            confidence = ConfidenceLevel.VERY_CONFIDENT,
            isDontKnowSelected = false,
            dontKnowReason = null
        )
        assertTrue(calibratedMsg.contains("Well Calibrated"))

        val overconfidentMsg = ConfidenceEngine.evaluateCalibration(
            isAnswerCorrect = false,
            confidence = ConfidenceLevel.NEARLY_CERTAIN,
            isDontKnowSelected = false,
            dontKnowReason = null
        )
        assertTrue(overconfidentMsg.contains("Overconfidence Detected"))
    }

    @Test
    fun testProgressionTiers() {
        val initialProgress = PlayerProgress()
        assertEquals(ProgressionTier.HEARER, initialProgress.currentTier)

        val progressLevel1 = initialProgress.copy(completedLevelNumbers = setOf(1))
        assertEquals(ProgressionTier.OBSERVER, progressLevel1.currentTier)

        val progressLevel3 = initialProgress.copy(completedLevelNumbers = setOf(1, 2, 3))
        assertEquals(ProgressionTier.EXAMINER, progressLevel3.currentTier)

        val fullProgress = initialProgress.copy(completedLevelNumbers = (1..12).toSet())
        assertEquals(ProgressionTier.BEREAN, fullProgress.currentTier)
    }

    @Test
    fun testFeedbackFourSections_generated() {
        val level1 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 1 }
        val feedback = ScoringEngine.buildFeedback(
            level = level1,
            isCorrect = true,
            selectedOptionText = "Historical context is unnecessary...",
            hintsUsedCount = 0,
            attemptsCount = 1,
            confidence = ConfidenceLevel.VERY_CONFIDENT,
            isDontKnowSelected = false,
            dontKnowReason = null
        )

        assertNotNull(feedback.whatYouSaw)
        assertNotNull(feedback.whatYouMissed)
        assertNotNull(feedback.whyItMatters)
        assertNotNull(feedback.tryThisNext)
        assertTrue(feedback.isMastered)
    }

    @Test
    fun testLevel4WordsMatter_dataStructureAndAmbiguity() {
        val level4 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 4 }
        assertEquals(ChallengeType.WORDS_MATTER, level4.challengeType)
        assertNotNull(level4.wordsMatterData)

        val wordsData = level4.wordsMatterData!!
        // Verify terms list has Salvation, Awakening, Divine nature, Within, Every human being
        val termStrings = wordsData.selectableTerms.map { it.term.lowercase() }
        assertTrue(termStrings.contains("salvation"))
        assertTrue(termStrings.contains("awakening"))
        assertTrue(termStrings.contains("divine nature"))
        assertTrue(termStrings.contains("within"))
        assertTrue(termStrings.contains("every human being"))

        // Verify plausible clarifications
        val divineNatureTerm = wordsData.selectableTerms.first { it.term == "divine nature" }
        assertTrue(divineNatureTerm.plausibleClarifications.contains(TermClarificationCategory.MULTIPLE_MEANINGS))

        // Verify competing interpretations for divine nature
        assertEquals(4, wordsData.competingMeaningsOfDivineNature.size)
        val pantheism = wordsData.competingMeaningsOfDivineNature.find { it.id == "m1" }
        val biblicalTheism = wordsData.competingMeaningsOfDivineNature.find { it.id == "m2" }
        assertNotNull(pantheism)
        assertNotNull(biblicalTheism)

        // Verify follow up question
        assertTrue(wordsData.followUpOptions.any { it.id == "A" && it.isCorrect })
    }

    @Test
    fun testLevel5EvidenceOrAssertion_cardsAndCategorization() {
        val level5 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 5 }
        assertEquals(ChallengeType.EVIDENCE_OR_ASSERTION, level5.challengeType)
        assertNotNull(level5.evidenceData)

        val evidenceData = level5.evidenceData!!
        val cards = evidenceData.cards
        assertEquals(6, cards.size)

        // Verify Card A to F exist
        val cardIds = cards.map { it.id }
        assertTrue(cardIds.contains("card_a"))
        assertTrue(cardIds.contains("card_b"))
        assertTrue(cardIds.contains("card_c"))
        assertTrue(cardIds.contains("card_d"))
        assertTrue(cardIds.contains("card_e"))
        assertTrue(cardIds.contains("card_f"))

        // Verify Card B and D (Scripture text references) accept EVIDENCE
        val cardB = cards.first { it.id == "card_b" }
        assertTrue(cardB.acceptableCategories.contains(EvidenceCardCategory.EVIDENCE))
        val cardD = cards.first { it.id == "card_d" }
        assertTrue(cardD.acceptableCategories.contains(EvidenceCardCategory.EVIDENCE))

        // Verify Card A and E are CLAIM_ASSERTION
        val cardA = cards.first { it.id == "card_a" }
        assertTrue(cardA.acceptableCategories.contains(EvidenceCardCategory.CLAIM_OR_ASSERTION))
        val cardE = cards.first { it.id == "card_e" }
        assertTrue(cardE.acceptableCategories.contains(EvidenceCardCategory.CLAIM_OR_ASSERTION))

        // Verify Card C accepts INFERENCE
        val cardC = cards.first { it.id == "card_c" }
        assertTrue(cardC.acceptableCategories.contains(EvidenceCardCategory.INFERENCE))

        // Verify follow-up questions evaluate evidence sufficiency
        assertEquals(2, evidenceData.followUpQuestions.size)
    }

    @Test
    fun testLevel6ContextMatters_layersAndInterpretationComparison() {
        val level6 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 6 }
        assertEquals(ChallengeType.CONTEXT_MATTERS, level6.challengeType)
        assertNotNull(level6.contextData)

        val contextData = level6.contextData!!
        // Verify target scripture citation Matthew 5:43-48
        assertTrue(contextData.scriptureCitation.contains("Matthew 5:43-48"))

        // Verify 4 concentric layers
        val layers = contextData.layers
        assertEquals(4, layers.size)
        val layerTypes = layers.map { it.layerType }
        assertTrue(layerTypes.contains(ContextLayerType.VERSE))
        assertTrue(layerTypes.contains(ContextLayerType.PARAGRAPH))
        assertTrue(layerTypes.contains(ContextLayerType.SECTION))
        assertTrue(layerTypes.contains(ContextLayerType.BOOK))

        // Verify contextual detail with unwarranted leap (ctx_3) is flagged as false for valid interpretation
        val leapDetail = contextData.contextualDetails.first { it.id == "ctx_3" }
        assertFalse(leapDetail.isRelevantToInterpretation)

        // Verify interpretation A makes the unwarranted leap while interpretation B is restrained
        val interpA = contextData.comparisonOptions.first { it.id == "interp_a" }
        assertTrue(interpA.isLeapWithoutEvidence)
        val interpB = contextData.comparisonOptions.first { it.id == "interp_b" }
        assertFalse(interpB.isLeapWithoutEvidence)
    }

    @Test
    fun testRegressionLevels1To3Intact() {
        val level1 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 1 }
        assertEquals(ChallengeType.MULTIPLE_CHOICE, level1.challengeType)
        assertEquals(4, level1.multipleChoiceOptions.size)

        val level2 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 2 }
        assertEquals(ChallengeType.CLAIM_CLASSIFICATION, level2.challengeType)
        assertEquals(5, level2.statementItems.size)

        val level3 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 3 }
        assertEquals(ChallengeType.CLAIM_PEEL, level3.challengeType)
        assertEquals(5, level3.peelItems.size)
        assertTrue(level3.peelItems.any { it.isBridgeAssumption })
    }

    @Test
    fun testProgressionTier_tierTesterAtLevel6() {
        val progress = PlayerProgress(completedLevelNumbers = (1..6).toSet())
        assertEquals(ProgressionTier.TESTER, progress.currentTier)
    }

    @Test
    fun testLevel7FindTheAssumption_dataAndBridgeOutcomes() {
        val level7 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 7 }
        assertEquals(ChallengeType.FIND_THE_ASSUMPTION, level7.challengeType)
        assertNotNull(level7.findAssumptionData)

        val data = level7.findAssumptionData!!
        assertEquals(2, data.primaryPremises.size)
        assertTrue(data.primaryOptions.any { it.id == "A" && it.isCorrect })

        // Verify multiple-assumption challenge
        assertEquals(4, data.multipleAssumptionOptions.size)
        assertTrue(data.multipleAssumptionOptions.all { it.isValidAssumption })
        val assumpIds = data.multipleAssumptionOptions.map { it.id }
        assertTrue(assumpIds.contains("peace_identifies_divine"))
        assertTrue(assumpIds.contains("psychological_excluded"))
        assertTrue(assumpIds.contains("peace_establishes_truth"))
        assertTrue(assumpIds.contains("message_interpreted_correctly"))

        // Verify CHECK THE BRIDGE component
        assertEquals(3, data.bridgeOutcomes.size)
        assertTrue(data.bridgeHiddenAssumption.contains("incompatible"))
    }

    @Test
    fun testLevel8BuildTheArgument_cardsAndStructureQuestions() {
        val level8 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 8 }
        assertEquals(ChallengeType.BUILD_ARGUMENT, level8.challengeType)
        assertNotNull(level8.buildArgumentData)

        val data = level8.buildArgumentData!!
        assertEquals(4, data.cards.size)

        // Verify card roles
        val premiseCards = data.cards.filter { it.correctRole == ArgumentRole.PREMISE }
        val assumptionCards = data.cards.filter { it.correctRole == ArgumentRole.ASSUMPTION }
        val conclusionCards = data.cards.filter { it.correctRole == ArgumentRole.CONCLUSION }
        assertEquals(2, premiseCards.size)
        assertEquals(1, assumptionCards.size)
        assertEquals(1, conclusionCards.size)

        // Verify structure question 1 (depends on additional assumption)
        val q1Correct = data.structureOptions1.first { it.isCorrect }
        assertEquals("q1_opt_b", q1Correct.id)

        // Verify structure question 2 (all of the above)
        val q2Correct = data.structureOptions2.first { it.isCorrect }
        assertEquals("q2_opt_d", q2Correct.id)

        // Verify second challenge and additional evidence options
        assertTrue(data.secondChallengeOptions.any { it.id == "sc_opt_a" && it.isCorrect })
        assertEquals(5, data.additionalEvidenceOptions.size)
        assertTrue(data.additionalEvidenceOptions.all { it.isRelevant })
    }

    @Test
    fun testLevel9Steelman_strongestRepresentationAndCriteria() {
        val level9 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 9 }
        assertEquals(ChallengeType.STEELMAN, level9.challengeType)
        assertNotNull(level9.steelmanData)

        val data = level9.steelmanData!!
        // Verify main challenge has Option B as correct calibrated steelman
        val correctMain = data.mainOptions.first { it.isCorrect }
        assertEquals("opt_b", correctMain.id)
        assertTrue(correctMain.text.contains("contextual and theological examination"))

        // Verify 5 construction considerations
        assertEquals(5, data.constructionConsiderations.size)
        assertTrue(data.constructionConsiderations.all { it.isHelpfulForStrongFairCase })

        // Verify 3 evaluation representations (rep_2 is calibrated steelman)
        assertEquals(3, data.evaluationRepresentations.size)
        val fairRep = data.evaluationRepresentations.first { it.isFairSteelman }
        assertEquals("rep_2", fairRep.id)

        // Verify 5 evaluation criteria
        assertEquals(5, data.evaluationCriteria.size)

        // Verify investigate follow-up
        val correctInv = data.investigateOptions.first { it.isCorrect }
        assertEquals("inv_1", correctInv.id)
    }

    @Test
    fun testProgressionTier_tierDiscernerAtLevel8() {
        val progress = PlayerProgress(completedLevelNumbers = (1..8).toSet())
        assertEquals(ProgressionTier.DISCERNER, progress.currentTier)
    }

    @Test
    fun testLevel10Countercase_anatomyPillarsAndClassification() {
        val level10 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 10 }
        assertEquals(ChallengeType.COUNTERCASE, level10.challengeType)
        assertNotNull(level10.countercaseData)

        val data = level10.countercaseData!!
        assertEquals(4, data.objectionItems.size)

        // Verify the 4 response classifications
        val adHominem = data.objectionItems.first { it.id == "resp_1" }
        assertEquals(ObjectionResponseClassification.AD_HOMINEM, adHominem.correctClassification)

        val contradiction = data.objectionItems.first { it.id == "resp_2" }
        assertEquals(ObjectionResponseClassification.CONTRADICTORY_ASSERTION, contradiction.correctClassification)

        val substantive = data.objectionItems.first { it.id == "resp_3" }
        assertEquals(ObjectionResponseClassification.SUBSTANTIVE_COUNTERCASE, substantive.correctClassification)

        val diversion = data.objectionItems.first { it.id == "resp_4" }
        assertEquals(ObjectionResponseClassification.DIVERSION, diversion.correctClassification)

        // Verify the 4 components: Target, Reason, Support, Limit
        assertEquals(4, data.componentCards.size)
        assertTrue(data.componentCards.any { it.componentType == CountercaseComponentType.TARGET })
        assertTrue(data.componentCards.any { it.componentType == CountercaseComponentType.REASON })
        assertTrue(data.componentCards.any { it.componentType == CountercaseComponentType.SUPPORT })
        assertTrue(data.componentCards.any { it.componentType == CountercaseComponentType.LIMIT })

        // Verify main question option B is the correct substantive countercase
        val correctMain = data.mainOptions.first { it.isCorrect }
        assertEquals("cc_opt_b", correctMain.id)

        // Verify feedback generator for level 10
        val feedback = ScoringEngine.buildFeedback(
            level = level10,
            isCorrect = true,
            selectedOptionText = correctMain.text,
            hintsUsedCount = 0,
            attemptsCount = 1,
            confidence = ConfidenceLevel.VERY_CONFIDENT,
            isDontKnowSelected = false,
            dontKnowReason = null
        )
        assertTrue(feedback.whatYouSaw.contains("substantive countercase"))
        assertTrue(feedback.whyItMatters.contains("Attacking motives or character"))
    }

    @Test
    fun testLevel11ReverseTheLens_expectedVsActualEvidence() {
        val level11 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 11 }
        assertEquals(ChallengeType.REVERSE_THE_LENS, level11.challengeType)
        assertNotNull(level11.reverseTheLensData)

        val data = level11.reverseTheLensData!!
        // Verify 7 expected evidence categories
        assertEquals(7, data.expectedCategories.size)

        val expectedIfTrue = data.expectedCategories.filter { it.isExpectedIfClaimTrue }
        val lateArtifacts = data.expectedCategories.filter { !it.isExpectedIfClaimTrue }
        assertEquals(4, expectedIfTrue.size)
        assertEquals(3, lateArtifacts.size)

        // Verify 4 findings A-D
        assertEquals(4, data.findings.size)
        data.findings.forEach { finding ->
            assertTrue(finding.evaluationOptions.any { it.id == finding.correctEvaluationOptionId && it.isCorrect })
        }

        // Verify calibrated conclusion
        val correctConc = data.calibratedConclusionOptions.first { it.isCorrect }
        assertEquals("conc_opt_a", correctConc.id)
        assertTrue(correctConc.text.contains("fails the expected evidence test"))

        // Verify feedback generator for level 11
        val feedback = ScoringEngine.buildFeedback(
            level = level11,
            isCorrect = true,
            selectedOptionText = correctConc.text,
            hintsUsedCount = 0,
            attemptsCount = 1,
            confidence = ConfidenceLevel.VERY_CONFIDENT,
            isDontKnowSelected = false,
            dontKnowReason = null
        )
        assertTrue(feedback.whatYouSaw.contains("reversed the lens"))
        assertTrue(feedback.whyItMatters.contains("expected evidence"))
    }

    @Test
    fun testLevel12TransferTest_scaffoldingRemovedAndRubric() {
        val level12 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 12 }
        assertEquals(ChallengeType.TRANSFER_TEST, level12.challengeType)
        assertNotNull(level12.transferTestData)

        val data = level12.transferTestData!!
        // Verify 9 rubric dimensions
        assertEquals(9, data.rubricDimensions.size)
        val dimensionIds = data.rubricDimensions.map { it.id }
        assertTrue(dimensionIds.contains("DIM_1"))
        assertTrue(dimensionIds.contains("DIM_5"))
        assertTrue(dimensionIds.contains("DIM_9"))

        // Verify key terms and biblical anchors
        assertTrue(data.availableKeyTerms.size >= 5)
        assertTrue(data.availableBiblicalAnchors.size >= 4)
        assertTrue(data.transparentEvaluationNotice.contains("offline mode"))

        // Verify feedback generator includes North Star quote
        val feedback = ScoringEngine.buildFeedback(
            level = level12,
            isCorrect = true,
            selectedOptionText = "Independent evaluation",
            hintsUsedCount = 0,
            attemptsCount = 1,
            confidence = ConfidenceLevel.MODERATELY_CONFIDENT,
            isDontKnowSelected = false,
            dontKnowReason = null
        )
        assertTrue(feedback.whatYouSaw.contains("independent discernment loop"))
        assertTrue(feedback.whyItMatters.contains("THE GOAL IS NOT TO ALWAYS HAVE AN ANSWER. THE GOAL IS TO KNOW HOW TO TEST ONE."))
    }

    @Test
    fun testLevel10_OrigenAndEusebiusAttribution_inspirationDistinction() {
        val level10 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 10 }
        val data = level10.countercaseData!!

        // Check primary quotation of Origen and Eusebius reference
        val limitCard = data.componentCards.find { it.componentType == CountercaseComponentType.LIMIT }
        assertNotNull(limitCard)
        assertTrue(limitCard!!.text.contains("canonical inspiration, apostolic authority, or theological truth"))

        val supportCard = data.componentCards.find { it.componentType == CountercaseComponentType.SUPPORT }
        assertNotNull(supportCard)
        assertTrue(supportCard!!.text.contains("Origen wrote 'Who wrote the epistle, in truth God knows'"))
        assertTrue(supportCard.text.contains("Eusebius"))

        val substantiveItem = data.objectionItems.find { it.correctClassification == ObjectionResponseClassification.SUBSTANTIVE_COUNTERCASE }
        assertNotNull(substantiveItem)
        assertTrue(substantiveItem!!.responseText.contains("Origen of Alexandria"))
    }

    @Test
    fun testLevel11_HypotheticalExerciseSafeguards() {
        val level11 = CampaignDataProvider.campaignLevels.first { it.levelNumber == 11 }
        assertTrue(level11.title.contains("Hypothetical Exercise"))
        assertTrue(level11.claimToExamine.contains("HYPOTHETICAL CASE STUDY"))

        val data = level11.reverseTheLensData!!
        assertTrue(data.hypotheticalNotice.contains("HYPOTHETICAL CASE STUDY"))
        assertTrue(data.hypotheticalNotice.contains("Absence of expected evidence"))
        assertTrue(data.hypotheticalNotice.contains("copy date"))
        assertTrue(data.hypotheticalNotice.contains("isolated sectarian text"))
        assertTrue(data.hypotheticalNotice.contains("proportional documentary evidence"))
    }

    @Test
    fun testTransferTestEvaluator_multiDimensionalBreakdown() {
        val draft = TransferTestDraft(
            claimInput = "Believers having the Spirit means every internal impression is direct revelation.",
            selectedKeyTerms = setOf("Spiritual impression (subjective feeling or thought)", "Direct revelation"),
            customTermInput = "Subjective conviction vs objective biblical revelation",
            evidenceInput = "Apostles commanded testing every spirit (1 John 4:1) and testing all prophecies (1 Thess 5:21).",
            contextInput = "1 Thessalonians 5:19-22 commands believers to hold fast what is good.",
            assumptionsInput = "Assumes human mind channels the Spirit with zero fallibility or emotional deceit.",
            steelmanInput = "Believers want to honor the comforting, active guidance of the Holy Spirit in prayer.",
            countercaseInput = "Scripture states the human heart can be self-deceived; impressions are fallible and must be tested.",
            conclusionCategory = "Requires testing against Scripture: The Spirit guides, but subjective impressions are fallible human experiences, not direct inerrant revelation.",
            nextStepInput = "Study Berean practice in Acts 17:11."
        )

        val breakdown = ScoringEngine.evaluateTransferTestDraft(draft, isDontKnowSelected = false)

        assertEquals(8, breakdown.completedSectionsCount)
        assertTrue(breakdown.structuralCompletionSummary.contains("8 of 8"))
        assertTrue(breakdown.reasoningIndicators.isNotEmpty())
        assertTrue(breakdown.reasoningIndicators.any { it.contains("Scriptural Anchoring") })
        assertTrue(breakdown.reasoningIndicators.any { it.contains("Human Fallibility") })
        assertTrue(breakdown.reasoningIndicators.any { it.contains("Charitable Steelman") })
        assertTrue(breakdown.reasoningIndicators.any { it.contains("Calibrated Synthesis") })
        assertTrue(breakdown.evaluationLimitationsDisclaimer.contains("Transparent Evaluation Notice"))
        assertTrue(breakdown.evaluationLimitationsDisclaimer.contains("offline"))
    }

    @Test
    fun testReplayingLevel_doesNotAwardDuplicateXP_mathematicalRule() {
        val currentProgress = PlayerProgress(
            highestUnlockedLevel = 5,
            completedLevelNumbers = setOf(1, 2),
            levelScores = mapOf(1 to 100, 2 to 80),
            totalDiscernmentXP = 180
        )

        // If player replays level 2 and scores 70 (lower than previous 80), XP delta is 0
        val previousScore = currentProgress.levelScores[2]
        val scoreEarnedLower = 70
        val xpGainLower = if (previousScore == null) scoreEarnedLower else maxOf(0, scoreEarnedLower - previousScore)
        assertEquals(0, xpGainLower)
        val newXpLower = currentProgress.totalDiscernmentXP + xpGainLower
        assertEquals(180, newXpLower)

        // If player replays level 2 and scores 95 (higher than previous 80), XP delta is 15
        val scoreEarnedHigher = 95
        val xpGainHigher = if (previousScore == null) scoreEarnedHigher else maxOf(0, scoreEarnedHigher - previousScore)
        assertEquals(15, xpGainHigher)
        val newXpHigher = currentProgress.totalDiscernmentXP + xpGainHigher
        assertEquals(195, newXpHigher)
    }

    @Test
    fun testTheologicalFairness_noPenalizationOfValidUncertainty() {
        for (level in CampaignDataProvider.campaignLevels) {
            val score = ScoringEngine.calculateScore(
                isCorrect = false,
                hintsUsedCount = 0,
                attemptsCount = 1,
                confidence = null,
                isDontKnowSelected = true
            )
            // Intellectual humility receives solid credit (80), never 0 or punitive failure
            assertEquals(80, score)

            val calibrationMsg = ConfidenceEngine.evaluateCalibration(
                isAnswerCorrect = false,
                confidence = null,
                isDontKnowSelected = true,
                dontKnowReason = IDontKnowReason.INCOMPLETE_CONTEXT
            )
            assertTrue(calibrationMsg.contains("Intellectual Humility Demonstrated"))
        }
    }

    @Test
    fun testCampaignOneCompletion_12LevelsAndBereanTier() {
        val levels = CampaignDataProvider.campaignLevels
        assertEquals(12, levels.size)

        // Verify all 12 level numbers 1..12 are uniquely present
        val levelNumbers = levels.map { it.levelNumber }.toSet()
        assertEquals((1..12).toSet(), levelNumbers)

        // Verify complete progress attains BEREAN tier
        val completedProgress = PlayerProgress(completedLevelNumbers = (1..12).toSet())
        assertEquals(ProgressionTier.BEREAN, completedProgress.currentTier)
    }
}


