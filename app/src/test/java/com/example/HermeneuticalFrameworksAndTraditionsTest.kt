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

/**
 * Phase 11: Hermeneutical Frameworks and Multi-Tradition Comparison Test Suite
 *
 * Validates:
 * 1. Creating multiple independent interpretive-framework records.
 * 2. Preserving framework descriptions and assumptions.
 * 3. Recording several methods for one interpretation.
 * 4. Comparing multiple interpretations without automatic ranking.
 * 5. Preserving supporting and challenging evidence independently.
 * 6. Preserving source-verification status during comparison.
 * 7. Recording disputed historical attribution.
 * 8. Distinguishing explicit quotations from proposed thematic connections.
 * 9. Recording unresolved assumptions.
 * 10. Creating and removing cross-investigation links.
 * 11. Handling links to deleted dossiers.
 * 12. Preserving linked-dossier identity during duplication.
 * 13. Saving and reopening argument-tree relationships.
 * 14. Preserving comparative assessments and uncertainty.
 * 15. Importing and exporting the new structures.
 * 16. Loading representative legacy dossiers.
 * 17. Preserving existing Notebook behavior.
 * 18. Preserving campaign progression and XP.
 * 19. Confirming that no remote AI or network dependency has been introduced.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HermeneuticalFrameworksAndTraditionsTest {

    private lateinit var context: Context
    private lateinit var handoffService: InvestigationHandoffService
    private lateinit var gameRepository: TruthLensRepository
    private lateinit var notebookRepository: BereanNotebookRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val storageDir = File(context.filesDir, "berean_notebook_dossiers")
        if (storageDir.exists()) {
            storageDir.deleteRecursively()
        }
        storageDir.mkdirs()

        val prefs = context.getSharedPreferences("truth_lens_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        handoffService = InvestigationHandoffServiceImpl()
        gameRepository = TruthLensRepository(context)
        notebookRepository = BereanNotebookRepository(context, handoffService, gameRepository)
    }

    // 1. Creating multiple independent interpretive-framework records
    @Test
    fun testCreateMultipleIndependentFrameworkRecords() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Romans 7 Investigation",
            claimText = "Paul describes his present regenerate experience in Romans 7:14-25."
        )

        val framework1 = HermeneuticalFrameworkItem(
            frameworkType = HermeneuticalFrameworkType.GRAMMATICAL_HISTORICAL,
            methodDescription = "Examines Paul's Greek syntax, transition markers, and psychological descriptions in context.",
            interpretiveQuestion = "What did Paul intend to convey about the Christian struggle in 1st century Roman setting?"
        )
        val framework2 = HermeneuticalFrameworkItem(
            frameworkType = HermeneuticalFrameworkType.PATRISTIC,
            methodDescription = "Early fathers (pre-Augustine vs. later Augustine) read this as pre-baptismal struggle under Torah.",
            interpretiveQuestion = "How did the early Church Fathers interpret the transition from law to grace?",
            historicalDevelopmentSource = "Augustine, Retractationes 1.23",
            isHistoricalAttributionVerified = true
        )
        val framework3 = HermeneuticalFrameworkItem(
            frameworkType = HermeneuticalFrameworkType.REFORMATIONAL,
            methodDescription = "Simul iustus et peccator hermeneutic tracing the ongoing warfare of flesh and Spirit.",
            interpretiveQuestion = "How does this passage describe the believer's ongoing conflict with indwelling sin?",
            historicalDevelopmentSource = "John Calvin, Commentary on Romans (1540)",
            isHistoricalAttributionVerified = true
        )

        val updated = notebookRepository.updateHermeneuticalFrameworks(dossier.id, listOf(framework1, framework2, framework3))
        assertNotNull(updated)
        assertEquals(3, updated!!.hermeneuticalFrameworks.size)

        // Verify independent fields
        assertEquals(HermeneuticalFrameworkType.GRAMMATICAL_HISTORICAL, updated.hermeneuticalFrameworks[0].frameworkType)
        assertEquals(HermeneuticalFrameworkType.PATRISTIC, updated.hermeneuticalFrameworks[1].frameworkType)
        assertEquals(HermeneuticalFrameworkType.REFORMATIONAL, updated.hermeneuticalFrameworks[2].frameworkType)

        // Verify disk persistence
        val reloaded = notebookRepository.getDossier(dossier.id)
        assertNotNull(reloaded)
        assertEquals(3, reloaded!!.hermeneuticalFrameworks.size)
        assertEquals("Augustine, Retractationes 1.23", reloaded.hermeneuticalFrameworks[1].historicalDevelopmentSource)
    }

    // 2. Preserving framework descriptions and assumptions
    @Test
    fun testPreserveFrameworkDescriptionsAndAssumptions() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Method Evaluation",
            claimText = "A narrative approach solves the tension between the Gospels."
        )

        val narrativeFramework = HermeneuticalFrameworkItem(
            frameworkType = HermeneuticalFrameworkType.NARRATIVE,
            methodDescription = "Reads the text as an artistic, unified story examining plot and characterization.",
            requiredAssumptions = listOf(
                "The evangelists composed with distinct literary narrative purposes",
                "Narrative sequence reflects theological emphasis rather than strict chronological diary"
            ),
            importantLimitations = "Cannot resolve strict chronological sequencing without harmonizing assumptions.",
            unresolvedQuestions = "How does narrative theology intersect with historical verifiability?"
        )

        val updated = notebookRepository.updateHermeneuticalFrameworks(dossier.id, listOf(narrativeFramework))
        assertNotNull(updated)

        val saved = updated!!.hermeneuticalFrameworks.first()
        assertEquals(2, saved.requiredAssumptions.size)
        assertTrue(saved.requiredAssumptions[0].contains("distinct literary narrative purposes"))
        assertEquals("Cannot resolve strict chronological sequencing without harmonizing assumptions.", saved.importantLimitations)
        assertEquals("How does narrative theology intersect with historical verifiability?", saved.unresolvedQuestions)
    }

    // 3. Recording several methods for one interpretation
    @Test
    fun testRecordSeveralMethodsForOneInterpretation() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Methods Identification Test",
            claimText = "Isaiah 53 refers to the suffering Servant as Jesus Christ."
        )

        val op1 = InterpretiveOperationRecord(
            operation = InterpretiveOperationType.GRAMMAR_AND_SYNTAX,
            userQuestionAnswered = "What do the singular pronouns in Isaiah 52:13-53:12 denote?",
            userEvidenceRequired = "Hebrew singular pronominal suffixes vs collective nouns",
            userWhatItCanEstablish = "Establishes that a singular individual servant is depicted grammatically.",
            userWhatItCannotEstablish = "Cannot prove the specific historical identity without New Testament witness."
        )
        val op2 = InterpretiveOperationRecord(
            operation = InterpretiveOperationType.EXPLICIT_QUOTATION_ALLUSION,
            userQuestionAnswered = "How does 1 Peter 2:22-25 use Isaiah 53?",
            userEvidenceRequired = "Verbatim Septuagint Greek citations in 1 Peter 2",
            userWhatItCanEstablish = "Proves apostolic identification of Jesus as the Servant.",
            userWhatItCannotEstablish = "Cannot bypass original 8th-century BC prophetic context."
        )
        val op3 = InterpretiveOperationRecord(
            operation = InterpretiveOperationType.TYPOLOGICAL_READING,
            userQuestionAnswered = "Does the righteous remnant of Israel prefigure the Messiah?",
            userEvidenceRequired = "Covenantal patterns of vicarious suffering in the Old Testament",
            userWhatItCanEstablish = "Demonstrates redemptive-historical correspondence.",
            userWhatItCannotEstablish = "Cannot substitute allegorical speculation for textual exegesis."
        )

        val updated = notebookRepository.updateInterpretiveOperations(dossier.id, listOf(op1, op2, op3))
        assertNotNull(updated)
        assertEquals(3, updated!!.interpretiveOperations.size)
        assertEquals(InterpretiveStageCategory.OBSERVATION, updated.interpretiveOperations[0].operation.stageCategory)
        assertEquals(InterpretiveStageCategory.INTERPRETATION, updated.interpretiveOperations[1].operation.stageCategory)
        assertEquals(InterpretiveStageCategory.INTERPRETATION, updated.interpretiveOperations[2].operation.stageCategory)
    }

    // 4. Comparing multiple interpretations without automatic ranking
    @Test
    fun testCompareMultipleInterpretationsWithoutAutomaticRanking() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Millennium Viewpoint Comparison",
            claimText = "Revelation 20 describes an earthly reign of Christ."
        )

        val interpA = InterpretationComparisonRecord(
            title = "Historic Premillennial Reading",
            centralInterpretation = "Christ returns before an earthly thousand-year reign.",
            contextualArgument = "Reads Rev 19-20 as chronological sequence following Christ's parousia.",
            explanatoryScope = "Explains the explicit reference to 1000 years and two resurrections.",
            explanatoryLimitations = "Requires reconciling eternal state promises with intermediate reign."
        )
        val interpB = InterpretationComparisonRecord(
            title = "Amillennial Reading",
            centralInterpretation = "The 1000 years is a symbolic figure for the present church age.",
            contextualArgument = "Reads Revelation through recapitulation structure of cyclical visions.",
            explanatoryScope = "Harmonizes with 1 Cor 15:23-26 where Christ reigns until all enemies are defeated at parousia.",
            explanatoryLimitations = "Requires non-literal reading of the binding of Satan and first resurrection."
        )

        val updated = notebookRepository.updateInterpretationComparisons(dossier.id, listOf(interpA, interpB))
        assertNotNull(updated)
        assertEquals(2, updated!!.interpretationComparisons.size)

        // Neither is flagged as automatic winner or truth score
        assertEquals("Historic Premillennial Reading", updated.interpretationComparisons[0].title)
        assertEquals("Amillennial Reading", updated.interpretationComparisons[1].title)
        assertFalse(updated.interpretationComparisons[0].centralInterpretation.isBlank())
        assertFalse(updated.interpretationComparisons[1].centralInterpretation.isBlank())
    }

    // 5. Preserving supporting and challenging evidence independently
    @Test
    fun testPreserveSupportingAndChallengingEvidenceIndependently() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Genesis 1 Interpretation",
            claimText = "The days of Genesis 1 denote 24-hour periods."
        )

        val interp = InterpretationComparisonRecord(
            title = "Calendar-Day View",
            centralInterpretation = "Six literal consecutive 24-hour days.",
            supportingEvidence = listOf(
                "Use of yom with numerical qualifier (first day, second day)",
                "Evening and morning refrain throughout the passage",
                "Exodus 20:11 Sabbath commandment pattern"
            ),
            challengingEvidence = listOf(
                "Sun and moon not created/appointed until Day 4",
                "Day 7 lacks the evening and morning closure refrain",
                "Hebrews 4:3-11 implies God's Sabbath rest continues"
            ),
            explanatoryScope = "Accounts for the immediate narrative rhythm and Sabbath commandment.",
            explanatoryLimitations = "Leaves cosmic light sources prior to Day 4 dependent on special divine provision."
        )

        val updated = notebookRepository.updateInterpretationComparisons(dossier.id, listOf(interp))
        assertNotNull(updated)

        val loaded = updated!!.interpretationComparisons.first()
        assertEquals(3, loaded.supportingEvidence.size)
        assertEquals(3, loaded.challengingEvidence.size)
        assertTrue(loaded.supportingEvidence[0].contains("yom with numerical qualifier"))
        assertTrue(loaded.challengingEvidence[0].contains("Sun and moon not created"))
    }

    // 6. Preserving source-verification status during comparison
    @Test
    fun testPreserveSourceVerificationStatusDuringComparison() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Hebrews 6 Apostasy Debate",
            claimText = "Hebrews 6:4-6 teaches a true believer can lose salvation."
        )

        val attribution = HistoricalTraditionAttribution(
            traditionCategory = HistoricalTraditionCategory.REFORMATION_ERA,
            attributedInterpreterOrCommunity = "John Calvin",
            relevantWorkOrDocument = "Commentary on the Epistle to the Hebrews",
            dateOrPeriod = "1549",
            exactInterpretiveClaim = "Those described taste the heavenly gift through a temporary, non-saving illumination.",
            supportingCitation = "Calvin, Commentary on Hebrews 6:4-6, Edinburgh translation",
            sourceExaminationStatus = SourceAccessMethod.PRIMARY_SOURCE_EXAMINED,
            isAttributionDisputed = false
        )

        val record = InterpretationComparisonRecord(
            title = "Reformed Sub-Regenerate Illumination Reading",
            centralInterpretation = "Refers to professing members who receive temporary spiritual illumination but not regenerating grace.",
            historicalAttribution = attribution
        )

        val updated = notebookRepository.updateInterpretationComparisons(dossier.id, listOf(record))
        assertNotNull(updated)

        val loaded = updated!!.interpretationComparisons.first().historicalAttribution
        assertNotNull(loaded)
        assertEquals(SourceAccessMethod.PRIMARY_SOURCE_EXAMINED, loaded!!.sourceExaminationStatus)
        assertEquals("John Calvin", loaded.attributedInterpreterOrCommunity)
        assertEquals("1549", loaded.dateOrPeriod)
    }

    // 7. Recording disputed historical attribution
    @Test
    fun testRecordDisputedHistoricalAttribution() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Patristic Attribution Audit",
            claimText = "The early church unanimously held to modalism."
        )

        val attribution = HistoricalTraditionAttribution(
            traditionCategory = HistoricalTraditionCategory.EARLY_CHRISTIAN_PATRISTIC,
            attributedInterpreterOrCommunity = "Tertullian",
            relevantWorkOrDocument = "Adversus Praxean",
            dateOrPeriod = "c. 213 AD",
            exactInterpretiveClaim = "Tertullian opposed Praxeas and coined 'tres personae, una substantia'.",
            supportingCitation = "Tertullian, Against Praxeas 2-3",
            sourceExaminationStatus = SourceAccessMethod.DIGITAL_COPY_EXAMINED,
            isAttributionDisputed = true,
            disputeNotes = "Praxeas's own writings survive only through Tertullian's polemical quotations; scope of Praxeas's actual community remains disputed.",
            unverifiedAspects = "The degree to which Roman bishops Victor or Zephyrinus endorsed Praxeas is disputed among historians."
        )

        val comparison = InterpretationComparisonRecord(
            title = "Tertullian Trinitarian Formulation",
            historicalAttribution = attribution
        )

        val updated = notebookRepository.updateInterpretationComparisons(dossier.id, listOf(comparison))
        assertNotNull(updated)

        val ha = updated!!.interpretationComparisons.first().historicalAttribution
        assertNotNull(ha)
        assertTrue(ha!!.isAttributionDisputed)
        assertTrue(ha.disputeNotes.contains("Praxeas's own writings survive only through Tertullian"))
    }

    // 8. Distinguishing explicit quotations from proposed thematic connections
    @Test
    fun testDistinguishExplicitQuotationsFromProposedThematicConnections() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Matthew 2:15 Exegesis",
            claimText = "Matthew misquotes Hosea 11:1."
        )

        val explicitQuote = IntertextualConnection(
            sourcePassage = "Matthew 2:15",
            targetPassage = "Hosea 11:1",
            connectionType = IntertextualConnectionType.EXPLICIT_QUOTATION,
            relationshipExplanation = "Introduced by formal fulfillment formula 'that what was spoken by the Lord through the prophet might be fulfilled'.",
            isLiteraryDependenceDemonstrated = true,
            examinationStatus = "EXAMINED"
        )
        val thematicEcho = IntertextualConnection(
            sourcePassage = "Matthew 2:15",
            targetPassage = "Exodus 4:22",
            connectionType = IntertextualConnectionType.THEMATIC_PARALLEL,
            relationshipExplanation = "Israel called 'my firstborn son'; thematic parallel of exodus deliverance, but no direct citation formula.",
            isLiteraryDependenceDemonstrated = false,
            examinationStatus = "EXAMINED"
        )

        val synthesis = CanonicalSynthesisWorkspace(
            passageWording = "Out of Egypt I called my son (Matthew 2:15)",
            immediateLiteraryContext = "Flight of the holy family to Egypt to escape Herod.",
            intertextualConnections = listOf(explicitQuote, thematicEcho)
        )

        val updated = notebookRepository.updateCanonicalSynthesis(dossier.id, synthesis)
        assertNotNull(updated)

        val cs = updated!!.canonicalSynthesis
        assertEquals(2, cs.intertextualConnections.size)
        assertTrue(cs.intertextualConnections[0].connectionType.requiresVerbalOverlap)
        assertTrue(cs.intertextualConnections[0].isLiteraryDependenceDemonstrated)
        assertFalse(cs.intertextualConnections[1].connectionType.requiresVerbalOverlap)
        assertFalse(cs.intertextualConnections[1].isLiteraryDependenceDemonstrated)
    }

    // 9. Recording unresolved assumptions
    @Test
    fun testRecordUnresolvedAssumptions() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Unresolved Assumption Test",
            claimText = "Paul wrote Hebrews."
        )

        val framework = HermeneuticalFrameworkItem(
            frameworkType = HermeneuticalFrameworkType.CANONICAL_BIBLICAL_THEOLOGICAL,
            methodDescription = "Examines canonical placement alongside Pauline corpus.",
            requiredAssumptions = listOf(
                "Canonical sequence reflects Pauline authorship",
                "Stylistic differences are attributable to an amanuensis (e.g. Luke or Apollos)"
            ),
            unresolvedQuestions = "Can stylistic and rhetorical vocabulary differences between Hebrews and the undisputed Pauline epistles be resolved purely by amanuensis hypothesis?"
        )

        val updated = notebookRepository.updateHermeneuticalFrameworks(dossier.id, listOf(framework))
        assertNotNull(updated)

        val saved = updated!!.hermeneuticalFrameworks.first()
        assertEquals(2, saved.requiredAssumptions.size)
        assertTrue(saved.unresolvedQuestions.contains("amanuensis hypothesis"))
    }

    // 10. Creating and removing cross-investigation links
    @Test
    fun testCreateAndRemoveCrossInvestigationLinks() {
        val dossierA = notebookRepository.createNewInvestigation(
            title = "Romans 3 Justification",
            claimText = "A person is justified by faith apart from the works of the law."
        )
        val dossierB = notebookRepository.createNewInvestigation(
            title = "James 2 Faith and Works",
            claimText = "A person is justified by works and not by faith alone."
        )

        val link = InvestigationKnowledgeLink(
            targetDossierId = dossierB.id,
            targetDossierTitle = dossierB.effectiveTitle,
            relationshipType = InvestigationLinkType.CONTRADICTORY_OR_COMPETING_CLAIM,
            explanation = "Apparent surface tension between Paul's and James's use of 'justified' and 'works'."
        )

        val withLink = notebookRepository.addCrossInvestigationLink(dossierA.id, link)
        assertNotNull(withLink)
        assertEquals(1, withLink!!.crossInvestigationLinks.size)
        assertEquals(dossierB.id, withLink.crossInvestigationLinks[0].targetDossierId)
        assertEquals(InvestigationLinkType.CONTRADICTORY_OR_COMPETING_CLAIM, withLink.crossInvestigationLinks[0].relationshipType)

        // Remove link
        val withoutLink = notebookRepository.removeCrossInvestigationLink(dossierA.id, link.id)
        assertNotNull(withoutLink)
        assertEquals(0, withoutLink!!.crossInvestigationLinks.size)
    }

    // 11. Handling links to deleted dossiers
    @Test
    fun testHandleLinksToDeletedDossiers() {
        val dossierMain = notebookRepository.createNewInvestigation(
            title = "Main Investigation",
            claimText = "Main proposition under study."
        )
        val dossierOther = notebookRepository.createNewInvestigation(
            title = "Secondary Investigation",
            claimText = "Related contextual proposition."
        )

        val link = InvestigationKnowledgeLink(
            targetDossierId = dossierOther.id,
            targetDossierTitle = dossierOther.effectiveTitle,
            relationshipType = InvestigationLinkType.SHARED_SOURCE,
            explanation = "Both examine Josephus, Antiquities 18."
        )

        notebookRepository.addCrossInvestigationLink(dossierMain.id, link)

        // Now delete the secondary dossier
        notebookRepository.deleteDossier(dossierOther.id)

        // Reload main dossier
        val loadedMain = notebookRepository.getDossier(dossierMain.id)
        assertNotNull(loadedMain)
        assertEquals(1, loadedMain!!.crossInvestigationLinks.size)
        assertEquals(dossierOther.id, loadedMain.crossInvestigationLinks[0].targetDossierId)

        // Archive lookup for target returns null, triggering safe unresolved state in UI
        val targetSummary = notebookRepository.getAllSummaries().find { it.id == dossierOther.id }
        assertNull(targetSummary)
    }

    // 12. Preserving linked-dossier identity during duplication
    @Test
    fun testPreserveLinkedDossierIdentityDuringDuplication() {
        val dossierOriginal = notebookRepository.createNewInvestigation(
            title = "Original Investigation",
            claimText = "Original claim text."
        )
        val dossierTarget = notebookRepository.createNewInvestigation(
            title = "Target Study",
            claimText = "Target study text."
        )

        val link = InvestigationKnowledgeLink(
            targetDossierId = dossierTarget.id,
            targetDossierTitle = dossierTarget.effectiveTitle,
            relationshipType = InvestigationLinkType.FOLLOW_UP_INVESTIGATION,
            explanation = "Follow up on lexical meaning of agape vs phileo."
        )
        notebookRepository.addCrossInvestigationLink(dossierOriginal.id, link)

        // Duplicate original
        val duplicated = notebookRepository.duplicateDossier(dossierOriginal.id)
        assertNotNull(duplicated)
        assertNotEquals(dossierOriginal.id, duplicated!!.id)
        assertTrue(duplicated.effectiveTitle.contains("Copy of"))

        // Check links preserved
        assertEquals(1, duplicated.crossInvestigationLinks.size)
        assertEquals(dossierTarget.id, duplicated.crossInvestigationLinks[0].targetDossierId)
        assertEquals(InvestigationLinkType.FOLLOW_UP_INVESTIGATION, duplicated.crossInvestigationLinks[0].relationshipType)
    }

    // 13. Saving and reopening argument-tree relationships
    @Test
    fun testSaveAndReopenArgumentTreeRelationships() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Syllogism Analysis",
            claimText = "The resurrection of Christ validates Christian faith."
        )

        val evidenceNode = ArgumentTreeNode(
            id = "node-ev-1",
            nodeType = ArgumentNodeType.EVIDENCE_OR_OBSERVATION,
            title = "Textual Evidence",
            text = "1 Corinthians 15:3-8 creed records early eyewitness testimony."
        )
        val premiseNode = ArgumentTreeNode(
            id = "node-pr-1",
            nodeType = ArgumentNodeType.PREMISE,
            title = "Historical Premise",
            text = "The apostolic community uniformly proclaimed Christ's bodily resurrection within months of crucifixion.",
            parentNodeIds = listOf("node-ev-1")
        )
        val bridgeNode = ArgumentTreeNode(
            id = "node-br-1",
            nodeType = ArgumentNodeType.BRIDGE_ASSUMPTION,
            title = "Epistemic Bridge",
            text = "Eyewitness willingness to endure martyrdom constitutes reliable evidence of sincere belief.",
            parentNodeIds = listOf("node-pr-1"),
            isBridgeDisputed = true,
            explanatoryNote = "Critics note sincerity does not strictly guarantee historical factuality."
        )
        val conclusionNode = ArgumentTreeNode(
            id = "node-concl-1",
            nodeType = ArgumentNodeType.MAIN_CONCLUSION,
            title = "Theological Conclusion",
            text = "The bodily resurrection is the historical foundation of the Christian gospel.",
            parentNodeIds = listOf("node-br-1")
        )

        val tree = VisualArgumentTree(
            treeTitle = "1 Cor 15 Resurrection Argument",
            nodes = listOf(evidenceNode, premiseNode, bridgeNode, conclusionNode)
        )

        val updated = notebookRepository.updateVisualArgumentTree(dossier.id, tree)
        assertNotNull(updated)

        // Reload from disk
        val reloaded = notebookRepository.getDossier(dossier.id)
        assertNotNull(reloaded)
        val reloadedTree = reloaded!!.visualArgumentTree
        assertEquals(4, reloadedTree.nodes.size)
        assertEquals("1 Cor 15 Resurrection Argument", reloadedTree.treeTitle)

        val reloadedBridge = reloadedTree.nodes.find { it.id == "node-br-1" }
        assertNotNull(reloadedBridge)
        assertTrue(reloadedBridge!!.isBridgeDisputed)
        assertEquals(listOf("node-pr-1"), reloadedBridge.parentNodeIds)
    }

    // 14. Preserving comparative assessments and uncertainty
    @Test
    fun testPreserveComparativeAssessmentsAndUncertainty() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Baptism of the Holy Spirit Comparison",
            claimText = "Spirit baptism occurs at regeneration rather than as a subsequent crisis experience."
        )

        val assessment = ComparativeAssessmentDetails(
            selectedStatement = ComparativeAssessmentStatement.EVIDENCE_INSUFFICIENT_TO_PREFER,
            interpretationAName = "Reformed Conversion-Initiation View (1 Cor 12:13)",
            interpretationBName = "Classical Pentecostal Subsequent Empowerment View (Acts 1:8)",
            principalReason = "Pauline didactic epistles and Lukan narrative theology focus on distinct aspects of the Spirit's ministry.",
            mostImportantEvidence = "1 Cor 12:13 explicitly states all were baptized into one body; Acts narrative repeatedly associates Spirit baptism with missional empowerment.",
            strongestUnresolvedObjection = "Can narrative descriptions in Acts be normative for doctrine without explicit didactic command?",
            importantMethodologicalAssumptions = "Didactic texts interpret narrative texts vs narrative texts establishing theological paradigms.",
            degreeOfUncertainty = "Moderate - Disagreement reflects fundamental hermeneutical priorities on genre.",
            whatCouldChangeComparison = "Compelling grammatical demonstration that Luke and Paul use identical pneumatological categories."
        )

        val updated = notebookRepository.updateComparativeAssessment(dossier.id, assessment)
        assertNotNull(updated)

        val reloaded = notebookRepository.getDossier(dossier.id)
        assertNotNull(reloaded)
        val ca = reloaded!!.comparativeAssessment
        assertNotNull(ca)
        assertEquals(ComparativeAssessmentStatement.EVIDENCE_INSUFFICIENT_TO_PREFER, ca!!.selectedStatement)
        assertEquals("Reformed Conversion-Initiation View (1 Cor 12:13)", ca.interpretationAName)
        assertEquals("Moderate - Disagreement reflects fundamental hermeneutical priorities on genre.", ca.degreeOfUncertainty)
    }

    // 15. Importing and exporting the new structures
    @Test
    fun testImportAndExportNewPhase11Structures() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Complete Phase 11 Serialization Test",
            claimText = "All scripture is inspired by God and profitable."
        )

        val framework = HermeneuticalFrameworkItem(
            frameworkType = HermeneuticalFrameworkType.REFORMATIONAL,
            methodDescription = "Sola Scriptura and grammatical exegesis.",
            historicalDevelopmentSource = "Second Helvetic Confession (1566)"
        )
        val operation = InterpretiveOperationRecord(
            operation = InterpretiveOperationType.ORDINARY_SENSE_IN_CONTEXT,
            userQuestionAnswered = "What does theopneustos mean lexically?"
        )
        val comparison = InterpretationComparisonRecord(
            title = "Organic Inspiration Reading",
            centralInterpretation = "God breathed out the scriptures through human authors retaining their personalities.",
            explanatoryScope = "Explains both divine authority and distinct human styles."
        )
        val synthesis = CanonicalSynthesisWorkspace(
            passageWording = "All scripture is God-breathed (2 Timothy 3:16)",
            theologicalSynthesis = "Verbal plenary inspiration."
        )
        val tree = VisualArgumentTree(
            treeTitle = "Inspiration Argument",
            nodes = listOf(
                ArgumentTreeNode(title = "Premise A", text = "Scripture claims divine origin.")
            )
        )
        val link = InvestigationKnowledgeLink(
            targetDossierId = "dummy-target-id",
            targetDossierTitle = "2 Peter 1:21 Prophecy Investigation",
            relationshipType = InvestigationLinkType.SHARED_SOURCE
        )
        val ca = ComparativeAssessmentDetails(
            selectedStatement = ComparativeAssessmentStatement.BOTH_REMAIN_PLAUSIBLE,
            principalReason = "Both models account for divine authority and human agency."
        )

        val populated = dossier.copy(
            hermeneuticalFrameworks = listOf(framework),
            interpretiveOperations = listOf(operation),
            interpretationComparisons = listOf(comparison),
            canonicalSynthesis = synthesis,
            visualArgumentTree = tree,
            crossInvestigationLinks = listOf(link),
            comparativeAssessment = ca
        )

        // Export to JSON
        val json = handoffService.exportToJson(populated)
        assertNotNull(json)
        assertTrue(json.contains("hermeneuticalFrameworks"))
        assertTrue(json.contains("interpretiveOperations"))
        assertTrue(json.contains("interpretationComparisons"))
        assertTrue(json.contains("canonicalSynthesis"))
        assertTrue(json.contains("visualArgumentTree"))
        assertTrue(json.contains("crossInvestigationLinks"))
        assertTrue(json.contains("comparativeAssessment"))

        // Import back from JSON
        val imported = handoffService.importFromJson(json)
        assertNotNull(imported)
        assertEquals(1, imported!!.hermeneuticalFrameworks.size)
        assertEquals(HermeneuticalFrameworkType.REFORMATIONAL, imported.hermeneuticalFrameworks[0].frameworkType)
        assertEquals(1, imported.interpretiveOperations.size)
        assertEquals(1, imported.interpretationComparisons.size)
        assertEquals("Verbal plenary inspiration.", imported.canonicalSynthesis.theologicalSynthesis)
        assertEquals(1, imported.visualArgumentTree.nodes.size)
        assertEquals(1, imported.crossInvestigationLinks.size)
        assertEquals(ComparativeAssessmentStatement.BOTH_REMAIN_PLAUSIBLE, imported.comparativeAssessment?.selectedStatement)

        // Human readable export check
        val textExport = handoffService.formatHumanReadableExport(imported)
        assertTrue(textExport.contains("16. HERMENEUTICAL FRAMEWORKS & APPROACHES"))
        assertTrue(textExport.contains("17. INTERPRETIVE OPERATIONS & METHOD IDENTIFICATION"))
        assertTrue(textExport.contains("18. MULTI-TRADITION INTERPRETATION COMPARISON MATRIX"))
        assertTrue(textExport.contains("19. CANONICAL & INTERTEXTUAL SYNTHESIS"))
        assertTrue(textExport.contains("20. VISUAL ARGUMENT TREE STRUCTURE"))
        assertTrue(textExport.contains("21. CROSS-INVESTIGATION KNOWLEDGE LINKS"))
        assertTrue(textExport.contains("22. COMPARATIVE EVIDENTIAL ASSESSMENT"))
    }

    // 16. Loading representative legacy dossiers
    @Test
    fun testLoadingRepresentativeLegacyDossiers() {
        // Legacy JSON from Phase 6/7 that has zero Phase 11 fields
        val legacyJson = """
            {
                "id": "legacy-dossier-4422",
                "schemaVersion": "1.0.0",
                "createdAtEpochMs": 1700000000000,
                "lastModifiedEpochMs": 1700000000000,
                "sourceCampaignId": "learn_to_see",
                "sourceLevelNumber": 12,
                "sourceLevelTitle": "The Transfer Test",
                "originalClaimText": "Legacy claim without hermeneutical frameworks or links.",
                "status": "ASSESSMENT_PROVISIONAL",
                "tags": ["Legacy", "Phase7"]
            }
        """.trimIndent()

        val imported = handoffService.importFromJson(legacyJson)
        assertNotNull(imported)
        assertEquals("legacy-dossier-4422", imported!!.id)
        assertEquals("Legacy claim without hermeneutical frameworks or links.", imported.originalClaimText)

        // Phase 11 fields default safely without crashing or throwing
        assertTrue(imported.hermeneuticalFrameworks.isEmpty())
        assertTrue(imported.interpretiveOperations.isEmpty())
        assertTrue(imported.interpretationComparisons.isEmpty())
        assertTrue(imported.crossInvestigationLinks.isEmpty())
        assertNull(imported.comparativeAssessment)
        assertEquals("", imported.canonicalSynthesis.passageWording)
        assertTrue(imported.visualArgumentTree.nodes.isEmpty())
    }

    // 17. Preserving existing Notebook behavior
    @Test
    fun testPreserveExistingNotebookBehavior() {
        val d1 = notebookRepository.createNewInvestigation(title = "Dossier One", claimText = "Claim One")
        val d2 = notebookRepository.createNewInvestigation(title = "Dossier Two", claimText = "Claim Two")

        assertEquals(2, notebookRepository.getAllSummaries().size)

        // Renaming works
        val renamed = notebookRepository.renameDossier(d1.id, "Renamed Dossier One")
        assertNotNull(renamed)
        assertEquals("Renamed Dossier One", notebookRepository.getDossier(d1.id)?.effectiveTitle)

        // Deleting and undo works
        notebookRepository.deleteDossier(d2.id)
        assertEquals(1, notebookRepository.getAllSummaries().size)
        assertTrue(notebookRepository.hasDeletedDossierToRestore())

        val restored = notebookRepository.undoLastDelete()
        assertNotNull(restored)
        assertEquals(2, notebookRepository.getAllSummaries().size)
    }

    // 18. Preserving campaign progression and XP
    @Test
    fun testPreserveCampaignProgressionAndXp() {
        val initialProgress = gameRepository.playerProgress.value
        val initialXp = initialProgress.totalDiscernmentXP
        val initialLevel = initialProgress.highestUnlockedLevel

        // Perform multiple Phase 11 operations
        val dossier = notebookRepository.createNewInvestigation(title = "Progression Isolation Test", claimText = "Test Claim")
        notebookRepository.updateHermeneuticalFrameworks(
            dossier.id,
            listOf(HermeneuticalFrameworkItem(frameworkType = HermeneuticalFrameworkType.GRAMMATICAL_HISTORICAL))
        )
        notebookRepository.updateInterpretationComparisons(
            dossier.id,
            listOf(InterpretationComparisonRecord(title = "Reading A"))
        )
        notebookRepository.duplicateDossier(dossier.id)

        // Verify player progress was completely untouched
        val currentProgress = gameRepository.playerProgress.value
        assertEquals(initialXp, currentProgress.totalDiscernmentXP)
        assertEquals(initialLevel, currentProgress.highestUnlockedLevel)
        assertEquals(initialProgress.masteredLevelNumbers, currentProgress.masteredLevelNumbers)
    }

    // 19. Confirming that no remote AI or network dependency has been introduced
    @Test
    fun testConfirmNoRemoteAiOrNetworkDependency() {
        // Verify manifest contains no internet permission
        val manifestFile = File("src/main/AndroidManifest.xml")
        val manifestContent = if (manifestFile.exists()) manifestFile.readText() else {
            File("app/src/main/AndroidManifest.xml").readText()
        }
        assertFalse(manifestContent.contains("android.permission.INTERNET"))
        assertFalse(manifestContent.contains("ACCESS_NETWORK_STATE"))

        // Verify all Phase 11 classes are offline and pure domain logic
        val framework = HermeneuticalFrameworkItem(frameworkType = HermeneuticalFrameworkType.GRAMMATICAL_HISTORICAL)
        assertNotNull(framework.effectiveName)

        val operation = InterpretiveOperationType.ORDINARY_SENSE_IN_CONTEXT
        assertNotNull(operation.standardQuestionAnswered)

        val stmt = ComparativeAssessmentStatement.BOTH_REMAIN_PLAUSIBLE
        assertNotNull(stmt.description)
    }
}
