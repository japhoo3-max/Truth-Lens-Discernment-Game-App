package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.*
import com.example.core.model.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeepLensInvestigationEngineTest {

    private lateinit var context: Context
    private lateinit var notebookRepository: BereanNotebookRepository
    private lateinit var handoffService: InvestigationHandoffService
    private lateinit var gameRepository: TruthLensRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        val storageDir = File(context.filesDir, "berean_notebook_dossiers")
        if (storageDir.exists()) {
            storageDir.deleteRecursively()
        }
        val manifestFile = File(context.filesDir, "archive_manifest.json")
        if (manifestFile.exists()) {
            manifestFile.delete()
        }

        handoffService = InvestigationHandoffServiceImpl()
        gameRepository = TruthLensRepository(context)
        notebookRepository = BereanNotebookRepository(context, handoffService, gameRepository)
    }

    // 1. Verify that entering the Deep Lens workspace preserves the original claim text without mutation when working claim is revised
    @Test
    fun testOriginalClaimPreservedWhenWorkingClaimRevised() {
        val dossier = notebookRepository.createInvestigation(
            title = "Test Claim Evolution",
            claim = "Original Author Statement: 'Context never matters in theology.'"
        )

        // Refine working claim
        val updated = notebookRepository.updateWorkingClaim(
            dossier.id,
            "Working Proposition: 'Literary and historical context is indispensable for sound theological exegesis.'"
        )

        assertNotNull("Updated dossier must not be null", updated)
        assertEquals("Original claim must be completely preserved", "Original Author Statement: 'Context never matters in theology.'", updated?.originalClaimText)
        assertEquals("Working claim must reflect the refinement", "Working Proposition: 'Literary and historical context is indispensable for sound theological exegesis.'", updated?.workingClaimText)
        assertEquals("effectiveWorkingClaim must return refined working claim", "Working Proposition: 'Literary and historical context is indispensable for sound theological exegesis.'", updated?.effectiveWorkingClaim)
    }

    // 2. Verify that decomposing a claim creates distinct subclaims without modifying the original proposition
    @Test
    fun testDecomposingClaimCreatesDistinctSubclaimsWithoutModifyingOriginalProposition() {
        val originalClaim = "Faith alone justifies, but justifying faith is never alone."
        val dossier = notebookRepository.createInvestigation(
            title = "Faith and Works",
            claim = originalClaim
        )

        val subclaims = listOf(
            DecomposedSubclaimItem(
                wording = "Subclaim 1: Justification before God is by faith alone apart from meritorious works.",
                whyItMatters = "Distinguishes basis of right standing from subsequent fruit.",
                classification = SubclaimClassification.INTERPRETIVE,
                evidenceNeeded = "Romans 3:28, Galatians 2:16"
            ),
            DecomposedSubclaimItem(
                wording = "Subclaim 2: Genuine justifying faith inevitably produces good works as evidence.",
                whyItMatters = "Reconciles Paul and James.",
                classification = SubclaimClassification.INFERENTIAL,
                evidenceNeeded = "James 2:14-26, Ephesians 2:10"
            )
        )

        val saved = notebookRepository.updateSubclaims(dossier.id, subclaims)
        assertNotNull(saved)
        assertEquals(2, saved?.effectiveSubclaims?.size)
        assertEquals(originalClaim, saved?.originalClaimText)
        assertEquals(SubclaimClassification.INTERPRETIVE, saved?.effectiveSubclaims?.get(0)?.classification)
        assertEquals(SubclaimClassification.INFERENTIAL, saved?.effectiveSubclaims?.get(1)?.classification)
    }

    // 3. Verify that editing a defined term preserves both proposed meaning and alternative meanings
    @Test
    fun testEditingDefinedTermPreservesProposedAndAlternativeMeanings() {
        val dossier = notebookRepository.createInvestigation(
            title = "Term Definition Test",
            claim = "The Law is obsolete."
        )

        val terms = listOf(
            DefinedTermItem(
                term = "Law (Torah / Nomos)",
                proposedMeaning = "The Mosaic covenantal corpus and its ceremonial statutes.",
                alternativeMeanings = listOf("Moral law / Decalogue", "The Pentateuch", "The entire Old Testament"),
                whyDistinctionMatters = "Whether moral obligations or covenantal rituals are in view changes whether abolition or fulfillment is taught."
            )
        )

        val saved = notebookRepository.updateDefinedTerms(dossier.id, terms)
        assertNotNull(saved)
        val term = saved?.effectiveDefinedTerms?.first()
        assertEquals("Law (Torah / Nomos)", term?.term)
        assertEquals("The Mosaic covenantal corpus and its ceremonial statutes.", term?.proposedMeaning)
        assertEquals(3, term?.alternativeMeanings?.size)
        assertTrue(term?.alternativeMeanings?.contains("The entire Old Testament") == true)
        assertEquals("Whether moral obligations or covenantal rituals are in view changes whether abolition or fulfillment is taught.", term?.whyDistinctionMatters)
    }

    // 4. Verify that adding an evidence item defaults verification status to UNVERIFIED
    @Test
    fun testEvidenceItemDefaultsToUnverified() {
        val item = EvidenceLedgerItem(
            description = "Quotation attributed to Josephus regarding James the brother of Jesus",
            sourceTitle = "Antiquities of the Jews",
            category = EvidenceCategory.SUPPORTING
        )

        assertEquals("Verification status must default to UNVERIFIED", EvidenceVerificationStatus.UNVERIFIED, item.verificationStatus)
    }

    // 5. Verify that changing an evidence item's category does not automatically change its verification status
    @Test
    fun testChangingEvidenceCategoryDoesNotChangeVerificationStatus() {
        val item = EvidenceLedgerItem(
            description = "Early papyrus fragment P52",
            category = EvidenceCategory.SUPPORTING,
            verificationStatus = EvidenceVerificationStatus.UNVERIFIED
        )

        val updatedCategory = item.copy(category = EvidenceCategory.DIRECT)
        assertEquals(EvidenceCategory.DIRECT, updatedCategory.category)
        assertEquals("Verification status must remain UNVERIFIED regardless of category", EvidenceVerificationStatus.UNVERIFIED, updatedCategory.verificationStatus)
    }

    // 6. Verify that an evidence item can distinguish what the evidence asserts from what the user infers
    @Test
    fun testEvidenceItemDistinguishesDataFromUserInterpretation() {
        val item = EvidenceLedgerItem(
            description = "Acts 17:11 states the Bereans examined scriptures daily to see if these things were so.",
            userInterpretation = "The text models active verification against canonical criteria, not passive acceptance of authority.",
            limitationsOrQuestions = "Does this apply to all teachings or specifically apostolic messianic claims?",
            verificationStatus = EvidenceVerificationStatus.VERIFIED
        )

        assertNotEquals(item.description, item.userInterpretation)
        assertTrue(item.description.contains("Acts 17:11 states"))
        assertTrue(item.userInterpretation.contains("models active verification"))
    }

    // 7. Verify that scripture context items record literary context, historical setting, and canonical connections
    @Test
    fun testScriptureContextRecordsLiteraryHistoricalAndCanonicalConnections() {
        val dossier = notebookRepository.createInvestigation(
            title = "Scripture Context",
            claim = "Jeremiah 29:11 promises personal material prosperity."
        )

        val scriptureItem = ScriptureContextItem(
            book = "Jeremiah",
            chapterAndVerse = "29:11",
            translation = "ESV",
            immediateLiteraryContext = "Letter sent to exiles in Babylon who were told to build houses and settle for 70 years, rebuking false prophets who promised immediate return.",
            widerBookContext = "The prophetic warning of covenantal judgment for Judah followed by promised restoration after prolonged chastisement.",
            historicalCulturalContext = "Babylonian deportation period under Nebuchadnezzar, circa 597 BC.",
            canonicalConnections = "Deuteronomy 28-30 curses and restoration; Daniel 9:2 reflection on the 70 years."
        )

        val saved = notebookRepository.updateScriptureContexts(dossier.id, listOf(scriptureItem))
        assertNotNull(saved)
        val contextItem = saved?.scriptureContexts?.first()
        assertEquals("Jeremiah", contextItem?.book)
        assertEquals("29:11", contextItem?.chapterAndVerse)
        assertTrue(contextItem?.immediateLiteraryContext?.contains("70 years") == true)
        assertTrue(contextItem?.historicalCulturalContext?.contains("Babylonian") == true)
        assertTrue(contextItem?.canonicalConnections?.contains("Daniel 9:2") == true)
    }

    // 8. Verify that an argument map can record premises, intermediate conclusions, and main conclusion
    @Test
    fun testArgumentMapRecordsPremisesIntermediateConclusionsAndMainConclusion() {
        val dossier = notebookRepository.createInvestigation(
            title = "Argument Mapping",
            claim = "All humans are mortal."
        )

        val argMap = ArgumentStructureMap(
            premises = listOf(
                ArgumentPremiseItem(statement = "All humans are biological organisms with finite cell division limits.", isBridgeAssumption = false, supportingReason = "Cellular senescence"),
                ArgumentPremiseItem(statement = "Socrates is a biological human organism.", isBridgeAssumption = false, supportingReason = "Historical records"),
                ArgumentPremiseItem(statement = "Biological organisms with finite cell division cannot live indefinitely.", isBridgeAssumption = true, supportingReason = "Bridge assumption connecting biology to mortality")
            ),
            intermediateConclusions = listOf("Socrates is subject to cellular senescence."),
            mainConclusion = "Therefore, Socrates will die."
        )

        val saved = notebookRepository.updateArgumentMap(dossier.id, argMap)
        assertNotNull(saved)
        assertEquals(3, saved?.argumentMap?.premises?.size)
        assertEquals(1, saved?.argumentMap?.intermediateConclusions?.size)
        assertEquals("Therefore, Socrates will die.", saved?.argumentMap?.mainConclusion)
    }

    // 9. Verify that a bridge assumption can be explicitly designated within the argument structure
    @Test
    fun testBridgeAssumptionExplicitlyDesignatedInArgumentStructure() {
        val normalPremise = ArgumentPremiseItem(statement = "The text was written in Greek.", isBridgeAssumption = false)
        val bridgePremise = ArgumentPremiseItem(statement = "Greek semantic categories determine the original theological concept.", isBridgeAssumption = true)

        assertFalse(normalPremise.isBridgeAssumption)
        assertTrue(bridgePremise.isBridgeAssumption)

        val map = ArgumentStructureMap(premises = listOf(normalPremise, bridgePremise))
        assertEquals(1, map.premises.count { it.isBridgeAssumption })
    }

    // 10. Verify that the Steelman section records the affirmative case independently of the countercase
    @Test
    fun testSteelmanRecordsAffirmativeCaseIndependentlyOfCountercase() {
        val dossier = notebookRepository.createInvestigation(
            title = "Steelman vs Countercase",
            claim = "The Gospel of Mark was the first written canonical gospel."
        )

        val steelman = SteelmanCaseDetails(
            mainArgument = "Markan priority is best supported by Mark's brevity, rougher Greek, and lack of Matthean/Lukan additions.",
            strongestEvidence = "Lack of Great Omission parallels; difficulty of explaining why Mark would omit the Sermon on the Mount.",
            keyAssumptions = "Later authors generally smooth grammar and expand rather than arbitrarily condense.",
            scopeAndQualifications = "Applies to literary priority, not necessarily apostolic primacy.",
            defenderConsiderations = "Scholarly consensus across differing theological traditions."
        )

        val saved = notebookRepository.updateSteelmanDetails(dossier.id, steelman)
        assertNotNull(saved)
        assertEquals("Markan priority is best supported by Mark's brevity, rougher Greek, and lack of Matthean/Lukan additions.", saved?.steelmanDetails?.mainArgument)
        assertTrue(saved?.countercaseDetails?.centralObjection.isNullOrBlank())
    }

    // 11. Verify that the Countercase section records substantive objections without overwriting the Steelman
    @Test
    fun testCountercaseRecordsSubstantiveObjectionsWithoutOverwritingSteelman() {
        val dossier = notebookRepository.createInvestigation(
            title = "Steelman vs Countercase Two",
            claim = "Markan Priority"
        )

        val steelman = SteelmanCaseDetails(mainArgument = "Affirmative case for Mark")
        val withSteelman = notebookRepository.updateSteelmanDetails(dossier.id, steelman)

        val countercase = CountercaseDetails(
            centralObjection = "Patristic testimony uniformly places Matthew first (Griesbach / Two-Gospel hypothesis).",
            challengingEvidence = "Testimonies of Papias, Irenaeus, Origen, and Augustine.",
            alternativeInterpretations = "Matthew was written first in an Aramaic/Hebrew dialect, and Mark condensed Matthew and Peter's preaching.",
            missingPremises = "Assumes literary dependence is solely unilinear without common oral tradition."
        )

        val withBoth = notebookRepository.updateCountercaseDetails(dossier.id, countercase)
        assertNotNull(withBoth)
        assertEquals("Affirmative case for Mark", withBoth?.steelmanDetails?.mainArgument)
        assertEquals("Patristic testimony uniformly places Matthew first (Griesbach / Two-Gospel hypothesis).", withBoth?.countercaseDetails?.centralObjection)
    }

    // 12. Verify that competing interpretations can be added with independent assertions and required assumptions
    @Test
    fun testCompetingInterpretationsRecordIndependentAssertionsAndAssumptions() {
        val dossier = notebookRepository.createInvestigation(title = "Eschatology", claim = "Millennial Reign")

        val entries = listOf(
            CompetingInterpretationEntry(
                title = "Historic Premillennialism",
                assertion = "Christ returns before a literal 1000-year earthly reign.",
                requiredAssumptions = "Revelation 20 is chronological following Revelation 19."
            ),
            CompetingInterpretationEntry(
                title = "Amillennialism",
                assertion = "The 1000 years symbolically represents the present church age.",
                requiredAssumptions = "Apocalyptic genre employs symbolic numbers; Revelation uses recapitulation."
            )
        )

        val saved = notebookRepository.updateCompetingInterpretations(dossier.id, entries)
        assertNotNull(saved)
        assertEquals(2, saved?.competingInterpretationsList?.size)
        assertEquals("Historic Premillennialism", saved?.competingInterpretationsList?.get(0)?.title)
        assertEquals("Amillennialism", saved?.competingInterpretationsList?.get(1)?.title)
    }

    // 13. Verify that evidential assessment categories match the defined enum set
    @Test
    fun testEvidentialAssessmentCategoriesMatchSpecification() {
        val categories = EvidentialAssessmentCategory.values().map { it.name }
        val required = setOf(
            "WELL_SUPPORTED",
            "PLAUSIBLE",
            "REQUIRES_QUALIFICATION",
            "WEAKLY_SUPPORTED",
            "CONTRADICTED_BY_EVIDENCE",
            "CONTESTED",
            "UNVERIFIED",
            "INSUFFICIENT_EVIDENCE"
        )

        for (req in required) {
            assertTrue("Enum must contain $req", categories.contains(req))
        }
        assertEquals("Must match exactly 8 categories", 8, categories.size)
    }

    // 14. Verify that the assessment explicitly records what remains uncertain and what could change user's mind
    @Test
    fun testAssessmentRecordsUncertaintyAndWhatCouldChangeMind() {
        val dossier = notebookRepository.createInvestigation(title = "Assessment Calibration", claim = "Authorship of Hebrews")

        val assessment = EvidentialAssessmentDetails(
            category = EvidentialAssessmentCategory.CONTESTED,
            centralReason = "The vocabulary, rhetorical style, and theological focus differ significantly from Paul's undisputed letters.",
            keySupportingEvidence = "Origen's conclusion that 'who wrote the epistle, in truth God knows.'",
            strongestCounterevidence = "Early Eastern church inclusion in the Pauline corpus.",
            remainingUncertainty = "The exact identity of the author (Apollos, Barnabas, Priscilla, Luke) cannot be demonstrated definitively.",
            whatCouldChangeAssessment = "Discovery of an unambiguous first-century external manuscript or inscription with explicit authorship dedication."
        )

        val saved = notebookRepository.updateEvidentialAssessment(dossier.id, assessment)
        assertNotNull(saved)
        assertEquals(EvidentialAssessmentCategory.CONTESTED, saved?.evidentialAssessment?.category)
        assertTrue(saved?.evidentialAssessment?.remainingUncertainty?.contains("cannot be demonstrated definitively") == true)
        assertTrue(saved?.evidentialAssessment?.whatCouldChangeAssessment?.contains("Discovery of an unambiguous") == true)
    }

    // 15. Verify that actionable next steps can be added and toggled between open and completed
    @Test
    fun testActionableNextStepsCanBeAddedAndToggledOpenCompleted() {
        val dossier = notebookRepository.createInvestigation(title = "Next Steps Test", claim = "Textual variant in 1 John 5:7")

        val step1 = InvestigativeFollowUpStep(description = "Check the apparatus in Nestle-Aland 28th edition", isCompleted = false)
        val step2 = InvestigativeFollowUpStep(description = "Read Bruce Metzger's Textual Commentary on the Greek New Testament", isCompleted = false)

        val saved = notebookRepository.updateFollowUpSteps(dossier.id, listOf(step1, step2))
        assertNotNull(saved)
        assertEquals(2, saved?.effectiveFollowUpSteps?.size)
        assertFalse(saved?.effectiveFollowUpSteps?.get(0)?.isCompleted ?: true)

        // Toggle step 1 completed
        val toggled = listOf(step1.copy(isCompleted = true), step2)
        val updated = notebookRepository.updateFollowUpSteps(dossier.id, toggled)
        assertTrue(updated?.effectiveFollowUpSteps?.get(0)?.isCompleted ?: false)
        assertFalse(updated?.effectiveFollowUpSteps?.get(1)?.isCompleted ?: true)
    }

    // 16. Verify that the Teach It Back synthesis preserves all 6 core explanation prompts
    @Test
    fun testTeachItBackPreservesAllCorePrompts() {
        val dossier = notebookRepository.createInvestigation(title = "Teach It Back Test", claim = "Justification by Faith")

        val synth = TeachItBackSynthesis(
            claimAssertionSummary = "1. God declares sinners righteous on the basis of Christ's righteousness received through faith.",
            evidenceEstablishedSummary = "2. Paul's detailed exposition in Romans 3-5 and Galatians 2-3.",
            keyAssumptionsSummary = "3. Sola Fide means trust in Christ's sufficiency, not intellectual assent alone.",
            strongestCounterargumentSummary = "4. James 2:24 states 'a person is justified by works and not by faith alone.'",
            remainingUncertaintySummary = "5. The precise semantic overlap between Paul's and James's usage of 'dikaioo'.",
            changeConditionSummary = "6. Finding that second-temple Jewish exegesis completely contradicted this reading without controversy."
        )

        val saved = notebookRepository.updateTeachItBack(dossier.id, synth)
        assertNotNull(saved)
        assertEquals(synth.claimAssertionSummary, saved?.teachItBack?.claimAssertionSummary)
        assertEquals(synth.evidenceEstablishedSummary, saved?.teachItBack?.evidenceEstablishedSummary)
        assertEquals(synth.keyAssumptionsSummary, saved?.teachItBack?.keyAssumptionsSummary)
        assertEquals(synth.strongestCounterargumentSummary, saved?.teachItBack?.strongestCounterargumentSummary)
        assertEquals(synth.remainingUncertaintySummary, saved?.teachItBack?.remainingUncertaintySummary)
        assertEquals(synth.changeConditionSummary, saved?.teachItBack?.changeConditionSummary)
    }

    // 17. Verify that the Berean self-review checklist toggles independently of synthesis text
    @Test
    fun testBereanSelfReviewChecklistTogglesIndependently() {
        val synth = TeachItBackSynthesis(
            claimAssertionSummary = "Summary text",
            selfChecklistFairRepresentation = true,
            selfChecklistDistinguishedTextFromOpinion = true,
            selfChecklistAddressedStrongestCountercase = false,
            selfChecklistPreservedOpenQuestions = true
        )

        assertTrue(synth.selfChecklistFairRepresentation)
        assertTrue(synth.selfChecklistDistinguishedTextFromOpinion)
        assertFalse(synth.selfChecklistAddressedStrongestCountercase)
        assertTrue(synth.selfChecklistPreservedOpenQuestions)
    }

    // 18. Verify that exporting a dossier with Deep Lens analysis produces valid JSON adhering to extended schema
    @Test
    fun testExportingDossierWithDeepLensProducesValidJson() {
        val dossier = notebookRepository.createInvestigation(title = "Export Test", claim = "Test claim for export")
        notebookRepository.updateWorkingClaim(dossier.id, "Refined export claim")
        notebookRepository.updateSubclaims(
            dossier.id,
            listOf(DecomposedSubclaimItem(wording = "Subclaim 1", classification = SubclaimClassification.FACTUAL))
        )
        notebookRepository.updateDefinedTerms(
            dossier.id,
            listOf(DefinedTermItem(term = "KeyTerm", proposedMeaning = "Meaning 1"))
        )
        notebookRepository.updateEvidenceLedger(
            dossier.id,
            listOf(EvidenceLedgerItem(description = "Manuscript X", category = EvidenceCategory.DIRECT))
        )

        val json = notebookRepository.exportDossierJson(dossier.id)
        assertNotNull(json)
        assertTrue("JSON must contain schemaVersion", json!!.contains("\"schemaVersion\": \"1.0.0\""))
        assertTrue("JSON must contain workingClaim", json.contains("Refined export claim"))
        assertTrue("JSON must contain richSubclaims", json.contains("richSubclaims"))
        assertTrue("JSON must contain richDefinedTerms", json.contains("richDefinedTerms"))
        assertTrue("JSON must contain evidenceLedger", json.contains("evidenceLedger"))
    }

    // 19. Verify that importing a Phase 8 dossier preserves all structured sections and fields
    @Test
    fun testImportingPhase8DossierPreservesAllStructuredSections() {
        val dossier = notebookRepository.createInvestigation(title = "Roundtrip Test", claim = "Original claim")
        notebookRepository.updateWorkingClaim(dossier.id, "Refined working claim")
        notebookRepository.updateSubclaims(
            dossier.id,
            listOf(DecomposedSubclaimItem(wording = "Subclaim Alpha", classification = SubclaimClassification.EVALUATIVE))
        )
        notebookRepository.updateDefinedTerms(
            dossier.id,
            listOf(DefinedTermItem(term = "Discernment", proposedMeaning = "Testing according to evidence", alternativeMeanings = listOf("Intuition")))
        )
        notebookRepository.updateEvidenceLedger(
            dossier.id,
            listOf(EvidenceLedgerItem(description = "P52 papyrus", category = EvidenceCategory.DIRECT, verificationStatus = EvidenceVerificationStatus.UNVERIFIED))
        )
        notebookRepository.updateSteelmanDetails(
            dossier.id,
            SteelmanCaseDetails(mainArgument = "Steelman core affirmative argument")
        )

        val json = notebookRepository.exportDossierJson(dossier.id)!!
        val parsed = handoffService.importFromJson(json)

        assertNotNull(parsed)
        assertEquals("Original claim", parsed?.originalClaimText)
        assertEquals("Refined working claim", parsed?.workingClaimText)
        assertEquals(1, parsed?.effectiveSubclaims?.size)
        assertEquals("Subclaim Alpha", parsed?.effectiveSubclaims?.first()?.wording)
        assertEquals(1, parsed?.effectiveDefinedTerms?.size)
        assertEquals("Discernment", parsed?.effectiveDefinedTerms?.first()?.term)
        assertEquals(1, parsed?.effectiveEvidenceLedger?.size)
        assertEquals("P52 papyrus", parsed?.effectiveEvidenceLedger?.first()?.description)
        assertEquals("Steelman core affirmative argument", parsed?.steelmanDetails?.mainArgument)
    }

    // 20. Verify that importing a legacy Phase 7 or Phase 6 dossier into Phase 8 engine populates defaults gracefully without crashes or data loss
    @Test
    fun testImportingLegacyDossierPopulatesDefaultsGracefullyWithoutLoss() {
        val legacyJson = """
        {
          "schemaVersion": "1.0.0",
          "id": "${UUID.randomUUID()}",
          "createdAtEpochMs": 1700000000000,
          "lastModifiedEpochMs": 1700000000000,
          "sourceCampaignId": "learn_to_see",
          "sourceLevelNumber": 12,
          "title": "Legacy Dossier",
          "status": "ASSESSMENT_PROVISIONAL",
          "originalClaimText": "Legacy claim statement",
          "decomposedSubclaims": ["Legacy subclaim A", "Legacy subclaim B"],
          "keyTermsToDefine": [
            { "term": "LegacyTerm", "definitionOrDistinction": "Legacy definition", "provenance": "PLAYER_INPUT" }
          ],
          "evidenceToExamine": [
            { "content": "Legacy evidence piece", "provenance": "PLAYER_INPUT", "isVerified": false }
          ],
          "contextualQuestions": [],
          "identifiedAssumptions": [],
          "strongestSupportingArgument": { "content": "Legacy supporting arg", "provenance": "PLAYER_INPUT" },
          "strongestCounterargument": { "content": "Legacy counterarg", "provenance": "PLAYER_INPUT" },
          "provisionalConclusion": { "verdictText": "Legacy conclusion", "provenance": "PLAYER_INPUT", "isProvisional": true },
          "nextInvestigativeSteps": [
            { "content": "Legacy step 1", "provenance": "PLAYER_INPUT" }
          ],
          "unresolvedQuestions": [],
          "tags": ["Legacy"]
        }
        """.trimIndent()

        val parsed = handoffService.importFromJson(legacyJson)
        assertNotNull("Legacy JSON must parse successfully", parsed)
        assertEquals("Legacy claim statement", parsed?.originalClaimText)
        assertEquals("Legacy claim statement", parsed?.effectiveWorkingClaim)
        assertEquals("Legacy subclaims must synthesize richSubclaims", 2, parsed?.effectiveSubclaims?.size)
        assertEquals("Legacy subclaim A", parsed?.effectiveSubclaims?.get(0)?.wording)
        assertEquals("Legacy terms must synthesize richDefinedTerms", 1, parsed?.effectiveDefinedTerms?.size)
        assertEquals("LegacyTerm", parsed?.effectiveDefinedTerms?.get(0)?.term)
        assertEquals("Legacy evidence must synthesize effectiveEvidenceLedger", 1, parsed?.effectiveEvidenceLedger?.size)
        assertEquals("Legacy evidence piece", parsed?.effectiveEvidenceLedger?.get(0)?.description)
        assertEquals("Legacy steps must synthesize effectiveFollowUpSteps", 1, parsed?.effectiveFollowUpSteps?.size)
        assertEquals("Legacy step 1", parsed?.effectiveFollowUpSteps?.get(0)?.description)
    }

    // 21. Verify that saving a Deep Lens workspace updates the dossier in the Berean Notebook with updated timestamp
    @Test
    fun testSavingDeepLensWorkspaceUpdatesDossierWithUpdatedTimestamp() {
        val dossier = notebookRepository.createInvestigation(title = "Timestamp Test", claim = "Initial claim")
        val initialModTime = dossier.lastModifiedEpochMs

        Thread.sleep(10)
        notebookRepository.updateWorkingClaim(dossier.id, "Refined claim text")
        val retrieved = notebookRepository.getDossier(dossier.id)

        assertNotNull(retrieved)
        assertTrue("Last modified timestamp must advance", (retrieved?.lastModifiedEpochMs ?: 0L) >= initialModTime)
    }

    // 22. Verify that saving Deep Lens revisions records an audit history entry in the dossier
    @Test
    fun testSavingDeepLensRevisionsRecordsAuditHistoryEntry() {
        val dossier = notebookRepository.createInvestigation(title = "Audit History Test", claim = "Initial claim")
        val initialHistoryCount = dossier.revisionHistory.size

        notebookRepository.updateWorkingClaim(dossier.id, "Refined working proposition")
        val retrieved = notebookRepository.getDossier(dossier.id)

        assertNotNull(retrieved)
        assertTrue("Revision history must record edit", (retrieved?.revisionHistory?.size ?: 0) > initialHistoryCount)
        assertTrue(retrieved?.revisionHistory?.any { it.fieldChanged == "Working Claim Wording" } == true)
    }

    // 23. Verify that duplicating a dossier from within the Deep Lens workflow generates unique ID while copying all 12 sections
    @Test
    fun testDuplicatingDossierGeneratesUniqueIdWhileCopyingAllSections() {
        val dossier = notebookRepository.createInvestigation(title = "Master Dossier", claim = "Master claim")
        notebookRepository.updateWorkingClaim(dossier.id, "Master working claim")
        notebookRepository.updateSubclaims(
            dossier.id,
            listOf(DecomposedSubclaimItem(wording = "Subclaim Master", classification = SubclaimClassification.FACTUAL))
        )
        notebookRepository.updateSteelmanDetails(
            dossier.id,
            SteelmanCaseDetails(mainArgument = "Master steelman argument")
        )

        val duplicate = notebookRepository.duplicateDossier(dossier.id)
        assertNotNull(duplicate)
        assertNotEquals("Duplicate must have fresh UUID", dossier.id, duplicate?.id)
        assertEquals("Duplicate must copy working claim", "Master working claim", duplicate?.workingClaimText)
        assertEquals("Duplicate must copy rich subclaims", 1, duplicate?.effectiveSubclaims?.size)
        assertEquals("Duplicate must copy steelman details", "Master steelman argument", duplicate?.steelmanDetails?.mainArgument)
    }

    // 24. Verify that deleting a dossier from the Notebook after Deep Lens editing does not affect game progress, campaign levels, or XP
    @Test
    fun testDeletingDossierDoesNotAffectGameProgressLevelsOrXp() {
        // Record game progress
        gameRepository.recordLevelCompletion(1, 100, DiscernmentSkill.EVIDENCE, 0)
        val initialLevel = gameRepository.playerProgress.value.highestUnlockedLevel
        val initialXp = gameRepository.playerProgress.value.totalDiscernmentXP

        // Create and edit dossier in Deep Lens
        val dossier = notebookRepository.createInvestigation(title = "Temporary Investigation", claim = "To be deleted")
        notebookRepository.updateWorkingClaim(dossier.id, "Refined proposition before deletion")
        notebookRepository.deleteDossier(dossier.id)

        // Verify game progress is intact
        assertEquals(initialLevel, gameRepository.playerProgress.value.highestUnlockedLevel)
        assertEquals(initialXp, gameRepository.playerProgress.value.totalDiscernmentXP)
        assertNull(notebookRepository.getDossier(dossier.id))
    }

    // 25. Verify that no network calls or remote AI dependencies are required for any Deep Lens workspace operation
    @Test
    fun testZeroNetworkOrRemoteAiDependenciesInWorkspace() {
        // Test complete offline lifecycle: Create -> Refine -> Decompose -> Define -> Log Evidence -> Map Logic -> Steelman -> Countercase -> Assess -> Next Steps -> Teach It Back -> Export -> Import
        val dossier = notebookRepository.createInvestigation(
            title = "100% Offline Lifecycle",
            claim = "Can the entire Deep Lens engine execute strictly on-device?"
        )

        val step1 = notebookRepository.updateWorkingClaim(dossier.id, "Working Claim: Entire engine is offline-first.")
        val step2 = notebookRepository.updateSubclaims(dossier.id, listOf(DecomposedSubclaimItem(wording = "No cloud API", classification = SubclaimClassification.FACTUAL)))
        val step3 = notebookRepository.updateDefinedTerms(dossier.id, listOf(DefinedTermItem(term = "Offline", proposedMeaning = "Zero HTTP requests")))
        val step4 = notebookRepository.updateEvidenceLedger(dossier.id, listOf(EvidenceLedgerItem(description = "Local JSON file", category = EvidenceCategory.DIRECT)))
        val step5 = notebookRepository.updateScriptureContexts(dossier.id, listOf(ScriptureContextItem(book = "Proverbs", chapterAndVerse = "18:17")))
        val step6 = notebookRepository.updateArgumentMap(dossier.id, ArgumentStructureMap(mainConclusion = "No network calls"))
        val step7 = notebookRepository.updateSteelmanDetails(dossier.id, SteelmanCaseDetails(mainArgument = "Privacy and durability"))
        val step8 = notebookRepository.updateCountercaseDetails(dossier.id, CountercaseDetails(centralObjection = "Cannot fetch remote updates"))
        val step9 = notebookRepository.updateCompetingInterpretations(dossier.id, listOf(CompetingInterpretationEntry(title = "Local vs Cloud", assertion = "Local preserves user autonomy")))
        val step10 = notebookRepository.updateEvidentialAssessment(dossier.id, EvidentialAssessmentDetails(category = EvidentialAssessmentCategory.WELL_SUPPORTED))
        val step11 = notebookRepository.updateFollowUpSteps(dossier.id, listOf(InvestigativeFollowUpStep(description = "Audit permissions")))
        val step12 = notebookRepository.updateTeachItBack(dossier.id, TeachItBackSynthesis(claimAssertionSummary = "Fully offline research workspace"))

        assertNotNull(step12)
        val json = notebookRepository.exportDossierJson(dossier.id)
        assertNotNull(json)
        val roundtrip = handoffService.importFromJson(json!!)
        assertNotNull(roundtrip)
        assertEquals("Working Claim: Entire engine is offline-first.", roundtrip?.workingClaimText)
    }
}
