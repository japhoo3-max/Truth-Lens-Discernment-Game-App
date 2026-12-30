package com.example.game.engine

import com.example.core.model.*

object ConfidenceEngine {

    fun evaluateCalibration(
        isAnswerCorrect: Boolean,
        confidence: ConfidenceLevel?,
        isDontKnowSelected: Boolean,
        dontKnowReason: IDontKnowReason?
    ): String {
        if (isDontKnowSelected) {
            return "Intellectual Humility Demonstrated: Choosing '${dontKnowReason?.label ?: "I don't know yet"}' recognizes that discernment requires sufficient evidence before making a dogmatic judgment."
        }

        if (confidence == null) {
            return "Consider rating your confidence next time to train calibrated conviction."
        }

        return when {
            isAnswerCorrect && (confidence == ConfidenceLevel.VERY_CONFIDENT || confidence == ConfidenceLevel.NEARLY_CERTAIN) ->
                "Well Calibrated: Your high confidence was grounded in sound identification of the proposition and premises."

            isAnswerCorrect && (confidence == ConfidenceLevel.VERY_UNCERTAIN || confidence == ConfidenceLevel.SOMEWHAT_UNCERTAIN) ->
                "Underestimating Your Reasoning: Your discernment was accurate! As you practice, trust your growing ability to test claims."

            !isAnswerCorrect && (confidence == ConfidenceLevel.NEARLY_CERTAIN || confidence == ConfidenceLevel.VERY_CONFIDENT) ->
                "Overconfidence Detected: Your confidence was high, but the argument contained subtle assumptions that eluded your first pass. True discernment pairs conviction with humble re-testing."

            else ->
                "Balanced Assessment: You held a measured stance while testing this claim. That posture prevents rushed conclusions."
        }
    }
}

object ScoringEngine {

    fun calculateScore(
        isCorrect: Boolean,
        hintsUsedCount: Int,
        attemptsCount: Int,
        confidence: ConfidenceLevel?,
        isDontKnowSelected: Boolean
    ): Int {
        if (isDontKnowSelected) {
            // Earns solid discernment credit for appropriate humility
            return 80 - (hintsUsedCount * 5)
        }

        if (!isCorrect) {
            return maxOf(25, 40 - (attemptsCount * 5))
        }

        var baseScore = 100

        // Modest hint deduction: Hint 1 = -5, Hint 2 = -10, Hint 3 = -15
        val hintDeduction = when (hintsUsedCount) {
            0 -> 0
            1 -> 5
            2 -> 12
            else -> 20
        }
        baseScore -= hintDeduction

        // Attempt deductions: first try = no deduction
        if (attemptsCount > 1) {
            baseScore -= ((attemptsCount - 1) * 8)
        }

        // Calibration bonus
        if (confidence != null && (confidence == ConfidenceLevel.MODERATELY_CONFIDENT || confidence == ConfidenceLevel.VERY_CONFIDENT)) {
            baseScore += 5
        }

        return baseScore.coerceIn(30, 100)
    }

    fun evaluateTransferTestDraft(
        draft: TransferTestDraft?,
        isDontKnowSelected: Boolean
    ): TransferTestEvaluationBreakdown {
        if (draft == null) {
            return TransferTestEvaluationBreakdown(
                completedSectionsCount = 0,
                structuralCompletionSummary = "0 of 8 investigation sections completed.",
                reasoningIndicators = emptyList(),
                evaluationLimitationsDisclaimer = "Transparent Evaluation Notice: Offline evaluation assesses structural completeness and observable discernment markers, not spiritual authority.",
                selfCalibrationFeedback = "Submit an entry to evaluate calibration."
            )
        }

        var completedCount = 0
        if (draft.claimInput.isNotBlank()) completedCount++
        if (draft.selectedKeyTerms.isNotEmpty() || draft.customTermInput.isNotBlank()) completedCount++
        if (draft.evidenceInput.isNotBlank()) completedCount++
        if (draft.contextInput.isNotBlank()) completedCount++
        if (draft.assumptionsInput.isNotBlank()) completedCount++
        if (draft.steelmanInput.isNotBlank()) completedCount++
        if (draft.countercaseInput.isNotBlank()) completedCount++
        if (draft.conclusionCategory.isNotBlank()) completedCount++

        val indicators = mutableListOf<String>()
        val combinedText = "${draft.claimInput} ${draft.customTermInput} ${draft.evidenceInput} ${draft.contextInput} ${draft.assumptionsInput} ${draft.steelmanInput} ${draft.countercaseInput} ${draft.nextStepInput}".lowercase()

        if (combinedText.contains("scripture") || combinedText.contains("bible") || combinedText.contains("thess") || combinedText.contains("john") || combinedText.contains("acts")) {
            indicators.add("Scriptural Anchoring: Grounded evaluation in biblical texts (e.g. 1 Thess 5:21, 1 John 4:1)")
        }
        if (combinedText.contains("fallib") || combinedText.contains("deceit") || combinedText.contains("distort") || combinedText.contains("subjective") || combinedText.contains("mind") || combinedText.contains("heart")) {
            indicators.add("Human Fallibility Recognized: Distinguished fallible human impressions from inerrant revelation")
        }
        if (combinedText.contains("test") || combinedText.contains("examine") || combinedText.contains("weigh") || combinedText.contains("check")) {
            indicators.add("Apostolic Testing Duty: Affirmed the biblical mandate to test all claims rather than accepting impressions uncritically")
        }
        if (combinedText.contains("comfort") || combinedText.contains("guide") || combinedText.contains("lead") || combinedText.contains("presence") || combinedText.contains("prayer") || combinedText.contains("holy spirit")) {
            indicators.add("Charitable Steelman: Honored the legitimate work, comfort, and presence of the Holy Spirit in prayer")
        }
        if (draft.conclusionCategory.contains("Requires testing", ignoreCase = true)) {
            indicators.add("Calibrated Synthesis: Selected nuanced, non-binary verdict balancing divine guidance with scriptural testing")
        }

        val selfCal = if (isDontKnowSelected) {
            "Demonstrated commendable intellectual humility by acknowledging uncertainty prior to thorough personal biblical study."
        } else {
            "Maintained measured confidence while testing claims against Scripture and reason."
        }

        return TransferTestEvaluationBreakdown(
            completedSectionsCount = completedCount,
            structuralCompletionSummary = "$completedCount of 8 investigation sections completed.",
            reasoningIndicators = indicators,
            evaluationLimitationsDisclaimer = "Transparent Evaluation Notice: This assessment is conducted locally offline using structural completeness criteria and observable discernment indicators. It cannot evaluate subjective spiritual intent or doctrinal authority.",
            selfCalibrationFeedback = selfCal
        )
    }

    fun buildFeedback(
        level: LevelDefinition,
        isCorrect: Boolean,
        selectedOptionText: String,
        hintsUsedCount: Int,
        attemptsCount: Int,
        confidence: ConfidenceLevel?,
        isDontKnowSelected: Boolean,
        dontKnowReason: IDontKnowReason?,
        transferDraft: TransferTestDraft? = null
    ): FeedbackResult {
        val score = calculateScore(isCorrect, hintsUsedCount, attemptsCount, confidence, isDontKnowSelected)
        val calibrationMessage = ConfidenceEngine.evaluateCalibration(
            isAnswerCorrect = isCorrect,
            confidence = confidence,
            isDontKnowSelected = isDontKnowSelected,
            dontKnowReason = dontKnowReason
        )

        return when (level.levelNumber) {
            1 -> {
                if (isCorrect) {
                    FeedbackResult(
                        whatYouSaw = "You identified the exact proposition being argued: that historical context is rendered unnecessary by spiritual illumination.",
                        whatYouMissed = if (hintsUsedCount > 0) "You relied on hints to isolate the operative directive, but successfully recognized it on inspection." else "No significant gap! You bypassed the distracting background topics.",
                        whyItMatters = "Conclusions can appear authoritative, but before you can test whether an idea is true, you must know what is being asserted versus what is merely assumed or mentioned.",
                        tryThisNext = "When hearing a sermon or teaching, immediately summarize in one sentence: 'What exact proposition is this speaker asking me to believe?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = score >= 85,
                        learningPoint = level.learningPoint
                    )
                } else {
                    FeedbackResult(
                        whatYouSaw = "You focused on a familiar theological subject ($selectedOptionText) mentioned in the passage.",
                        whatYouMissed = "The speaker's distinct argumentative thesis. Mentioning the Holy Spirit or Scripture does not make them the core point being argued.",
                        whyItMatters = "People often agree with a speaker because they hear orthodox words, without realizing the speaker is arguing for an unbiblical or harmful directive.",
                        tryThisNext = "Look for the cause-and-effect bridge: 'Because [Reason], you should [Directive].' What is the directive?",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = false,
                        learningPoint = level.learningPoint
                    )
                }
            }

            2 -> {
                if (isCorrect) {
                    FeedbackResult(
                        whatYouSaw = "You distinguished between empirical claims, subjective opinions, textual observations, inquiries, and logical inferences.",
                        whatYouMissed = "You successfully navigated the subtleties without confusing aesthetic preference with historical evidence.",
                        whyItMatters = "Treating opinions as claims creates endless tribal division; treating claims as mere opinions prevents holding fast to historical truth.",
                        tryThisNext = "When someone states 'Traditional worship is more godly', ask: Is that an observation of Scripture, or a personal opinion/preference?",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = score >= 85,
                        learningPoint = level.learningPoint
                    )
                } else {
                    FeedbackResult(
                        whatYouSaw = "You recognized that the statements addressed biblical and spiritual topics.",
                        whatYouMissed = "The category distinction between what is directly documented (Observation) versus what is an aesthetic preference (Opinion) or deduction (Inference).",
                        whyItMatters = "Different statements require fundamentally different evaluation metrics. You cannot disprove an opinion with manuscript evidence, nor can you validate a factual claim by personal feelings.",
                        tryThisNext = "Ask for each statement: 'Could an archaeological discovery or textual manuscript prove or disprove this?' If yes, it's a claim or observation.",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = false,
                        learningPoint = level.learningPoint
                    )
                }
            }

            3 -> {
                if (isCorrect) {
                    FeedbackResult(
                        whatYouSaw = "You peeled the composite layers and located the hidden bridge assumption: that divine love and divine judgment are mutually incompatible.",
                        whatYouMissed = "You saw right through the apparent simplicity of the claim and evaluated the unspoken bridge.",
                        whyItMatters = "Arguments that urge believers to discard biblical passages rarely reject God outright; instead, they pit one attribute of God against another using an unstated premise.",
                        tryThisNext = "Whenever someone says 'Because God is X, we must reject Y', ask: 'Why can't God be both X and Y in perfect holiness?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = score >= 85,
                        learningPoint = level.learningPoint
                    )
                } else {
                    FeedbackResult(
                        whatYouSaw = "You identified the explicit premises regarding Jesus' revelation and Old Testament judgment.",
                        whatYouMissed = "The unstated bridge premise. The conclusion does not follow from the premises unless you assume love and righteous judgment cannot coexist.",
                        whyItMatters = "Deconstructionist arguments depend heavily on unstated modern assumptions about love that contradict the biblical definition of holiness and justice.",
                        tryThisNext = "Always ask: 'What must be assumed for this conclusion to follow from this premise?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = false,
                        learningPoint = level.learningPoint
                    )
                }
            }

            4 -> {
                if (isCorrect) {
                    FeedbackResult(
                        whatYouSaw = "You recognized that expressions like 'Salvation', 'Awakening', and 'Divine nature' carry multiple competing theological meanings, and that the claim alone does not establish which definition is intended.",
                        whatYouMissed = if (hintsUsedCount > 0) "You utilized hints to isolate the ambiguous vocabulary, but successfully identified that the claim lacks sufficient precision on its own." else "You resisted the trap of assuming a familiar Christian word guarantees historical Christian meaning.",
                        whyItMatters = "Shared vocabulary does not guarantee shared meaning. Redefining biblical terms allows contradictory worldviews to appear orthodox while teaching something completely different.",
                        tryThisNext = "Whenever a speaker uses familiar terms like 'salvation' or 'grace', ask: 'What does this word mean here, and does the rest of their teaching support that definition?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = score >= 85,
                        learningPoint = level.learningPoint
                    )
                } else {
                    FeedbackResult(
                        whatYouSaw = "You engaged with the spiritual terms in the claim ($selectedOptionText).",
                        whatYouMissed = "The deep ambiguity in key terms like 'divine nature' and 'salvation'. The wording alone cannot prove whether the speaker intends orthodox Christian creaturehood, covenantal participation, or pantheistic/gnostic self-awakening.",
                        whyItMatters = "Allowing undefined terms to slip past your discernment lens permits false conclusions to masquerade as truth without ever being tested.",
                        tryThisNext = "Ask: 'Could two people read this sentence and arrive at opposite theological conclusions?' If yes, define the terms before judging the conclusion.",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = false,
                        learningPoint = level.learningPoint
                    )
                }
            }

            5 -> {
                if (isCorrect) {
                    FeedbackResult(
                        whatYouSaw = "You distinguished between checkable textual evidence (Cards B & D), broad claims/assertions (Cards A & E), deductive inferences (Card C), and discernment methodology (Card F).",
                        whatYouMissed = "You recognized that inspecting a real scripture passage (like Matthew 5:44) does not automatically validate a speaker's broad theological conclusion.",
                        whyItMatters = "An assertion tells you what someone claims. Evidence gives you something to examine. Citing a true biblical verse is not proof of an unbiblical inference.",
                        tryThisNext = "When someone quotes a verse to support an argument, ask: 'What does this evidence actually establish, and what additional reasoning is required?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = score >= 85,
                        learningPoint = level.learningPoint
                    )
                } else {
                    FeedbackResult(
                        whatYouSaw = "You recognized that the cards related to biblical passages and theological statements.",
                        whatYouMissed = "The category distinction between verifiable primary data (textual evidence) and conclusions/inferences drawn from them. Cards C and E are not evidence; they are theological conclusions requiring their own bridges.",
                        whyItMatters = "Treating a conclusion as evidence makes unsupported claims seem self-proving.",
                        tryThisNext = "Ask: 'Can I open a historical book or text and directly see this statement recorded, or is it an interpretation placed onto the text?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = false,
                        learningPoint = level.learningPoint
                    )
                }
            }

            6 -> {
                if (isCorrect) {
                    FeedbackResult(
                        whatYouSaw = "You navigated through literary context layers (Verse, Paragraph, Section, Book) and recognized that Jesus' command to love enemies is situated within Kingdom disciple conduct, without leaping to an unsupported theological conclusion about divine judgment.",
                        whatYouMissed = "You identified that Interpretation A overreached by universalizing a disciple command into a denial of divine judgment, while Interpretation B properly weighed the scope of the evidence.",
                        whyItMatters = "A verse belongs to a passage, a passage belongs to a book, and interpretation must account for that context. Isolating a verse distorts authorial intent.",
                        tryThisNext = "Before applying a single verse, read the paragraph before and after it: 'What is the author's overarching argument here?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = score >= 85,
                        learningPoint = level.learningPoint
                    )
                } else {
                    FeedbackResult(
                        whatYouSaw = "You recognized the importance of Jesus' command to love enemies in Matthew 5.",
                        whatYouMissed = "The distinction between contextual observations (the setting in Matthew 5) and broader theological inferences (claiming the verse negates all divine judgment). Jesus warned of judgment in Matthew while commanding mercy.",
                        whyItMatters = "Taking a verse out of context allows anyone to make Scripture say whatever they want it to say.",
                        tryThisNext = "Ask: 'Does the surrounding literary unit or whole book support this sweeping conclusion, or is the speaker jumping without a bridge?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = false,
                        learningPoint = level.learningPoint
                    )
                }
            }

            7 -> {
                if (isCorrect) {
                    FeedbackResult(
                        whatYouSaw = "You identified the unstated bridge assumption: that divine love and divine judgment are fundamentally incompatible. In the spiritual experience challenge, you detected that subjective peace alone does not verify divine revelation without excluding alternative causes.",
                        whatYouMissed = "You recognized that an unstated assumption carries the argumentative weight connecting the explicit premises to the sweeping conclusion.",
                        whyItMatters = "An unstated assumption often carries more argumentative weight than the explicit evidence. Spotting it reveals what must be investigated before accepting the conclusion.",
                        tryThisNext = "Whenever you encounter a compelling conclusion, ask: 'What would need to be true for this conclusion to follow? Has the speaker actually established that bridge?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = score >= 85,
                        learningPoint = level.learningPoint
                    )
                } else {
                    FeedbackResult(
                        whatYouSaw = "You recognized that the argument mentioned true observations (Jesus' love, Old Testament judgment, emotional peace).",
                        whatYouMissed = "The hidden bridge assumption. Stating true facts does not prove a conclusion if an unproved assumption is silently doing all the logical work.",
                        whyItMatters = "Hidden assumptions are the primary battleground of persuasion. When you fail to see the assumption, you accept an unsupported conclusion without realizing it.",
                        tryThisNext = "Check the bridge! Ask: 'Does Premise 1 + Premise 2 alone force this conclusion, or is there a missing unstated rule connecting them?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = false,
                        learningPoint = level.learningPoint
                    )
                }
            }

            8 -> {
                if (isCorrect) {
                    FeedbackResult(
                        whatYouSaw = "You deconstructed the argument into explicit premises, isolated the hidden assumption, and recognized that mere Christian vocabulary does not prove a teaching has passed biblical testing.",
                        whatYouMissed = "You distinguished between validity (structural flow) and soundness (truth of premises + valid structure), noting that true premises can still produce an invalid conclusion without justified bridges.",
                        whyItMatters = "An argument can sound persuasive and use devout language without being adequately supported. Discernment requires examining both logical structure and empirical substance.",
                        tryThisNext = "When testing a claim, ask: 'Does the conclusion follow from the premises (validity), and are the premises actually true and justified (soundness)?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = score >= 85,
                        learningPoint = level.learningPoint
                    )
                } else {
                    FeedbackResult(
                        whatYouSaw = "You engaged with the components of the argument.",
                        whatYouMissed = "The structural link between the premises and the conclusion. A true premise ('testing is required') and a true observation ('uses Christian words') do not equal the conclusion ('accept it') without passing the test.",
                        whyItMatters = "Evaluating only whether individual sentences sound true causes believers to fall for arguments whose conclusions do not follow from their premises.",
                        tryThisNext = "Build the argument! Arrange the premises step by step and test whether step 3 actually follows from steps 1 and 2.",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = false,
                        learningPoint = level.learningPoint
                    )
                }
            }

            9 -> {
                if (isCorrect) {
                    FeedbackResult(
                        whatYouSaw = "You selected the strongest, fairest representation of the opposing position without caricaturing its claims, and identified key qualifications that preserve theological nuance without adding unsupported motives.",
                        whatYouMissed = "You understood that steelmanning does not require agreement—it ensures that when you disagree, your critique addresses the actual position rather than a fragile strawman.",
                        whyItMatters = "Defeating a caricature proves nothing. Criticism is reliable and intellectually honest only when it addresses the strongest reasonable version of a position.",
                        tryThisNext = "Before challenging someone's viewpoint, ask yourself: 'Would someone who holds this position recognize my description of it as fair and accurate?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = score >= 85,
                        learningPoint = level.learningPoint
                    )
                } else {
                    FeedbackResult(
                        whatYouSaw = "You recognized the tension between biblical passages on love and judgment.",
                        whatYouMissed = "The difference between a steelman (fair representation with genuine qualifications) and a strawman (distorting the view into an arrogant caricature or simplistic claim).",
                        whyItMatters = "Attacking a strawman makes you feel confident while leaving the real argument completely untouched and driving seekers away through intellectual unfairness.",
                        tryThisNext = "Practice the Steelman rule: Represent the opposing viewpoint with such clarity and charity that the proponent would say, 'Yes, that is exactly what I believe.'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = false,
                        learningPoint = level.learningPoint
                    )
                }
            }

            10 -> {
                if (isCorrect) {
                    FeedbackResult(
                        whatYouSaw = "You distinguished a substantive countercase from personal attacks (ad hominem), diversions, and contradictory assertions. You verified the 4 components: Target the premise, provide the Reason, cite documented Support, and define the Limit.",
                        whatYouMissed = "You recognized that a valid counterargument challenges the actual premises and checkable historical evidence rather than questioning the speaker's motives.",
                        whyItMatters = "Attacking motives or character feels victorious in debate, but disproves nothing. Surgical objections address the reasoning and evidence directly, preserving truth and Christian charity.",
                        tryThisNext = "When responding to a theological claim, ask: 'Am I attacking the person's character, or am I providing evidence that dismantles their premise?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = score >= 85,
                        learningPoint = level.learningPoint
                    )
                } else {
                    FeedbackResult(
                        whatYouSaw = "You engaged with different responses to the claim.",
                        whatYouMissed = "The critical distinction between attacking someone's motives (ad hominem) or changing the subject (diversion) versus presenting documented evidence that addresses the argument's premises.",
                        whyItMatters = "When Christians rely on insults or deflections, seekers see that our arguments lack substance. Discernment demands answering the argument itself.",
                        tryThisNext = "Identify the 4 structural parts of an objection: Target the premise, give the Reason, supply documented Support, and define the Limit.",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = false,
                        learningPoint = level.learningPoint
                    )
                }
            }

            11 -> {
                if (isCorrect) {
                    FeedbackResult(
                        whatYouSaw = "You reversed the lens to determine what evidence an authentic 1st-century apostolic teaching would produce (early papyri, public citations, Palestinian idioms) versus what late 3rd-century inventions exhibit (anachronistic philosophical vocabulary, lack of early witnesses).",
                        whatYouMissed = "You saw through the conspiracy claim: early decentralized churches lacked the means to suppress documents universally, and absence of evidence is not proof of suppression.",
                        whyItMatters = "Testing claims against expected evidence guards believers against sensational 'lost gospel' conspiracy theories and helps anchor faith in real history.",
                        tryThisNext = "Whenever someone claims a 'hidden ancient truth', ask: 'If this were true, what manuscript and historical evidence should exist? Does that evidence actually exist?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = score >= 85,
                        learningPoint = level.learningPoint
                    )
                } else {
                    FeedbackResult(
                        whatYouSaw = "You reviewed claims about ancient manuscripts and church history.",
                        whatYouMissed = "Reversing the lens: If a text dates from Jesus, it should show 1st-century language and early citations. Late 3rd-century philosophical terms date the document to a later era.",
                        whyItMatters = "Accepting conspiracy explanations without demanding early expected evidence leaves believers vulnerable to historical hoaxes.",
                        tryThisNext = "Reverse the lens! Ask: 'What would we expect to find if this were authentic? What would we expect if it were a later forgery?'",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = false,
                        learningPoint = level.learningPoint
                    )
                }
            }

            12 -> {
                val breakdown = evaluateTransferTestDraft(transferDraft, isDontKnowSelected)
                if (isCorrect) {
                    FeedbackResult(
                        whatYouSaw = "You completed the full independent discernment loop: you isolated the claim, clarified ambiguous terms ('impression' vs 'direct revelation'), examined biblical anchors (1 Thess 5:21, 1 John 4:1), uncovered the hidden assumption of human cognitive inerrancy, steelmanned the position, and assembled a biblical countercase.",
                        whatYouMissed = "You calibrated your confidence with intellectual humility: recognizing that while the Holy Spirit guides believers, subjective impressions are never a substitute for Scripture and must always be tested.",
                        whyItMatters = "THE GOAL IS NOT TO ALWAYS HAVE AN ANSWER. THE GOAL IS TO KNOW HOW TO TEST ONE. You now possess the complete framework to examine claims independently in the wild.",
                        tryThisNext = "Take what you learned into your everyday discipleship: Hear it. Notice it. Peel it. Define it. Examine it. Contextualize it. Steelman it. Challenge it. Calibrate it.",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = score >= 85,
                        learningPoint = level.learningPoint,
                        transferBreakdown = breakdown
                    )
                } else {
                    FeedbackResult(
                        whatYouSaw = "You worked through an independent examination of the claim across multiple discernment dimensions.",
                        whatYouMissed = "Connecting the biblical command to 'test all things' with the human capacity for subjective misinterpretation. Subjective impressions cannot be equated with inerrant divine revelation.",
                        whyItMatters = "Equating personal impressions with God's direct revelation leads to spiritual confusion, manipulation, and the abandonment of biblical testing.",
                        tryThisNext = "Remember 1 Thessalonians 5:21: 'Test all things; hold fast what is good.' Even spiritual impressions must be brought under the light of Scripture.",
                        scoreEarned = score,
                        confidenceFeedback = calibrationMessage,
                        isMastered = false,
                        learningPoint = level.learningPoint,
                        transferBreakdown = breakdown
                    )
                }
            }

            else -> {
                FeedbackResult(
                    whatYouSaw = if (isCorrect) "You demonstrated sound discernment principles for ${level.skill.title}." else "You engaged with the challenge prompt.",
                    whatYouMissed = if (isCorrect) "No major oversights in this round." else "Review the core bridge premise connecting the evidence to the conclusion.",
                    whyItMatters = level.whyItMatters,
                    tryThisNext = "Reflect on how this applies to teachings you hear this week.",
                    scoreEarned = score,
                    confidenceFeedback = calibrationMessage,
                    isMastered = score >= 85,
                    learningPoint = level.learningPoint
                )
            }
        }
    }
}
