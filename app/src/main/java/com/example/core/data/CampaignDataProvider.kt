package com.example.core.data

import com.example.core.model.*

object CampaignDataProvider {

    val campaignLevels: List<LevelDefinition> = listOf(
        // Level 1: WHAT DID YOU HEAR?
        LevelDefinition(
            levelNumber = 1,
            title = "What Did You Hear?",
            subtitle = "Claim Clarity & Proposition Identification",
            skill = DiscernmentSkill.CLAIM_CLARITY,
            whyItMatters = "Before testing a claim, you must know what the claim actually is. Most disagreements occur because people argue past each other without isolating the proposition.",
            claimToExamine = "“You shouldn't worry about historical context because the Holy Spirit gives believers the meaning of Scripture.”",
            learningPoint = "Before testing a claim, make sure you know what the claim actually is. Do not confuse background topics with the thesis being argued.",
            challengeType = ChallengeType.MULTIPLE_CHOICE,
            hints = HintDefinition(
                level1Question = "Ask yourself: What specific action or disregard is the speaker recommending, and on what grounds?",
                level2Direction = "Look for the sentence clause that connects a reason ('because...') to a practical directive ('you shouldn't...').",
                level3Teaching = "A claim is the distinct thesis being advanced. While the Holy Spirit and Scripture reading are mentioned, the actual argument is that historical context can be disregarded because spiritual illumination replaces it."
            ),
            multipleChoiceOptions = listOf(
                ChallengeOption(
                    id = "A",
                    text = "The Holy Spirit exists.",
                    isCorrect = false,
                    explanation = "This is a theological belief presupposed in the background, but it is not the proposition the speaker is arguing for."
                ),
                ChallengeOption(
                    id = "B",
                    text = "Historical context is unnecessary because the Spirit provides Scripture's meaning.",
                    isCorrect = true,
                    explanation = "You identified the proposition being argued. This accurately captures both the directive (ignore context) and its stated justification (the Spirit gives the meaning)."
                ),
                ChallengeOption(
                    id = "C",
                    text = "Christians should read Scripture.",
                    isCorrect = false,
                    explanation = "While reading is implied, the speaker's specific argument is about whether historical context is required when reading."
                ),
                ChallengeOption(
                    id = "D",
                    text = "Believers should pray.",
                    isCorrect = false,
                    explanation = "Prayer is not mentioned or argued in this statement. Do not import related spiritual practices into the claim."
                )
            ),
            isAvailableByDefault = true
        ),

        // Level 2: CLAIM OR OPINION?
        LevelDefinition(
            levelNumber = 2,
            title = "Claim or Opinion?",
            subtitle = "Classifying Statements Before Testing",
            skill = DiscernmentSkill.EVIDENCE,
            whyItMatters = "Different kinds of statements require different kinds of evaluation. If you treat an opinion as a factual claim, you waste time debating tastes; if you treat a claim as an opinion, you fail to test truth.",
            claimToExamine = "Classify each statement to sharpen your discernment lens before seeking evidence.",
            learningPoint = "Different statements require different evaluation: Claims require evidence, opinions reflect preference, observations report facts, and inferences require checking logical validity.",
            challengeType = ChallengeType.CLAIM_CLASSIFICATION,
            hints = HintDefinition(
                level1Question = "Ask yourself: Could this statement in principle be verified or falsified by evidence, or does it depend entirely on personal taste or unstated logic?",
                level2Direction = "Distinguish between what a text directly records (Observation), what someone deduces (Inference), what is asserted as reality (Claim), and what is a matter of preference (Opinion).",
                level3Teaching = "Factual claims make propositions about reality that can be investigated. Inferences connect known points to likely conclusions. Observations state verifiable records. Opinions express personal value judgments."
            ),
            statementItems = listOf(
                StatementItem(
                    id = "s1",
                    statement = "The Gospel of Mark was written chronologically earlier than the Gospel of Luke.",
                    correctClassification = StatementClassification.CLAIM,
                    explanation = "This is an objective historical and textual proposition that can be tested by manuscript evidence, patristic citations, and literary analysis."
                ),
                StatementItem(
                    id = "s2",
                    statement = "Traditional acoustic hymns create a far more reverent worship environment than modern praise songs.",
                    correctClassification = StatementClassification.OPINION,
                    explanation = "Reverence in musical style is a subjective aesthetic and emotional value judgment, not an empirical truth claim that can be verified."
                ),
                StatementItem(
                    id = "s3",
                    statement = "According to Luke 4:17, Jesus stood up in the Nazareth synagogue and was handed the scroll of Isaiah.",
                    correctClassification = StatementClassification.OBSERVATION,
                    explanation = "This is a direct report of what the written biblical document explicitly contains, verifiable simply by opening the text."
                ),
                StatementItem(
                    id = "s4",
                    statement = "Why did the Israelites carry the Ark of the Covenant into battle against the Philistines in 1 Samuel 4?",
                    correctClassification = StatementClassification.QUESTION,
                    explanation = "This is an inquiry inviting investigation; it does not assert a proposition or make a truth claim."
                ),
                StatementItem(
                    id = "s5",
                    statement = "Paul must have felt deeply isolated and sorrowful when Demas deserted him during his imprisonment.",
                    correctClassification = StatementClassification.INFERENCE,
                    explanation = "While 2 Timothy 4:10 records Demas' departure, Paul's exact emotional interior is an inference deduced from context, rather than a raw direct quote."
                )
            ),
            isAvailableByDefault = false
        ),

        // Level 3: PEEL IT
        LevelDefinition(
            levelNumber = 3,
            title = "Peel It",
            subtitle = "Deconstructing Composite Claims & Finding the Bridge",
            skill = DiscernmentSkill.ASSUMPTION_DETECTION,
            whyItMatters = "Complex arguments rarely fail at their obvious premises. They fail at the unstated bridge connecting the premises to the conclusion.",
            claimToExamine = "“Because Jesus revealed God's love, Christians should reject every Old Testament portrayal of divine judgment as culturally primitive.”",
            learningPoint = "Conclusions often look persuasive until you peel away the composite layers to find the hidden bridge assumption. Check the bridge before crossing.",
            challengeType = ChallengeType.CLAIM_PEEL,
            hints = HintDefinition(
                level1Question = "Ask: What must be assumed to be true for Jesus' revelation of love to automatically require discarding divine judgment?",
                level2Direction = "Look for the premise that is NOT directly stated in the sentence, but without which the whole argument collapses.",
                level3Teaching = "The explicit statement mentions Jesus' love and Old Testament judgment. But the logical link depends on the unstated assumption that divine love and divine holy judgment cannot coexist in the same God."
            ),
            peelItems = listOf(
                ClaimPeelItem(
                    id = "p1",
                    text = "Premise 1: Jesus revealed God's love.",
                    isBridgeAssumption = false,
                    explanation = "This is an explicit biblical premise widely affirmed across Christian theology."
                ),
                ClaimPeelItem(
                    id = "p2",
                    text = "Premise 2: The Old Testament documents portrayals of divine judgment.",
                    isBridgeAssumption = false,
                    explanation = "This is an observable textual reality present in Scripture."
                ),
                ClaimPeelItem(
                    id = "p3",
                    text = "Deduction: Those judgment portrayals appear in tension with Jesus' revelation.",
                    isBridgeAssumption = false,
                    explanation = "This is the perceived contrast that prompts the argument."
                ),
                ClaimPeelItem(
                    id = "p4",
                    text = "Conclusion: Christians should reject Old Testament judgment portrayals as culturally primitive.",
                    isBridgeAssumption = false,
                    explanation = "This is the explicit policy and theological conclusion the speaker wants the listener to adopt."
                ),
                ClaimPeelItem(
                    id = "p5",
                    text = "Hidden Bridge: Divine love and divine judgment are fundamentally incompatible attributes.",
                    isBridgeAssumption = true,
                    explanation = "Crucial Bridge Assumption! If love and righteous judgment can coexist (e.g. love punishing evil to protect the innocent), the speaker's conclusion does not follow."
                )
            ),
            isAvailableByDefault = false
        ),

        // Level 4: WORDS MATTER
        LevelDefinition(
            levelNumber = 4,
            title = "Words Matter",
            subtitle = "Clarifying Ambiguous Terminology",
            skill = DiscernmentSkill.DEFINITION,
            whyItMatters = "A theological argument can appear biblical while using a familiar word in an unfamiliar sense. Before evaluating a claim, establish what its key terms mean.",
            claimToExamine = "“Salvation means awakening to the divine nature within every human being.”",
            learningPoint = "Shared vocabulary does not guarantee shared meaning. Define the terms before judging the conclusion.",
            challengeType = ChallengeType.WORDS_MATTER,
            hints = HintDefinition(
                level1Question = "Which expressions in this claim could be defined in radically different ways by different theological traditions?",
                level2Direction = "Notice terms like 'salvation', 'awakening', and 'divine nature'. Does the speaker mean biblical redemption from sin, or an esoteric inner awakening?",
                level3Teaching = "Equivocation occurs when a familiar word is given a novel definition while keeping the positive emotional authority of the original word."
            ),
            wordsMatterData = WordsMatterData(
                selectableTerms = listOf(
                    TermClarificationItem(
                        id = "salvation",
                        term = "Salvation",
                        plausibleClarifications = setOf(
                            TermClarificationCategory.MULTIPLE_MEANINGS,
                            TermClarificationCategory.UNCLEAR_DEFINITION,
                            TermClarificationCategory.NEEDS_MORE_CONTEXT
                        ),
                        explanation = "Historic Christianity defines salvation as redemption from sin through Christ's atoning cross; mystical systems often define it as awakening from spiritual ignorance."
                    ),
                    TermClarificationItem(
                        id = "awakening",
                        term = "awakening",
                        plausibleClarifications = setOf(
                            TermClarificationCategory.UNSTATED_ASSUMPTION,
                            TermClarificationCategory.MULTIPLE_MEANINGS,
                            TermClarificationCategory.UNCLEAR_DEFINITION
                        ),
                        explanation = "Uses the metaphor of 'awakening', assuming salvation is an epistemic realization of what was already present rather than reconciliation with God."
                    ),
                    TermClarificationItem(
                        id = "divine_nature",
                        term = "divine nature",
                        plausibleClarifications = setOf(
                            TermClarificationCategory.UNCLEAR_DEFINITION,
                            TermClarificationCategory.MULTIPLE_MEANINGS,
                            TermClarificationCategory.NEEDS_MORE_CONTEXT
                        ),
                        explanation = "Does this refer to moral participation in God's holiness by grace (2 Peter 1:4), or a pantheistic/monistic divine essence inherent to all humans?"
                    ),
                    TermClarificationItem(
                        id = "within",
                        term = "within",
                        plausibleClarifications = setOf(
                            TermClarificationCategory.MULTIPLE_MEANINGS,
                            TermClarificationCategory.UNSTATED_ASSUMPTION,
                            TermClarificationCategory.NEEDS_MORE_CONTEXT
                        ),
                        explanation = "Locates divinity intrinsically inside fallen human nature rather than pointing to the Holy Spirit dwelling in regenerated believers."
                    ),
                    TermClarificationItem(
                        id = "every_human",
                        term = "every human being",
                        plausibleClarifications = setOf(
                            TermClarificationCategory.UNSTATED_ASSUMPTION,
                            TermClarificationCategory.MULTIPLE_MEANINGS,
                            TermClarificationCategory.NEEDS_MORE_CONTEXT
                        ),
                        explanation = "Universalizes the possession of divine nature to all humans unconditionally, which requires theological testing against biblical teaching on regeneration."
                    )
                ),
                competingMeaningsOfDivineNature = listOf(
                    CompetingInterpretation(
                        id = "m1",
                        label = "Monistic / Pantheistic View",
                        text = "Human beings possess God's nature in the same ontological sense that Christian teaching attributes divinity to Christ.",
                        traditionOrContext = "Found in pantheism and radical New Age systems where humans are divine beings who forgot their nature."
                    ),
                    CompetingInterpretation(
                        id = "m2",
                        label = "Classical Biblical Image-Bearer View",
                        text = "Human beings are created in God's image and likeness (Gen 1:26), but remain created creatures ontologically distinct from the Creator.",
                        traditionOrContext = "Historic biblical theism maintaining the essential Creator-creature distinction."
                    ),
                    CompetingInterpretation(
                        id = "m3",
                        label = "Covenantal Participation View",
                        text = "Human beings participate in divine life and moral holiness through God's grace and holy communion (2 Peter 1:4).",
                        traditionOrContext = "Classical Christian theosis / sanctification by grace through faith in Christ."
                    ),
                    CompetingInterpretation(
                        id = "m4",
                        label = "Gnostic / Esoteric Spark View",
                        text = "The expression refers to an inner divine essence or spark trapped in matter that must be awakened through secret knowledge.",
                        traditionOrContext = "Historical second-century Gnosticism and related esoteric mystery traditions."
                    )
                ),
                followUpQuestion = "Can we determine which meaning the speaker intends from the claim alone?",
                followUpOptions = listOf(
                    ChallengeOption(
                        id = "A",
                        text = "No. The wording does not establish the intended meaning with sufficient precision; further context and explicit definitions are required.",
                        isCorrect = true,
                        explanation = "Correct! The sentence alone is too ambiguous to determine the speaker's exact theological framework without further context."
                    ),
                    ChallengeOption(
                        id = "B",
                        text = "Yes. The claim definitely proves the speaker is teaching classical orthodox Christian doctrine.",
                        isCorrect = false,
                        explanation = "Incorrect. Words like 'awakening to the divine nature within every human being' frequently carry non-orthodox or esoteric meanings."
                    ),
                    ChallengeOption(
                        id = "C",
                        text = "Yes. The claim definitely proves the speaker is a Gnostic heretic.",
                        isCorrect = false,
                        explanation = "Incorrect. Discernment avoids hasty verdicts; we cannot label someone without first asking for their explicit definitions."
                    ),
                    ChallengeOption(
                        id = "D",
                        text = "Yes. All four interpretations describe the exact same reality.",
                        isCorrect = false,
                        explanation = "Incorrect. Being a creature in God's image is fundamentally contradictory to being ontologically identical with God."
                    )
                )
            )
        ),

        // Level 5: EVIDENCE OR ASSERTION?
        LevelDefinition(
            levelNumber = 5,
            title = "Evidence or Assertion?",
            subtitle = "Distinguishing Claims from Evidence",
            skill = DiscernmentSkill.EVIDENCE,
            whyItMatters = "A statement does not become evidence merely because it sounds confident, cites religious vocabulary, or appears in a persuasive presentation.",
            claimToExamine = "“An assertion tells you what someone claims. Evidence gives you something to examine.”",
            learningPoint = "Evidence must support the particular claim being made. The existence of a text does not automatically prove the speaker's interpretation of it.",
            challengeType = ChallengeType.EVIDENCE_OR_ASSERTION,
            hints = HintDefinition(
                level1Question = "Does this card state a verifiable textual fact we can open a Bible and inspect, or does it state a conclusion or value judgment?",
                level2Direction = "Distinguish between citing what a passage says (Evidence) and drawing a conclusion about whether God's character changed (Inference).",
                level3Teaching = "Citing a verse like Matthew 5:44 provides checkable textual evidence that Jesus spoke those words. However, inferring that Old Testament judgment is therefore invalid is an argument that requires its own proof."
            ),
            evidenceData = EvidenceOrAssertionData(
                cards = listOf(
                    EvidenceCard(
                        id = "card_a",
                        cardCode = "CARD A",
                        statement = "The Old Testament portrays God as judgmental.",
                        primaryCategory = EvidenceCardCategory.CLAIM_OR_ASSERTION,
                        acceptableCategories = setOf(EvidenceCardCategory.CLAIM_OR_ASSERTION, EvidenceCardCategory.INTERPRETATION),
                        feedbackExplanation = "Card A is a broad claim or interpretation requiring qualification, textual evidence, and contextual balance (such as God's covenant mercy in Exodus 34:6)."
                    ),
                    EvidenceCard(
                        id = "card_b",
                        cardCode = "CARD B",
                        statement = "Deuteronomy 28 contains covenant blessings and curses.",
                        scriptureReference = "Deuteronomy 28:1-68",
                        primaryCategory = EvidenceCardCategory.EVIDENCE,
                        acceptableCategories = setOf(EvidenceCardCategory.EVIDENCE),
                        feedbackExplanation = "Card B is checkable textual evidence. We can open Deuteronomy 28 and directly inspect the documented blessings and curses."
                    ),
                    EvidenceCard(
                        id = "card_c",
                        cardCode = "CARD C",
                        statement = "Therefore, the God described in the Old Testament cannot be the same God revealed by Jesus.",
                        primaryCategory = EvidenceCardCategory.INFERENCE,
                        acceptableCategories = setOf(EvidenceCardCategory.INFERENCE, EvidenceCardCategory.CLAIM_OR_ASSERTION),
                        feedbackExplanation = "Card C is a deductive conclusion/inference. Its validity depends on whether love and judgment are truly incompatible, not merely on the existence of Deuteronomy 28."
                    ),
                    EvidenceCard(
                        id = "card_d",
                        cardCode = "CARD D",
                        statement = "Jesus teaches love for enemies in Matthew 5:44.",
                        scriptureReference = "Matthew 5:44",
                        primaryCategory = EvidenceCardCategory.EVIDENCE,
                        acceptableCategories = setOf(EvidenceCardCategory.EVIDENCE),
                        feedbackExplanation = "Card D is checkable textual evidence. Anyone can open Matthew 5:44 to verify that Jesus explicitly commanded enemy-love."
                    ),
                    EvidenceCard(
                        id = "card_e",
                        cardCode = "CARD E",
                        statement = "These passages prove that every Old Testament portrayal of divine judgment is incompatible with Jesus' teaching.",
                        primaryCategory = EvidenceCardCategory.CLAIM_OR_ASSERTION,
                        acceptableCategories = setOf(EvidenceCardCategory.CLAIM_OR_ASSERTION, EvidenceCardCategory.INFERENCE),
                        feedbackExplanation = "Card E is an unsupported universal assertion. Citing two passages does not prove that all judgment is incompatible with Jesus' teaching without further argument."
                    ),
                    EvidenceCard(
                        id = "card_f",
                        cardCode = "CARD F",
                        statement = "To evaluate this conclusion, we need to examine the passages in context and identify the argument connecting them.",
                        primaryCategory = EvidenceCardCategory.INSUFFICIENT_INFO,
                        acceptableCategories = setOf(EvidenceCardCategory.INSUFFICIENT_INFO),
                        feedbackExplanation = "Card F identifies a methodological requirement for sound discernment, rather than evidentiary data for either theological position."
                    )
                ),
                followUpQuestions = listOf(
                    EvidenceFollowUpQuestion(
                        id = "inspectable_cards",
                        question = "Which statements most directly provide something we can inspect?",
                        options = listOf(
                            ChallengeOption(
                                id = "q1_opt_a",
                                text = "Cards B and D (Deuteronomy 28 and Matthew 5:44 text references)",
                                isCorrect = true,
                                explanation = "Correct! Both cards cite specific written passages whose text can be directly verified and examined."
                            ),
                            ChallengeOption(
                                id = "q1_opt_b",
                                text = "Cards A and C (The claims about God's identity)",
                                isCorrect = false,
                                explanation = "Cards A and C are broad claims and inferences, not primary documents or textual data."
                            ),
                            ChallengeOption(
                                id = "q1_opt_c",
                                text = "Card E alone",
                                isCorrect = false,
                                explanation = "Card E is a broad conclusion, not direct inspectable evidence."
                            )
                        )
                    ),
                    EvidenceFollowUpQuestion(
                        id = "inspect_proves_interpretation",
                        question = "Does inspecting a passage automatically prove the speaker's interpretation of that passage?",
                        options = listOf(
                            ChallengeOption(
                                id = "q2_opt_a",
                                text = "No. A text shows what is written; proving an interpretation requires demonstrating that the context and argument support that reading.",
                                isCorrect = true,
                                explanation = "Correct! The existence of a text must be distinguished from what the text says, how it is interpreted, and what conclusions are inferred."
                            ),
                            ChallengeOption(
                                id = "q2_opt_b",
                                text = "Yes. If a speaker quotes a real biblical verse, their conclusion is automatically verified.",
                                isCorrect = false,
                                explanation = "Incorrect. Many false teachings quote real verses out of context. Quoting is not proving."
                            )
                        )
                    )
                )
            )
        ),

        // Level 6: CONTEXT MATTERS
        LevelDefinition(
            levelNumber = 6,
            title = "Context Matters",
            subtitle = "Locating a Statement in Biblical Context",
            skill = DiscernmentSkill.CONTEXT,
            whyItMatters = "An accurate quotation can still be interpreted incorrectly when its surrounding argument, audience, purpose, or literary setting is ignored.",
            claimToExamine = "“You have heard that it was said, 'Love your neighbor'... but I tell you, love your enemies.” (Matthew 5:43-44)",
            learningPoint = "A verse belongs to a passage, a passage belongs to a book, and interpretation must account for that context. Context clarifies meaning; it does not eliminate the need for careful argument.",
            challengeType = ChallengeType.CONTEXT_MATTERS,
            hints = HintDefinition(
                level1Question = "What is the immediate purpose of Jesus' command in Matthew 5, and who is he addressing?",
                level2Direction = "Inspect all four context layers (Verse, Paragraph, Section, Book) before evaluating broader theological claims.",
                level3Teaching = "Jesus commands disciples to reflect the Father's kindness by loving enemies. But Matthew also records Jesus warning of final judgment (e.g. Matthew 25:31-46). Therefore, enemy-love does not cancel divine judgment."
            ),
            contextData = ContextMattersData(
                centralQuestion = "When Jesus commands his disciples to love their enemies, what does the surrounding passage contribute to understanding that command?",
                scriptureCitation = "Matthew 5:43-48",
                layers = listOf(
                    ContextLayerInfo(
                        layerType = ContextLayerType.VERSE,
                        reference = "Matthew 5:44",
                        textOrSummary = "“But I tell you, love your enemies, bless those who curse you, do good to those who hate you, and pray for those who mistreat you and persecute you.”",
                        literaryInsight = "The target command: Disciples are directed to active benevolence and intercession for hostile persecutors rather than personal retaliation.",
                        sourceAttribution = "World English Bible (Public Domain)"
                    ),
                    ContextLayerInfo(
                        layerType = ContextLayerType.PARAGRAPH,
                        reference = "Matthew 5:43-48",
                        textOrSummary = "“...that you may be children of your Father who is in heaven. For he makes his sun to rise on the evil and the good, and sends rain on the just and the unjust... Therefore you shall be perfect, just as your Father in heaven is perfect.”",
                        literaryInsight = "The immediate theological ground: Disciples mirror God's common grace. God gives sunshine and rain to the wicked; disciples reflect God's character by showing mercy to enemies.",
                        sourceAttribution = "World English Bible (Public Domain)"
                    ),
                    ContextLayerInfo(
                        layerType = ContextLayerType.SECTION,
                        reference = "Matthew 5:17-48 (Sermon on the Mount)",
                        textOrSummary = "“Don't think that I came to destroy the law or the prophets. I didn't come to destroy, but to fulfill... For I tell you that unless your righteousness exceeds that of the scribes and Pharisees, there is no way you will enter into the Kingdom of Heaven.”",
                        literaryInsight = "The broader discourse contains six antitheses ('You have heard... but I tell you'). Jesus explicitly affirms the Law and Prophets while internalizing their righteous intent for Kingdom disciples.",
                        sourceAttribution = "World English Bible (Public Domain)"
                    ),
                    ContextLayerInfo(
                        layerType = ContextLayerType.BOOK,
                        reference = "The Gospel of Matthew",
                        textOrSummary = "Matthew presents Jesus as the Messianic King. In Matthew 10:28, 13:41-43, 23:23, and 25:31-46, Jesus frequently speaks of holy divine judgment alongside redeeming love.",
                        literaryInsight = "The canonical book context demonstrates that the author sees no contradiction between Jesus teaching enemy-love and Jesus proclaiming ultimate divine judgment.",
                        sourceAttribution = "Public Domain Canonical Overview"
                    )
                ),
                contextualDetails = listOf(
                    ContextDetailOption(
                        id = "ctx_1",
                        text = "The command is part of a wider teaching about the conduct expected of disciples in the Kingdom of Heaven.",
                        isRelevantToInterpretation = true,
                        rationale = "Directly relevant: Matthew 5 frames these commands as the ethical conduct required of Jesus' disciples."
                    ),
                    ContextDetailOption(
                        id = "ctx_2",
                        text = "The surrounding passage discusses loving enemies and praying for persecutors to reflect the Father's kindness.",
                        isRelevantToInterpretation = true,
                        rationale = "Directly relevant: Verse 45 gives the theological ground—mirroring God's impartial common grace."
                    ),
                    ContextDetailOption(
                        id = "ctx_3",
                        text = "The passage supports the conclusion that all divine judgment is incompatible with love.",
                        isRelevantToInterpretation = false,
                        rationale = "Unsupported inference: The passage nowhere says God cannot judge evil; in fact, Matthew repeatedly records Jesus warning of divine judgment."
                    ),
                    ContextDetailOption(
                        id = "ctx_4",
                        text = "The literary setting helps clarify the intended scope and ethical application of the command.",
                        isRelevantToInterpretation = true,
                        rationale = "Directly relevant: The Sermon on the Mount establishes the moral contrast between mere legalism and heart righteousness."
                    )
                ),
                comparisonPrompt = "Compare these two interpretations. Which interpretation makes the larger conclusion without requiring additional evidence?",
                comparisonOptions = listOf(
                    ContextComparisonOption(
                        id = "interp_a",
                        label = "Interpretation A",
                        statement = "“Jesus commands enemy-love; therefore, the entire Bible must be interpreted in a way that rejects every portrayal of divine judgment.”",
                        isLeapWithoutEvidence = true,
                        analysis = "Interpretation A leaps from a personal moral command for human disciples to a universal theological claim about God's nature, ignoring the wider context of Matthew."
                    ),
                    ContextComparisonOption(
                        id = "interp_b",
                        label = "Interpretation B",
                        statement = "“Jesus commands enemy-love. We should examine how this command relates to the surrounding passage and the wider biblical witness before drawing conclusions about divine judgment.”",
                        isLeapWithoutEvidence = false,
                        analysis = "Interpretation B exercises sound discernment: it observes the textual command while recognizing that broader theological conclusions require examining the wider context."
                    )
                )
            )
        ),

        // Level 7: FIND THE ASSUMPTION
        LevelDefinition(
            levelNumber = 7,
            title = "Find the Assumption",
            subtitle = "Exposing the Hidden Bridge",
            skill = DiscernmentSkill.ASSUMPTION_DETECTION,
            whyItMatters = "Arguments often rely on assumptions that are never stated explicitly. Identifying those assumptions helps us evaluate whether the conclusion is justified.",
            claimToExamine = "“Jesus teaches his followers to love their enemies. Some Old Testament passages describe divine judgment. Therefore, every Old Testament portrayal of divine judgment is incompatible with the God revealed by Jesus.”",
            learningPoint = "A hidden assumption is a question to investigate, not automatic proof that an argument is false. Check the bridge!",
            challengeType = ChallengeType.FIND_THE_ASSUMPTION,
            hints = HintDefinition(
                level1Question = "What idea must be assumed to link Jesus' command to love enemies with rejecting Old Testament judgment?",
                level2Direction = "Notice that the conclusion requires love and holy judgment to be mutually incompatible in every circumstance.",
                level3Teaching = "Core principle: Check the bridge. Look for what must be true for the conclusion to follow that was never explicitly stated."
            ),
            findAssumptionData = FindAssumptionData(
                primaryPremises = listOf(
                    "1. Jesus teaches his followers to love their enemies.",
                    "2. Some Old Testament passages describe divine judgment."
                ),
                primaryConclusion = "Therefore, every Old Testament portrayal of divine judgment is incompatible with the God revealed by Jesus.",
                primaryQuestion = "Which unstated assumption would most directly help connect these premises to the conclusion?",
                primaryOptions = listOf(
                    ChallengeOption(
                        id = "A",
                        text = "Divine love and divine judgment are fundamentally incompatible in every circumstance.",
                        isCorrect = true,
                        explanation = "Correct! The argument requires this premise to reach its conclusion, though the first two premises do not establish it. Identifying it shows where further examination is needed."
                    ),
                    ChallengeOption(
                        id = "B",
                        text = "The Old Testament contains passages that discuss judgment.",
                        isCorrect = false,
                        explanation = "Incorrect. This is already explicitly stated as Premise 2, not a hidden or unstated assumption."
                    ),
                    ChallengeOption(
                        id = "C",
                        text = "Jesus teaches his followers to love their enemies.",
                        isCorrect = false,
                        explanation = "Incorrect. This is already explicitly stated as Premise 1, not an unstated assumption."
                    ),
                    ChallengeOption(
                        id = "D",
                        text = "Christians interpret biblical passages in different ways.",
                        isCorrect = false,
                        explanation = "Incorrect. While true as a general observation, this statement does not connect the premises to the specific conclusion."
                    )
                ),
                multipleAssumptionArgument = "“Every spiritual experience that produces a strong feeling of peace must come from God. This experience gave me peace. Therefore, God directly revealed this message to me.”",
                multipleAssumptionPrompt = "Identify the assumptions on which this conclusion depends (Select all that apply):",
                multipleAssumptionOptions = listOf(
                    AssumptionOption(
                        id = "peace_identifies_divine",
                        text = "Strong feelings of peace reliably identify divine communication.",
                        isValidAssumption = true,
                        explanation = "Assumes subjective emotional peace is a sufficient diagnostic of divine origin, rather than something that can arise from relief, familiarity, or deception."
                    ),
                    AssumptionOption(
                        id = "psychological_excluded",
                        text = "Other psychological or situational explanations have been excluded.",
                        isValidAssumption = true,
                        explanation = "Assumes psychological catharsis, situational comfort, or emotional self-soothing have been ruled out as potential causes."
                    ),
                    AssumptionOption(
                        id = "peace_establishes_truth",
                        text = "A peaceful experience establishes the truth of the message received.",
                        isValidAssumption = true,
                        explanation = "Assumes that feeling peaceful about a message guarantees its theological and factual truth."
                    ),
                    AssumptionOption(
                        id = "message_interpreted_correctly",
                        text = "The message has been interpreted correctly.",
                        isValidAssumption = true,
                        explanation = "Assumes the recipient's human perception, translation, and interpretation of the experience were completely accurate."
                    )
                ),
                bridgePremises = listOf(
                    "Premise 1: Jesus teaches his followers to love their enemies.",
                    "Premise 2: Some Old Testament passages describe divine judgment."
                ),
                bridgeHiddenAssumption = "Assumption: Divine love and divine judgment are fundamentally incompatible in every circumstance.",
                bridgeConclusion = "Conclusion: Every Old Testament portrayal of divine judgment is incompatible with the God revealed by Jesus.",
                bridgeOutcomes = listOf(
                    BridgeOutcomeOption(
                        id = "outcome_1",
                        title = "1. Follows Strongly If Established",
                        description = "If it is conclusively proven that love and judgment cannot coexist in God, the conclusion follows logically.",
                        whenAppropriate = "Appropriate if you accept the assumption as a proven universal premise."
                    ),
                    BridgeOutcomeOption(
                        id = "outcome_2",
                        title = "2. Requires Additional Premises",
                        description = "The argument needs theological evidence showing why righteous judgment cannot itself be an expression of holy love for the oppressed.",
                        whenAppropriate = "Appropriate because the first two premises do not demonstrate why divine justice and love are mutually exclusive."
                    ),
                    BridgeOutcomeOption(
                        id = "outcome_3",
                        title = "3. Does Not Follow From Stated Info",
                        description = "Without establishing the incompatibility assumption, the premises leave the sweeping conclusion unsupported.",
                        whenAppropriate = "Appropriate from a strict assessment of the explicitly provided evidence alone."
                    )
                )
            )
        ),

        // Level 8: BUILD THE ARGUMENT
        LevelDefinition(
            levelNumber = 8,
            title = "Build the Argument",
            subtitle = "Ordering Premises & Stress-Testing the Bridge",
            skill = DiscernmentSkill.ARGUMENT_ANALYSIS,
            whyItMatters = "A collection of true statements does not automatically establish the conclusion placed beside them. We must examine the reasoning that connects them.",
            claimToExamine = "“Do not evaluate only the statements. Examine the relationship between them. Build the argument. Test the connection.”",
            learningPoint = "An argument must be evaluated for both structure and substance. Check whether the conclusion follows, and whether the premises are justified.",
            challengeType = ChallengeType.BUILD_ARGUMENT,
            hints = HintDefinition(
                level1Question = "Can you distinguish what is given as a premise, what acts as the hidden bridge, and what is the final conclusion?",
                level2Direction = "Validity concerns logical connection; soundness requires both valid structure and true premises.",
                level3Teaching = "Using Christian vocabulary does not prove an argument has passed examination. Test the connection."
            ),
            buildArgumentData = BuildArgumentData(
                cards = listOf(
                    ArgumentCard(
                        id = "card_premise_a",
                        cardCode = "PREMISE A",
                        text = "Jesus commands his followers to love their enemies.",
                        correctRole = ArgumentRole.PREMISE,
                        explanation = "This is a textual premise citing Jesus' ethical command in the Gospels."
                    ),
                    ArgumentCard(
                        id = "card_premise_b",
                        cardCode = "PREMISE B",
                        text = "The Old Testament contains passages describing divine judgment.",
                        correctRole = ArgumentRole.PREMISE,
                        explanation = "This is a descriptive premise observing textual accounts in Hebrew Scripture."
                    ),
                    ArgumentCard(
                        id = "card_assumption",
                        cardCode = "ASSUMPTION",
                        text = "Any portrayal of divine judgment is incompatible with the love Jesus teaches.",
                        correctRole = ArgumentRole.ASSUMPTION,
                        explanation = "This is the crucial bridge assumption that links the two premises to the conclusion."
                    ),
                    ArgumentCard(
                        id = "card_conclusion",
                        cardCode = "CONCLUSION",
                        text = "Every Old Testament portrayal of divine judgment must be rejected as incompatible with Jesus.",
                        correctRole = ArgumentRole.CONCLUSION,
                        explanation = "This is the final deductive conclusion being urged on the listener."
                    )
                ),
                structureQuestion1 = "Does the conclusion follow from the stated premises alone (without the assumption)?",
                structureOptions1 = listOf(
                    ChallengeOption(
                        id = "q1_opt_a",
                        text = "Yes, the premises establish the conclusion on their own.",
                        isCorrect = false,
                        explanation = "Premises A and B only establish that Jesus taught love and the Old Testament records judgment; they do not prove incompatibility."
                    ),
                    ChallengeOption(
                        id = "q1_opt_b",
                        text = "The conclusion depends on an additional assumption.",
                        isCorrect = true,
                        explanation = "Correct! The conclusion requires the unstated assumption that divine love and divine judgment are mutually exclusive."
                    ),
                    ChallengeOption(
                        id = "q1_opt_c",
                        text = "The premises are irrelevant to the conclusion.",
                        isCorrect = false,
                        explanation = "The premises are thematically relevant, but they are insufficient on their own."
                    ),
                    ChallengeOption(
                        id = "q1_opt_d",
                        text = "There is not enough information to determine the argument's validity.",
                        isCorrect = false,
                        explanation = "The structure is clear enough to recognize the missing link."
                    )
                ),
                structureQuestion2 = "Even if the argument is logically structured (valid), what would you still need to examine?",
                structureOptions2 = listOf(
                    ChallengeOption(
                        id = "q2_opt_a",
                        text = "Whether the premises are accurate.",
                        isCorrect = false,
                        explanation = "Premise accuracy is necessary, but not the only element requiring examination."
                    ),
                    ChallengeOption(
                        id = "q2_opt_b",
                        text = "Whether the assumption is justified.",
                        isCorrect = false,
                        explanation = "Justifying the assumption is critical, but premises and scope also matter."
                    ),
                    ChallengeOption(
                        id = "q2_opt_c",
                        text = "Whether the conclusion exceeds what the premises establish.",
                        isCorrect = false,
                        explanation = "Conclusion scope matters, but premises and assumptions must also be tested."
                    ),
                    ChallengeOption(
                        id = "q2_opt_d",
                        text = "All of the above.",
                        isCorrect = true,
                        explanation = "Correct! Soundness requires that premises are true, assumptions are justified, and the conclusion does not overreach."
                    )
                ),
                secondChallengeArgument = "“Every Christian should test spiritual teachings. This teaching uses Christian vocabulary. Therefore, Christians should accept it.”",
                secondChallengePremise = "PREMISE: Christians should test spiritual teachings.",
                secondChallengeObservation = "OBSERVATION: The teaching uses Christian vocabulary.",
                secondChallengeConclusion = "CONCLUSION: Christians should accept the teaching.",
                secondChallengeQuestion = "Does the observation establish the conclusion?",
                secondChallengeOptions = listOf(
                    ChallengeOption(
                        id = "sc_opt_a",
                        text = "No. The observation does not demonstrate that the teaching has passed the required examination.",
                        isCorrect = true,
                        explanation = "Correct! Merely using Christian vocabulary does not establish that a teaching is biblically sound or that it has passed testing."
                    ),
                    ChallengeOption(
                        id = "sc_opt_b",
                        text = "Yes. Any teaching that incorporates Christian vocabulary has satisfied the premise.",
                        isCorrect = false,
                        explanation = "Incorrect. As learned in Level 4, Christian vocabulary can conceal radically divergent meanings."
                    )
                ),
                additionalEvidencePrompt = "What additional evidence would be relevant to evaluate this teaching? (Select all that apply):",
                additionalEvidenceOptions = listOf(
                    AdditionalEvidenceOption(
                        id = "ev_1",
                        text = "Examination of the teaching's actual doctrinal claims against Scripture.",
                        isRelevant = true,
                        explanation = "Testing the substantive message against biblical truth is essential."
                    ),
                    AdditionalEvidenceOption(
                        id = "ev_2",
                        text = "Relevant biblical context of passages cited by the speaker.",
                        isRelevant = true,
                        explanation = "Checking whether cited passages are interpreted in context is vital."
                    ),
                    AdditionalEvidenceOption(
                        id = "ev_3",
                        text = "Supporting and challenging theological evidence across church history.",
                        isRelevant = true,
                        explanation = "Comparing against historic Christian orthodoxy provides grounded discernment."
                    ),
                    AdditionalEvidenceOption(
                        id = "ev_4",
                        text = "Evaluation of the argument's underlying assumptions.",
                        isRelevant = true,
                        explanation = "Checking the hidden bridges exposes unproven premises."
                    ),
                    AdditionalEvidenceOption(
                        id = "ev_5",
                        text = "Consideration of plausible alternative interpretations.",
                        isRelevant = true,
                        explanation = "Testing alternative explanations ensures balanced discernment."
                    )
                )
            )
        ),

        // Level 9: STEELMAN
        LevelDefinition(
            levelNumber = 9,
            title = "Steelman",
            subtitle = "Be Fair Before You Challenge",
            skill = DiscernmentSkill.STEELMAN,
            whyItMatters = "You cannot reliably evaluate an argument you have misunderstood or deliberately weakened. Represent the strongest reasonable case before you test it.",
            claimToExamine = "“Christians should not assume that every difference in emphasis between Old Testament passages and Jesus' teaching proves that the Bible presents two different Gods. They should examine the relevant passages in their literary, historical, and theological contexts before reaching that conclusion.”",
            learningPoint = "Fairness strengthens discernment; it does not require agreement. Represent the strongest reasonable case before you challenge.",
            challengeType = ChallengeType.STEELMAN,
            hints = HintDefinition(
                level1Question = "Which option avoids mockery and emotional distortion while capturing the genuine theological rationale?",
                level2Direction = "Eliminate personal attacks, strawman caricatures, and sweeping exaggerations.",
                level3Teaching = "Ask: 'Would someone who holds this position recognize this description as fair and accurate?'"
            ),
            steelmanData = SteelmanData(
                targetPosition = "“Christians should not assume that every difference in emphasis between Old Testament passages and Jesus' teaching proves that the Bible presents two different Gods. They should examine the relevant passages in their literary, historical, and theological contexts before reaching that conclusion.”",
                mainQuestion = "Which option represents the strongest, fairest representation of this position?",
                mainOptions = listOf(
                    ChallengeOption(
                        id = "opt_a",
                        text = "“This position says that all biblical passages are easy to reconcile and no difficult questions remain.”",
                        isCorrect = false,
                        explanation = "Strawman: The position does not claim questions are easy; it asks for careful contextual examination."
                    ),
                    ChallengeOption(
                        id = "opt_b",
                        text = "“This position argues that differences in emphasis require careful contextual and theological examination before a conclusion about God's identity is justified.”",
                        isCorrect = true,
                        explanation = "Strongest and fairest representation! It accurately articulates the position's methodology and qualifications without polemical distortion."
                    ),
                    ChallengeOption(
                        id = "opt_c",
                        text = "“This position rejects every question about biblical judgment and love.”",
                        isCorrect = false,
                        explanation = "Distortion: The position encourages examining questions in context rather than rejecting them."
                    ),
                    ChallengeOption(
                        id = "opt_d",
                        text = "“This position claims that anyone who disagrees with it has not read the Bible.”",
                        isCorrect = false,
                        explanation = "Ad hominem strawman: Adds an unestablished arrogant motive that the statement never made."
                    )
                ),
                constructionClaim = "“Personal spiritual experience can be an important part of a Christian's understanding of God's guidance.”",
                constructionConsiderations = listOf(
                    SteelmanConsideration(
                        id = "sc_1",
                        text = "Personal experiences can be deeply meaningful to the person who has them.",
                        isHelpfulForStrongFairCase = true,
                        roleType = "Fair Recognition"
                    ),
                    SteelmanConsideration(
                        id = "sc_2",
                        text = "Christians may interpret experiences through Scripture, prayer, community, and existing theological commitments.",
                        isHelpfulForStrongFairCase = true,
                        roleType = "Reasonable Context"
                    ),
                    SteelmanConsideration(
                        id = "sc_3",
                        text = "An experience's emotional intensity does not independently establish its supernatural source.",
                        isHelpfulForStrongFairCase = true,
                        roleType = "Necessary Boundary"
                    ),
                    SteelmanConsideration(
                        id = "sc_4",
                        text = "Different people can interpret similar internal experiences in contradictory ways.",
                        isHelpfulForStrongFairCase = true,
                        roleType = "Critical Balance"
                    ),
                    SteelmanConsideration(
                        id = "sc_5",
                        text = "Claims of divine guidance require scriptural testing before being treated as authoritative doctrine.",
                        isHelpfulForStrongFairCase = true,
                        roleType = "Doctrinal Safeguard"
                    )
                ),
                evaluationRepresentations = listOf(
                    PositionRepresentation(
                        id = "rep_1",
                        title = "Representation 1: The Simplistic Caricature",
                        statement = "“This view claims emotional experiences are completely worthless and Christians should ignore personal feelings altogether.”",
                        isFairSteelman = false,
                        feedback = "Fails criterion 1 & 5: It distorts the claim into an extreme strawman that ignores the position's actual value on personal experience."
                    ),
                    PositionRepresentation(
                        id = "rep_2",
                        title = "Representation 2: The Calibrated Steelman",
                        statement = "“This view holds that personal spiritual experiences can be a meaningful aspect of Christian life when evaluated within biblical boundaries, but cannot replace Scripture as an independent source of doctrine.”",
                        isFairSteelman = true,
                        feedback = "Passes all criteria: Accurately preserves the core claim, includes essential qualifications, recognizes evidence, and avoids polemical exaggeration."
                    ),
                    PositionRepresentation(
                        id = "rep_3",
                        title = "Representation 3: The Unchecked Overstatement",
                        statement = "“This view claims that any subjective impression a believer feels is infallible revelation from God.”",
                        isFairSteelman = false,
                        feedback = "Fails criterion 2 & 5: It strips away all boundaries and inflates certainty beyond what the position argued."
                    )
                ),
                evaluationCriteria = listOf(
                    SteelmanCriterion(id = "crit_1", question = "1. Does it preserve the central claim?"),
                    SteelmanCriterion(id = "crit_2", question = "2. Does it include important qualifications?"),
                    SteelmanCriterion(id = "crit_3", question = "3. Does it avoid adding motives that were not established?"),
                    SteelmanCriterion(id = "crit_4", question = "4. Does it recognise relevant evidence?"),
                    SteelmanCriterion(id = "crit_5", question = "5. Does it avoid exaggerating the position's certainty?")
                ),
                investigateQuestion = "Now that you have represented the position fairly, what is the most important question you would investigate?",
                investigateOptions = listOf(
                    ChallengeOption(
                        id = "inv_1",
                        text = "How biblical authors themselves navigate the relationship between God's holy justice and his redemptive love across both testaments.",
                        isCorrect = true,
                        explanation = "A substantive investigation into the biblical text and theological coherence, avoiding personal attacks."
                    ),
                    ChallengeOption(
                        id = "inv_2",
                        text = "What personal or emotional motives the speaker has for defending the Old Testament.",
                        isCorrect = false,
                        explanation = "Focusing on motives psychologizes the speaker rather than testing the argument's evidence."
                    ),
                    ChallengeOption(
                        id = "inv_3",
                        text = "How to write a public critique that makes the opposing position look as foolish as possible.",
                        isCorrect = false,
                        explanation = "Polemical mockery violates the spirit of Christian charity and discernment."
                    )
                )
            )
        ),

        // Level 10: COUNTERCASE
        LevelDefinition(
            levelNumber = 10,
            title = "Countercase",
            subtitle = "Addressing the Argument Itself",
            skill = DiscernmentSkill.COUNTERCASE,
            whyItMatters = "A valid counterargument addresses the actual premises and evidence, rather than changing the subject or insulting motives.",
            claimToExamine = "“Paul wrote Hebrews because the theology is Pauline and the early church universally attributed it to him.”",
            learningPoint = "A good counterargument addresses the actual argument. Deflectors, insults, and diversions are signs of a weak case.",
            challengeType = ChallengeType.COUNTERCASE,
            hints = HintDefinition(
                level1Question = "Does this objection challenge the premise, the bridge, or the conclusion directly?",
                level2Direction = "Distinguish between irrelevant tangents and direct rebuttals.",
                level3Teaching = "Counterarguments should be surgical: show why the premise is false or why the conclusion does not follow."
            ),
            countercaseData = CountercaseData(
                centralClaim = "“Paul wrote Hebrews because the theology is Pauline and the early church universally attributed it to him.”",
                objectionItems = listOf(
                    ObjectionClassificationItem(
                        id = "resp_1",
                        responseText = "“Anyone who questions Paul's authorship is just trying to undermine the authority and inspiration of Scripture.”",
                        correctClassification = ObjectionResponseClassification.AD_HOMINEM,
                        feedbackExplanation = "Personal attack (Ad Hominem): Attacks the questioner's perceived motives and spiritual integrity rather than examining the historical or linguistic argument."
                    ),
                    ObjectionClassificationItem(
                        id = "resp_2",
                        responseText = "“No, Paul definitely did not write Hebrews; someone else did.”",
                        correctClassification = ObjectionResponseClassification.CONTRADICTORY_ASSERTION,
                        feedbackExplanation = "Contradictory Assertion: Merely denies the conclusion without providing any evidence, premise analysis, or supporting reasons."
                    ),
                    ObjectionClassificationItem(
                        id = "resp_3",
                        responseText = "“Early church attribution was not universal: Origen of Alexandria explicitly observed that 'who wrote the epistle, in truth God knows' (Eusebius, Hist. Eccl. 6.25.14), Tertullian ascribed it to Barnabas (De Pudicitia 20), and the Church of Rome long hesitated because the polished Greek syntax differs noticeably from Paul's acknowledged epistles (Eusebius 3.3.5).”",
                        correctClassification = ObjectionResponseClassification.SUBSTANTIVE_COUNTERCASE,
                        feedbackExplanation = "Substantive Countercase: Directly refutes the factual premise of 'universal attribution' with primary historical witnesses and stylistic evidence while distinguishing authorship from canonical authority."
                    ),
                    ObjectionClassificationItem(
                        id = "resp_4",
                        responseText = "“Hebrews is such an inspiring and spiritually rich book that who wrote it does not even matter in the slightest.”",
                        correctClassification = ObjectionResponseClassification.DIVERSION,
                        feedbackExplanation = "Diversion / Avoidance: Changes the subject to devotional appreciation and evades evaluating whether the historical proposition is true."
                    )
                ),
                componentCards = listOf(
                    CountercaseComponentCard(
                        id = "comp_target",
                        componentType = CountercaseComponentType.TARGET,
                        text = "Target Premise: The claim that the early church universally attributed the epistle to the Apostle Paul.",
                        explanation = "Isolates the exact factual premise that the countercase sets out to test."
                    ),
                    CountercaseComponentCard(
                        id = "comp_reason",
                        componentType = CountercaseComponentType.REASON,
                        text = "Reason: Historical church records demonstrate widespread awareness of distinct vocabulary, polished rhetoric, and early diversity of opinion regarding authorship.",
                        explanation = "Explains the logical reason why the targeted premise cannot be sustained as an absolute claim."
                    ),
                    CountercaseComponentCard(
                        id = "comp_support",
                        componentType = CountercaseComponentType.SUPPORT,
                        text = "Support: Origen wrote 'Who wrote the epistle, in truth God knows' (Eusebius, Hist. Eccl. 6.25.14), and Eusebius noted that early Roman tradition did not attribute it to Paul (Hist. Eccl. 3.3.5).",
                        explanation = "Provides checkable primary historical evidence and documented quotations."
                    ),
                    CountercaseComponentCard(
                        id = "comp_limit",
                        componentType = CountercaseComponentType.LIMIT,
                        text = "Limit: This countercase challenges certainty regarding the human author's identity; it does NOT question the canonical inspiration, apostolic authority, or theological truth of Hebrews.",
                        explanation = "Maintains calibrated boundaries: refutes the specific premise without exceeding the scope of the evidence or conflating authorship with canonical authority."
                    )
                ),
                mainQuestion = "Which response constitutes a valid, substantive countercase rather than an attack on character or a diversion?",
                mainOptions = listOf(
                    ChallengeOption(
                        id = "cc_opt_a",
                        text = "Response 1: Accusing critics of having ungodly motives to weaken Scripture.",
                        isCorrect = false,
                        explanation = "Ad Hominem: Attacks motive instead of addressing the factual premise."
                    ),
                    ChallengeOption(
                        id = "cc_opt_b",
                        text = "Response 3: Documenting that early witnesses like Origen (Hist. Eccl. 6.25), Tertullian, and Eusebius record divided attribution and distinct Greek style.",
                        isCorrect = true,
                        explanation = "Substantive Countercase! Directly disproves the 'universal attribution' premise using checkable primary historical evidence."
                    ),
                    ChallengeOption(
                        id = "cc_opt_c",
                        text = "Response 4: Declaring that the book's inspiration makes authorship irrelevant.",
                        isCorrect = false,
                        explanation = "Diversion: Evades testing the proposition altogether."
                    ),
                    ChallengeOption(
                        id = "cc_opt_d",
                        text = "Response 2: Flatly asserting that someone else wrote it without reasons.",
                        isCorrect = false,
                        explanation = "Mere contradictory assertion without supporting evidence."
                    )
                )
            )
        ),

        // Level 11: REVERSE THE LENS [HYPOTHETICAL EXERCISE]
        LevelDefinition(
            levelNumber = 11,
            title = "Reverse the Lens [Hypothetical Exercise]",
            subtitle = "Hypothetical Case Study: Testing Expected vs Actual Evidence",
            skill = DiscernmentSkill.INDEPENDENCE,
            whyItMatters = "Testing historical and spiritual claims requires reversing the lens: what artifacts, testimonies, or texts should exist if this is true?",
            claimToExamine = "HYPOTHETICAL CASE STUDY: “This secret gospel contains the true, suppressed teachings spoken directly by Jesus to his disciples, hidden by church councils until now.”",
            learningPoint = "If a claim is true, what should we expect to find? Testing claims against expected evidence guards against conspiracies. Distinguish absence of evidence from evidence of absence.",
            challengeType = ChallengeType.REVERSE_THE_LENS,
            hints = HintDefinition(
                level1Question = "If Jesus taught this publicly, would early manuscripts and immediate apostolic writings show any trace of it?",
                level2Direction = "Look for historical continuity versus late second/third century Gnostic divergence.",
                level3Teaching = "Claims of 'suppressed secret truths' fall apart when evaluated against early first-century manuscript chains."
            ),
            reverseTheLensData = ReverseTheLensData(
                centralClaim = "HYPOTHETICAL CASE STUDY: “This secret gospel contains the true, suppressed teachings spoken directly by Jesus to his disciples, hidden by church councils until now.”",
                hypotheticalNotice = "HYPOTHETICAL CASE STUDY • HISTORICAL SAFEGUARDS: This exercise evaluates a hypothetical manuscript claim. Ask: If this were an authentic 1st-century teaching from Jesus, what historical evidence would we expect to find? Safeguards: (1) Absence of expected evidence across decentralized communities is genuine evidence against early origin; (2) A late copy date (350 AD) establishes copying, not 1st-century origin; (3) An isolated sectarian text proves sectarian use, not universal early belief; (4) Universal suppression claims require proportional documentary evidence.",
                expectedCategories = listOf(
                    ExpectedEvidenceCategory(
                        id = "ev_cat_1",
                        title = "Early Manuscript Attestation (1st–2nd Century)",
                        description = "Physical papyri fragments or Greek copies dating within 100 years of Jesus' ministry.",
                        isExpectedIfClaimTrue = true,
                        whatItEstablishes = "Establishes proximity in time and geographical continuity with 1st-century Judaea.",
                        whatItCannotEstablish = "Does not prove divine inspiration by itself, but confirms early circulation."
                    ),
                    ExpectedEvidenceCategory(
                        id = "ev_cat_2",
                        title = "Citations by Early Apostolic Witnesses (90–160 AD)",
                        description = "Direct quotations or mentions in Clement of Rome, Ignatius, Polycarp, or Justin Martyr across independent cities.",
                        isExpectedIfClaimTrue = true,
                        whatItEstablishes = "Shows that widespread, decentralized Christian communities knew the teaching before any councils.",
                        whatItCannotEstablish = "Does not settle all doctrinal disputes, but refutes the claim of total suppression."
                    ),
                    ExpectedEvidenceCategory(
                        id = "ev_cat_3",
                        title = "Authentic 1st-Century Palestinian Cultural Idioms",
                        description = "Aramaic linguistic markers, Second Temple Jewish customs, and accurate geography of pre-70 AD Jerusalem.",
                        isExpectedIfClaimTrue = true,
                        whatItEstablishes = "Demonstrates an authentic historical milieu matching the life of Jesus.",
                        whatItCannotEstablish = "Does not guarantee divine inspiration by itself."
                    ),
                    ExpectedEvidenceCategory(
                        id = "ev_cat_4",
                        title = "Isolated Late 3rd/4th-Century Coptic Codices",
                        description = "Single-copy texts discovered buried in desert jars dating 300+ years after Jesus.",
                        isExpectedIfClaimTrue = false,
                        whatItEstablishes = "Establishes what a specific late ascetic sect read in 350 AD.",
                        whatItCannotEstablish = "Cannot establish that Jesus or his original disciples taught it in 30 AD."
                    ),
                    ExpectedEvidenceCategory(
                        id = "ev_cat_5",
                        title = "Late Neo-Platonic / Gnostic Philosophical Vocabulary",
                        description = "Abstract cosmological systems (Demiurge, Archons, Pleroma) originating in 2nd-century Alexandria.",
                        isExpectedIfClaimTrue = false,
                        whatItEstablishes = "Establishes influence of later Hellenistic philosophical movements.",
                        whatItCannotEstablish = "Completely inconsistent with 1st-century Galilean Jewish preaching."
                    ),
                    ExpectedEvidenceCategory(
                        id = "ev_cat_6",
                        title = "Conspiracy Claim of 1st-Century Universal Suppression",
                        description = "The assertion that a centralized authority successfully eradicated every trace from Gaul to Mesopotamia.",
                        isExpectedIfClaimTrue = false,
                        whatItEstablishes = "An unevidenced narrative assumption.",
                        whatItCannotEstablish = "Ignores that early churches were persecuted, decentralized, and lacked any police or empire-wide censorship apparatus."
                    ),
                    ExpectedEvidenceCategory(
                        id = "ev_cat_7",
                        title = "Thematic Continuity with Earliest Apostolic Proclamation",
                        description = "Coherence with the core gospel of Jesus' bodily crucifixion, resurrection, and grace (1 Cor 15:3-4).",
                        isExpectedIfClaimTrue = true,
                        whatItEstablishes = "Consistency with the oldest documented apostolic proclamation.",
                        whatItCannotEstablish = "Does not preclude unique emphases, but exposes radical contradictions."
                    )
                ),
                findings = listOf(
                    HypotheticalFinding(
                        id = "finding_a",
                        findingCode = "FINDING A",
                        description = "The text's vocabulary relies heavily on 3rd-century Neo-Platonic philosophical constructs (e.g. 'Pleroma', 'Divine Spark trapped in evil flesh') completely unknown in 1st-century Palestine.",
                        correctEvaluationOptionId = "fa_opt_1",
                        evaluationOptions = listOf(
                            ChallengeOption("fa_opt_1", "Counts strongly against 1st-century origin; reflects 3rd-century sectarian philosophy.", true, "Correct: Vocabulary date-stamps the text centuries after Jesus."),
                            ChallengeOption("fa_opt_2", "Proves Jesus was teaching secret Greek philosophy to his Jewish disciples.", false, "An unsupported assumption that ignores historical linguistic continuity.")
                        )
                    ),
                    HypotheticalFinding(
                        id = "finding_b",
                        findingCode = "FINDING B",
                        description = "No church father, Roman historian, or Jewish polemicist mentions or cites this text anywhere prior to 280 AD.",
                        correctEvaluationOptionId = "fb_opt_1",
                        evaluationOptions = listOf(
                            ChallengeOption("fb_opt_1", "Demonstrates historical absence: it was unknown in early decentralized church networks.", true, "Correct: Total absence across independent centers contradicts early apostolic origin."),
                            ChallengeOption("fb_opt_2", "Proves that the suppression conspiracy was 100% effective in all nations.", false, "Conspiracy thinking: Treating absence of evidence as proof of conspiracy.")
                        )
                    ),
                    HypotheticalFinding(
                        id = "finding_c",
                        findingCode = "FINDING C",
                        description = "Historical documentation shows early Christian congregations in 100 AD were scattered, illegal, often hiding in homes, with zero centralized empire-wide control.",
                        correctEvaluationOptionId = "fc_opt_1",
                        evaluationOptions = listOf(
                            ChallengeOption("fc_opt_1", "Dismantles the hidden premise of a centralized 1st-century suppression machine.", true, "Correct: You cannot have a worldwide suppression council before organized imperial communication existed."),
                            ChallengeOption("fc_opt_2", "Shows that Rome assisted Christians in suppressing Gnostic texts.", false, "Factually false: Rome was persecuting Christians at this time.")
                        )
                    ),
                    HypotheticalFinding(
                        id = "finding_d",
                        findingCode = "FINDING D",
                        description = "The earliest and only surviving manuscript is a Coptic translation written around 350 AD in Upper Egypt.",
                        correctEvaluationOptionId = "fd_opt_1",
                        evaluationOptions = listOf(
                            ChallengeOption("fd_opt_1", "Confirms late local sectarian usage; fails to establish 1st-century provenance.", true, "Correct: Physical artifact proves 4th-century Egyptian circulation, not 1st-century authorship."),
                            ChallengeOption("fd_opt_2", "Guarantees direct preservation from the hands of the Apostle Thomas.", false, "A leap across three centuries without manuscript bridge evidence.")
                        )
                    )
                ),
                calibratedConclusionQuestion = "Based on reversing the lens—comparing expected evidence with actual findings—what is the calibrated conclusion?",
                calibratedConclusionOptions = listOf(
                    ChallengeOption(
                        id = "conc_opt_a",
                        text = "The claim fails the expected evidence test: the document exhibits 3rd-century philosophical vocabulary and lacks any 1st-century attestation, making apostolic origin historically untenable.",
                        isCorrect = true,
                        explanation = "Calibrated conclusion! By evaluating what authentic 1st-century origin would require vs what is found, you grounded the verdict in checkable evidence."
                    ),
                    ChallengeOption(
                        id = "conc_opt_b",
                        text = "Because we cannot time-travel, both the traditional view and the secret gospel claim are equally likely.",
                        isCorrect = false,
                        explanation = "False equivalence: Thousands of early manuscript witnesses exist for canonical Gospels, whereas this text has zero early witnesses."
                    ),
                    ChallengeOption(
                        id = "conc_opt_c",
                        text = "We should reject it solely because church councils labeled it heretical without looking at the evidence.",
                        isCorrect = false,
                        explanation = "Appeal to authority: Truth Lens trains discernment through evidence and reasoning, not unexamined decrees."
                    )
                )
            )
        ),

        // Level 12: THE TRANSFER TEST
        LevelDefinition(
            levelNumber = 12,
            title = "The Transfer Test",
            subtitle = "Independent Discernment in the Wild",
            skill = DiscernmentSkill.CONFIDENCE_CALIBRATION,
            whyItMatters = "The real test of discernment begins when the scaffolding is removed and you encounter a live claim on your own.",
            claimToExamine = "“Because Christians have the Holy Spirit, every spiritual impression a Christian receives should be treated as God's direct revelation.”",
            learningPoint = "The real test begins when the Lens is no longer guiding you. Practice the full loop: Hear, Notice, Peel, Define, Examine, Contextualize, Assess.",
            challengeType = ChallengeType.TRANSFER_TEST,
            hints = HintDefinition(
                level1Question = "Scaffolding removed: Rely on your discernment training.",
                level2Direction = "Notice how Scripture commands testing impressions against God's written word.",
                level3Teaching = "Calibrate your confidence: the Holy Spirit guides, but human minds remain fallible."
            ),
            transferTestData = TransferTestData(
                claimToExamine = "“Because Christians have the Holy Spirit, every spiritual impression a Christian receives should be treated as God's direct revelation.”",
                contextVerses = "1 Thessalonians 5:19–22 (“Test all things; hold fast what is good”); 1 John 4:1 (“Do not believe every spirit, but test the spirits, whether they are of God”); Acts 17:11 (The Bereans “examined the Scriptures daily to see if these things were so”).",
                availableKeyTerms = listOf(
                    "Spiritual impression (subjective feeling or thought)",
                    "Holy Spirit indwelling (divine presence)",
                    "Direct revelation (authoritative divine communication)",
                    "Inerrancy (freedom from error)",
                    "Biblical testing (scrutiny against Scripture)"
                ),
                availableBiblicalAnchors = listOf(
                    "1 Thessalonians 5:19-22: 'Do not quench the Spirit... Test all things; hold fast what is good.'",
                    "1 John 4:1: 'Beloved, do not believe every spirit, but test the spirits, whether they are of God.'",
                    "Jeremiah 17:9: 'The heart is deceitful above all things...'",
                    "Acts 17:11: 'Examined the Scriptures daily to see if these things were so.'"
                ),
                rubricDimensions = listOf(
                    TransferTestRubricDimension("DIM_1", "Claim Isolation", "Isolates the exact proposition without distorting the speaker's meaning."),
                    TransferTestRubricDimension("DIM_2", "Term Definition", "Identifies loaded or ambiguous terms ('impression', 'revelation') requiring precision."),
                    TransferTestRubricDimension("DIM_3", "Evidence Evaluation", "Distinguishes between internal subjective sensations and checkable textual/historical evidence."),
                    TransferTestRubricDimension("DIM_4", "Contextual Reading", "Applies relevant biblical passages in their immediate literary and canonical context."),
                    TransferTestRubricDimension("DIM_5", "Assumption Detection", "Uncovers the unstated assumption: that the human mind channels the Spirit with zero fallibility or emotional distortion."),
                    TransferTestRubricDimension("DIM_6", "Steelman Fairness", "Represents the strongest version of the claim (acknowledging that the Spirit truly guides and comforts believers) before critique."),
                    TransferTestRubricDimension("DIM_7", "Substantive Countercase", "Constructs a reasoned countercase grounded in Scripture's command to test impressions, rather than personal insults."),
                    TransferTestRubricDimension("DIM_8", "Calibrated Conclusion", "Reaches a nuanced, evidence-aligned conclusion rather than binary tribal extremes."),
                    TransferTestRubricDimension("DIM_9", "Epistemic Humility", "Recognizes personal cognitive limits and the essential role of communal testing.")
                ),
                transparentEvaluationNotice = "Because Truth Lens is operating in offline mode, it evaluates your entry based on key discernment concepts, structure, and depth rather than full semantic analysis."
            )
        )
    )

    val dailyBereanClaim = LevelDefinition(
        levelNumber = 101,
        title = "Daily Berean",
        subtitle = "Daily 3-Minute Discernment Practice",
        skill = DiscernmentSkill.CLAIM_CLARITY,
        whyItMatters = "Daily testing keeps your discernment muscles sharp and reflexive.",
        claimToExamine = "“If you have enough faith, God is obligated to heal every sickness in this life immediately.”",
        learningPoint = "True faith trusts God's sovereignty and goodness, rather than treating prayer as a transactional lever that forces God's hand.",
        challengeType = ChallengeType.MULTIPLE_CHOICE,
        hints = HintDefinition(
            level1Question = "What theological assumption is being made about the relationship between human faith and God's will?",
            level2Direction = "Consider Paul's thorn in the flesh (2 Cor 12:7-9) or Jesus in Gethsemane.",
            level3Teaching = "Faith is reliance upon God, not a mechanism of obligation."
        ),
        multipleChoiceOptions = listOf(
            ChallengeOption(
                id = "d1",
                text = "Faith guarantees that God must obey the believer's commands.",
                isCorrect = true,
                explanation = "You accurately isolated the core proposition and its false transactional assumption."
            ),
            ChallengeOption(
                id = "d2",
                text = "God is able to heal.",
                isCorrect = false,
                explanation = "God's ability to heal is not in question; the claim is about whether healing is guaranteed and obligated by human faith."
            ),
            ChallengeOption(
                id = "d3",
                text = "Christians should never pray for sick people.",
                isCorrect = false,
                explanation = "Scripture explicitly commands praying for the sick (James 5:14); the error is claiming an absolute guarantee."
            )
        )
    )

    val atlasConcepts: List<AtlasConcept> = listOf(
        AtlasConcept(
            id = "god_yahweh",
            name = "God & Yahweh",
            shortSummary = "The self-existent Creator who reveals His personal covenant name.",
            fullContext = "The God of the Bible is both transcendent Creator and immanent covenant Lord. In Exodus 3:14 He reveals His name as 'I AM WHO I AM' (Yahweh), uniting sovereign holiness with covenant faithfulness.",
            category = "Theology Proper",
            relations = listOf(
                ConceptRelation("Trinity", RelationType.DEVELOPS_FROM, "Yahweh reveals Himself across the canon in three distinct persons."),
                ConceptRelation("Gnosticism", RelationType.CONTRASTS_WITH, "Gnosticism falsely separated the Old Testament Creator (Demiurge) from the supreme God.")
            )
        ),
        AtlasConcept(
            id = "jesus_christ",
            name = "Jesus the Christ",
            shortSummary = "The historical incarnate Son of God, truly God and truly man.",
            fullContext = "Jesus is not a mere enlightened mystic. He is the eternal Word made flesh (John 1:14), crucified under Pontius Pilate, bodily raised from the dead, and exalted as Lord of all.",
            category = "Christology",
            relations = listOf(
                ConceptRelation("Christ Consciousness", RelationType.CONTRASTS_WITH, "Christ is a historical divine Person and Messianic title, not an impersonal level of consciousness."),
                ConceptRelation("Incarnation", RelationType.RELATED, "The union of fully divine and fully human natures in one Person.")
            )
        ),
        AtlasConcept(
            id = "christ_consciousness",
            name = "Christ Consciousness",
            shortSummary = "A modern New Age and esoteric concept redefining Christ as an inner mental state.",
            fullContext = "In esoteric and New Age teachings, 'Christ' is detached from the historical person Jesus and portrayed as a universal divine spark dormant within all humans. This directly contradicts biblical Christology.",
            category = "Comparative & Esoteric",
            relations = listOf(
                ConceptRelation("Jesus the Christ", RelationType.CONTRASTS_WITH, "Redefines the unique divine Savior into a generic state of self-realization."),
                ConceptRelation("Gnosticism", RelationType.HISTORICALLY_INFLUENCED, "Modern Christ Consciousness draws heavily from ancient Gnostic mystery doctrines.")
            )
        ),
        AtlasConcept(
            id = "trinity",
            name = "The Holy Trinity",
            shortSummary = "One God eternally existing in three co-equal, co-eternal Persons: Father, Son, and Holy Spirit.",
            fullContext = "Christian orthodoxy affirms monotheism (Deut 6:4) while acknowledging that Scripture reveals the Father as God, the Son as God, and the Spirit as God, distinct in person yet identical in divine essence.",
            category = "Theology Proper",
            relations = listOf(
                ConceptRelation("God & Yahweh", RelationType.RELATED, "One divine essence existing in three persons."),
                ConceptRelation("Salvation", RelationType.RELATED, "Father plans, Son accomplishes, Spirit applies redemption.")
            )
        ),
        AtlasConcept(
            id = "gnosticism",
            name = "Gnosticism",
            shortSummary = "Ancient second-century heresy claiming secret knowledge (gnosis) saves the soul from evil matter.",
            fullContext = "Gnostics held that the material world was created by a flawed lower deity and that salvation came not through Christ's bodily sacrifice for sin, but by awakening the divine spark through secret knowledge.",
            category = "Historical Heresies",
            relations = listOf(
                ConceptRelation("Christ Consciousness", RelationType.HISTORICALLY_INFLUENCED, "Shares the view that salvation is inward self-illumination rather than repentance."),
                ConceptRelation("Incarnation", RelationType.REACTS_AGAINST, "Denied that God truly took on physical flesh (Docetism).")
            )
        )
    )
}
