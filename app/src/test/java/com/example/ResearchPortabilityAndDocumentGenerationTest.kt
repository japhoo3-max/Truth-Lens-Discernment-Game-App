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
 * Phase 12: Research Portability, Knowledge Navigation and Document Generation Test Suite
 *
 * Validates the 20 required verification scenarios:
 * 1. Exporting investigation report to Markdown.
 * 2. Generating Markdown report containing all major sections.
 * 3. Exporting Competing Interpretations comparison document to Markdown.
 * 4. Generating native PDF document using android.graphics.pdf.PdfDocument.
 * 5. Generating Competing Interpretations PDF comparison document.
 * 6. Research integrity notices present in both Markdown and PDF exports.
 * 7. Full-text search indexing across deep dossier fields.
 * 8. Real-time multi-filter search combinations (query + tag + workflow status + sort order).
 * 9. Tag management: creating new tags on dossiers.
 * 10. Tag management: renaming a tag across the entire archive.
 * 11. Tag management: deleting a tag across the entire archive.
 * 12. Tag filtering and multi-tag support.
 * 13. Knowledge graph construction from cross-investigation links.
 * 14. Knowledge graph navigation between connected dossiers.
 * 15. Knowledge graph safely handles broken/deleted links ([Unresolved Link]).
 * 16. Knowledge graph filtering by InvestigationLinkType.
 * 17. Large archive search and filter performance (50+ dossiers).
 * 18. Backward compatibility preserving Phase 1 through 11 fields.
 * 19. Campaign progression and XP independence.
 * 20. Offline-first verification: zero network permissions, zero remote AI.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ResearchPortabilityAndDocumentGenerationTest {

    private lateinit var context: Context
    private lateinit var handoffService: InvestigationHandoffService
    private lateinit var gameRepository: TruthLensRepository
    private lateinit var notebookRepository: BereanNotebookRepository
    private lateinit var exportService: ResearchDocumentExportService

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
        exportService = ResearchDocumentExportService(handoffService)
    }

    private fun buildComprehensiveSampleDossier(): InvestigationDossier {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Romans 7 Regenerate Experience",
            claimText = "Paul describes his regenerate experience under grace in Romans 7:14-25.",
            tags = listOf("ROMANS", "HERMENEUTICS", "PAULINE_THEOLOGY")
        )

        val updated = dossier.copy(
            workingClaimText = "Paul presents the ongoing tension of the indwelling flesh in Romans 7:14-25 from a regenerate perspective.",
            richSubclaims = listOf(
                DecomposedSubclaimItem(
                    wording = "The transition to the first-person present tense signifies a contemporary regenerate viewpoint.",
                    classification = SubclaimClassification.INTERPRETIVE,
                    whyItMatters = "Differentiates past unregenerate struggle from current believer warfare."
                ),
                DecomposedSubclaimItem(
                    wording = "Delighting in the law of God in the inner person reflects spiritual rebirth.",
                    classification = SubclaimClassification.FACTUAL,
                    whyItMatters = "Unregenerate mind in Romans 8:7 is hostile to God's law."
                )
            ),
            richDefinedTerms = listOf(
                DefinedTermItem(
                    term = "Sarx (Flesh)",
                    proposedMeaning = "The fallen human nature remaining in tension with the renewed Spirit.",
                    alternativeMeanings = listOf("Physical human body", "Unregenerate mortal sphere")
                )
            ),
            evidenceLedger = listOf(
                EvidenceLedgerItem(
                    description = "Present tense verbs throughout verses 14-25 contrasted with past tense in verses 7-13.",
                    category = EvidenceCategory.DIRECT,
                    sourceTitle = "Novum Testamentum Graece (NA28)",
                    authorOrInstitution = "Nestle-Aland",
                    passageOrPageLocation = "Romans 7:14-25",
                    verificationStatus = EvidenceVerificationStatus.VERIFIED,
                    sourceAccessMethod = SourceAccessMethod.PRIMARY_SOURCE_EXAMINED,
                    actualQuotationOrPassageExamined = "oida men gar hoti ho nomos pneumatikos estin",
                    quotationContentCheck = QuotationContentCheckStatus.EXACT_WORDING_CHECKED
                )
            ),
            scriptureContexts = listOf(
                ScriptureContextItem(
                    book = "Romans",
                    chapterAndVerse = "7:14-25",
                    translation = "ESV",
                    immediateLiteraryContext = "Transition between freedom from the law in ch. 6-7 and life in the Spirit in ch. 8.",
                    widerBookContext = "Paul's justification and sanctification exposition to the church in Rome.",
                    historicalCulturalContext = "First century pastoral letter to Jewish and Gentile believers.",
                    exactWordingExamined = "For I do not do the good I want, but the evil I do not want is what I keep on doing.",
                    applicationToClaim = "Direct witness to the inner conflict of the speaker."
                )
            ),
            canonicalSynthesis = CanonicalSynthesisWorkspace(
                theologicalSynthesis = "Paul demonstrates that freedom from condemnation does not eliminate the ongoing necessity of mortifying the flesh.",
                intertextualConnections = listOf(
                    IntertextualConnection(
                        sourcePassage = "Romans 7:14-25",
                        targetPassage = "Galatians 5:16-18",
                        connectionType = IntertextualConnectionType.THEMATIC_PARALLEL,
                        relationshipExplanation = "Shared Pauline terminology regarding the desires of the flesh warring against the Spirit.",
                        isLiteraryDependenceDemonstrated = false,
                        examinationStatus = "EXAMINED"
                    )
                )
            ),
            argumentMap = ArgumentStructureMap(
                premises = listOf(
                    ArgumentPremiseItem(statement = "Unregenerate humans do not delight in God's law from the inner being (Rom 8:7).", isBridgeAssumption = false),
                    ArgumentPremiseItem(statement = "The speaker in Romans 7:22 explicitly delights in God's law.", isBridgeAssumption = false),
                    ArgumentPremiseItem(statement = "Paul's theological anthropology equates delighting in the law with spiritual life.", isBridgeAssumption = true)
                ),
                mainConclusion = "Therefore, the speaker in Romans 7 represents a regenerate Christian struggle."
            ),
            hermeneuticalFrameworks = listOf(
                HermeneuticalFrameworkItem(
                    frameworkType = HermeneuticalFrameworkType.GRAMMATICAL_HISTORICAL,
                    methodDescription = "Examines grammatical tense shifts and psychological terminology in Paul's argument.",
                    interpretiveQuestion = "How do the tense shifts in Romans 7 structure Paul's theological discourse?"
                ),
                HermeneuticalFrameworkItem(
                    frameworkType = HermeneuticalFrameworkType.REFORMATIONAL,
                    methodDescription = "Simul iustus et peccator framework interpreting ongoing conflict.",
                    interpretiveQuestion = "How does this passage describe the believer's simultaneous righteousness and struggle?",
                    historicalDevelopmentSource = "John Calvin, Commentary on Romans (1540)",
                    isHistoricalAttributionVerified = true
                )
            ),
            interpretationComparisons = listOf(
                InterpretationComparisonRecord(
                    title = "Regenerate Struggle Reading (Augustine / Reformers)",
                    centralInterpretation = "Describes the mature Christian's ongoing warfare with indwelling sin.",
                    explanatoryScope = "Explains tense shift and delight in the law.",
                    explanatoryLimitations = "Tension with Romans 8:2 freedom language.",
                    fairSummarySteelman = "The regenerate person desires perfection but is painfully aware of remaining sin.",
                    strongestObjectionToAddress = "Does this undermine the triumphant victory promised in Romans 8:1-4?",
                    historicalAttribution = HistoricalTraditionAttribution(
                        traditionCategory = HistoricalTraditionCategory.REFORMATION_ERA,
                        attributedInterpreterOrCommunity = "John Calvin & Martin Luther",
                        relevantWorkOrDocument = "Commentary on the Epistle to the Romans",
                        sourceExaminationStatus = SourceAccessMethod.PRIMARY_SOURCE_EXAMINED
                    )
                ),
                InterpretationComparisonRecord(
                    title = "Unregenerate Under Torah Reading (Early Greek Fathers / Kummel)",
                    centralInterpretation = "Describes a person attempting to keep the law under their own power prior to Christ.",
                    explanatoryScope = "Harmonizes smoothly with Romans 8:2 deliverance.",
                    explanatoryLimitations = "Difficult to account for Romans 7:22 'delight in the law' under Romans 8:7.",
                    fairSummarySteelman = "Paul uses dramatic present to represent humanity under Torah apart from the Spirit.",
                    strongestObjectionToAddress = "How can unregenerate flesh delight in the law of God in the inner being?",
                    historicalAttribution = HistoricalTraditionAttribution(
                        traditionCategory = HistoricalTraditionCategory.EARLY_CHRISTIAN_PATRISTIC,
                        attributedInterpreterOrCommunity = "Origen & John Chrysostom",
                        sourceExaminationStatus = SourceAccessMethod.PRIMARY_SOURCE_EXAMINED
                    )
                )
            ),
            steelmanDetails = SteelmanCaseDetails(
                mainArgument = "Paul's shift to present tense combined with inner delight in God's law reflects the regenerate mind.",
                strongestEvidence = "Romans 7:22 inner person delight contrasted with Romans 8:7 unregenerate enmity."
            ),
            countercaseDetails = CountercaseDetails(
                centralObjection = "Romans 8:2 declares the law of the Spirit has set the believer free from the law of sin and death.",
                challengingEvidence = "Romans 7:14 'sold under sin' language usually denotes slavery to sin."
            ),
            provisionalConclusion = DossierProvisionalConclusion(
                verdictText = "The regenerate reading accounts for the tense shift and inner delight in the law, though theological tension with Romans 8 requires careful qualification."
            ),
            comparativeAssessment = ComparativeAssessmentDetails(
                selectedStatement = ComparativeAssessmentStatement.BOTH_REMAIN_PLAUSIBLE,
                principalReason = "Both readings account for substantial textual data; available grammatical and historical evidence does not eliminate either.",
                degreeOfUncertainty = "Moderate - Established Theological Disagreement",
                whatCouldChangeComparison = "Discovery of contemporary Hellenistic epistolary conventions regarding rhetorical impersonation (prosopopoeia)."
            ),
            followUpSteps = listOf(
                InvestigativeFollowUpStep(
                    description = "Consult Cranfield and Dunn on rhetorical impersonation in 1st century letters.",
                    isCompleted = false,
                    notes = "Priority: High"
                )
            ),
            userNotes = "Important to keep this distinct from perfectionism controversies."
        )

        return notebookRepository.updateEntireDossier(updated, "Built comprehensive sample dossier for Phase 12 testing")
    }

    // 1. Exporting investigation report to Markdown
    @Test
    fun testExportInvestigationToMarkdown() {
        val dossier = buildComprehensiveSampleDossier()
        val markdown = exportService.generateInvestigationMarkdown(dossier)

        assertNotNull(markdown)
        assertTrue(markdown.contains("# TRUTH LENS™ RESEARCH DOSSIER"))
        assertTrue(markdown.contains("Romans 7 Regenerate Experience"))
        assertTrue(markdown.contains("The goal is not to always have an answer. The goal is to know how to test one."))
    }

    // 2. Generating Markdown report containing all major sections
    @Test
    fun testMarkdownReportContainsAllMajorSections() {
        val dossier = buildComprehensiveSampleDossier()
        val markdown = exportService.generateInvestigationMarkdown(dossier)

        assertTrue(markdown.contains("1. CLAIMS & RESEARCH QUESTIONS"))
        assertTrue(markdown.contains("2. DEFINED TERMS & SEMANTIC BOUNDARIES"))
        assertTrue(markdown.contains("3. EVIDENCE LEDGER & SOURCE INTEGRITY"))
        assertTrue(markdown.contains("4. SCRIPTURE CONTEXT & CANONICAL SYNTHESIS"))
        assertTrue(markdown.contains("5. ARGUMENT STRUCTURE & INFERENCE MAP"))
        assertTrue(markdown.contains("6. HERMENEUTICAL FRAMEWORKS & INTERPRETIVE COMPARISON"))
        assertTrue(markdown.contains("7. STEELMAN & COUNTERCASE ANALYSIS"))
        assertTrue(markdown.contains("8. CALIBRATED EVIDENTIAL ASSESSMENT"))
        assertTrue(markdown.contains("10. UNRESOLVED QUESTIONS & NEXT STEPS"))
        assertTrue(markdown.contains("11. REVISION AUDIT TRAIL"))
    }

    // 3. Exporting Competing Interpretations comparison document to Markdown
    @Test
    fun testExportCompetingInterpretationsToMarkdown() {
        val dossier = buildComprehensiveSampleDossier()
        val comparisonMd = exportService.generateComparisonMarkdown(dossier)

        assertNotNull(comparisonMd)
        assertTrue(comparisonMd.contains("# TRUTH LENS™ MULTI-TRADITION COMPARISON REPORT"))
        assertTrue(comparisonMd.contains("1. COMPETING INTERPRETATIONS MATRIX"))
        assertTrue(comparisonMd.contains("Regenerate Struggle Reading"))
        assertTrue(comparisonMd.contains("Unregenerate Under Torah Reading"))
        assertTrue(comparisonMd.contains("2. COMPARATIVE SYNTHESIS & CALIBRATED VERDICT"))
        assertTrue(comparisonMd.contains("Both Remain Plausible"))
    }

    // 4. Generating native PDF document using android.graphics.pdf.PdfDocument
    @Test
    fun testGenerateInvestigationPdf() {
        val dossier = buildComprehensiveSampleDossier()
        val pdfFile = File(context.cacheDir, "test_investigation.pdf")
        if (pdfFile.exists()) pdfFile.delete()

        val generated = exportService.generateInvestigationPdf(context, dossier, pdfFile)
        assertNotNull(generated)
        assertTrue(generated.exists())
        assertTrue("PDF file size should be greater than 0", generated.length() > 0)
        val raw = generated.readText()
        assertTrue("Generated file must have PDF header", raw.startsWith("%PDF-1."))
        assertTrue("Generated file must end with PDF EOF marker", raw.trim().endsWith("%%EOF"))
    }

    // 5. Generating Competing Interpretations PDF comparison document
    @Test
    fun testGenerateCompetingInterpretationsPdf() {
        val dossier = buildComprehensiveSampleDossier()
        val pdfFile = File(context.cacheDir, "test_comparison.pdf")
        if (pdfFile.exists()) pdfFile.delete()

        val generated = exportService.generateComparisonPdf(context, dossier, pdfFile)
        assertNotNull(generated)
        assertTrue(generated.exists())
        assertTrue("PDF file size should be greater than 0", generated.length() > 0)
        val raw = generated.readText()
        assertTrue("Generated comparison file must have PDF header", raw.startsWith("%PDF-1."))
        assertTrue("Generated comparison file must end with PDF EOF marker", raw.trim().endsWith("%%EOF"))
    }

    // 6. Research integrity notices present in both Markdown and PDF exports
    @Test
    fun testResearchIntegrityNoticesInMarkdownAndPdf() {
        val dossier = buildComprehensiveSampleDossier()
        val markdown = exportService.generateInvestigationMarkdown(dossier)
        val comparisonMd = exportService.generateComparisonMarkdown(dossier)

        assertTrue(markdown.contains("RESEARCH INTEGRITY & EPISTEMIC STATUS NOTICE"))
        assertTrue(markdown.contains("PROVISIONAL"))
        assertTrue(markdown.contains("USER-RECORDED"))
        assertTrue(comparisonMd.contains("COMPARATIVE INTEGRITY & NEUTRALITY SAFEGUARD"))
        assertTrue(comparisonMd.contains("Anti-Prestige Safeguard"))

        val pdfFile = File(context.cacheDir, "test_integrity.pdf")
        if (pdfFile.exists()) pdfFile.delete()
        val generated = exportService.generateInvestigationPdf(context, dossier, pdfFile)
        val pdfText = generated.readText()
        assertTrue(pdfText.contains("PROVISIONAL"))
        assertTrue(pdfText.contains("USER-RECORDED"))
    }

    // 7. Full-text search indexing across deep dossier fields
    @Test
    fun testFullTextSearchAcrossDeepDossierFields() {
        val dossier = buildComprehensiveSampleDossier()

        // Match on defined term proposedMeaning: "human nature remaining in tension"
        val termResults = notebookRepository.searchAndFilter(query = "human nature remaining in tension")
        assertEquals(1, termResults.size)
        assertEquals(dossier.id, termResults[0].id)

        // Match on scripture immediateLiteraryContext: "freedom from the law in ch. 6-7"
        val scriptureResults = notebookRepository.searchAndFilter(query = "freedom from the law in ch. 6-7")
        assertEquals(1, scriptureResults.size)

        // Match on framework description: "Simul iustus et peccator"
        val frameworkResults = notebookRepository.searchAndFilter(query = "Simul iustus et peccator")
        assertEquals(1, frameworkResults.size)

        // Match on comparative assessment: "prosopopoeia"
        val assessmentResults = notebookRepository.searchAndFilter(query = "prosopopoeia")
        assertEquals(1, assessmentResults.size)
    }

    // 8. Real-time multi-filter search combinations (query + tag + workflow status + sort order)
    @Test
    fun testRealTimeMultiFilterSearchCombinations() {
        val dossier = buildComprehensiveSampleDossier()
        val dossier2 = notebookRepository.createNewInvestigation(
            title = "Galatians Circumcision Dispute",
            claimText = "Paul opposed circumcision as a requirement for Gentile justification.",
            initialStatus = InvestigationStatus.INVESTIGATION_IN_PROGRESS,
            tags = listOf("GALATIANS", "SOTERIOLOGY")
        )

        // Query + Tag combination
        val results1 = notebookRepository.searchAndFilter(
            query = "Romans",
            selectedTag = "HERMENEUTICS"
        )
        assertEquals(1, results1.size)
        assertEquals(dossier.id, results1[0].id)

        // Status filter
        val resultsInProgress = notebookRepository.searchAndFilter(
            filter = NotebookFilter.IN_PROGRESS
        )
        assertTrue(resultsInProgress.any { it.id == dossier2.id })

        // Sort order
        val sortedAz = notebookRepository.searchAndFilter(sort = NotebookSort.TITLE_AZ)
        assertEquals("Galatians Circumcision Dispute", sortedAz[0].title)
    }

    // 9. Tag management: creating new tags on dossiers
    @Test
    fun testTagManagementCreateTagOnDossier() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Council of Nicaea",
            claimText = "Athanasius argued for homoousios against Arius at Nicaea in 325."
        )

        val updated = notebookRepository.addTagToDossier(dossier.id, "HISTORICAL_THEOLOGY")
        assertNotNull(updated)
        assertTrue(updated!!.tags.contains("HISTORICAL_THEOLOGY"))

        val allTags = notebookRepository.getAllTags()
        assertTrue(allTags.contains("HISTORICAL_THEOLOGY"))
    }

    // 10. Tag management: renaming a tag across the entire archive
    @Test
    fun testTagManagementRenameTagAcrossEntireArchive() {
        val d1 = notebookRepository.createNewInvestigation(
            title = "Doc 1",
            claimText = "Claim 1",
            tags = listOf("OLD_TAG", "OTHER_TAG")
        )
        val d2 = notebookRepository.createNewInvestigation(
            title = "Doc 2",
            claimText = "Claim 2",
            tags = listOf("OLD_TAG")
        )

        val count = notebookRepository.renameTagAcrossArchive("OLD_TAG", "NEW_REFINED_TAG")
        assertEquals(2, count)

        val updated1 = notebookRepository.getDossier(d1.id)!!
        val updated2 = notebookRepository.getDossier(d2.id)!!

        assertTrue(updated1.tags.contains("NEW_REFINED_TAG"))
        assertFalse(updated1.tags.contains("OLD_TAG"))
        assertTrue(updated2.tags.contains("NEW_REFINED_TAG"))
        assertFalse(updated2.tags.contains("OLD_TAG"))
    }

    // 11. Tag management: deleting a tag across the entire archive
    @Test
    fun testTagManagementDeleteTagAcrossEntireArchive() {
        val d1 = notebookRepository.createNewInvestigation(
            title = "Doc A",
            claimText = "Claim A",
            tags = listOf("DEPRECATED_TAG", "CHRISTOLOGY")
        )
        val d2 = notebookRepository.createNewInvestigation(
            title = "Doc B",
            claimText = "Claim B",
            tags = listOf("DEPRECATED_TAG", "SOTERIOLOGY")
        )

        val count = notebookRepository.deleteTagAcrossArchive("DEPRECATED_TAG")
        assertEquals(2, count)

        val updatedA = notebookRepository.getDossier(d1.id)!!
        val updatedB = notebookRepository.getDossier(d2.id)!!

        assertFalse(updatedA.tags.contains("DEPRECATED_TAG"))
        assertTrue(updatedA.tags.contains("CHRISTOLOGY"))
        assertFalse(updatedB.tags.contains("DEPRECATED_TAG"))
        assertTrue(updatedB.tags.contains("SOTERIOLOGY"))
    }

    // 12. Tag filtering and multi-tag support
    @Test
    fun testTagFilteringAndMultiTagSupport() {
        notebookRepository.createNewInvestigation(
            title = "Dossier Alpha",
            claimText = "Alpha claim",
            tags = listOf("ESCHATOLOGY", "APOLOGETICS")
        )
        notebookRepository.createNewInvestigation(
            title = "Dossier Beta",
            claimText = "Beta claim",
            tags = listOf("CHRISTOLOGY")
        )

        val eschatologyDocs = notebookRepository.searchAndFilter(selectedTag = "ESCHATOLOGY")
        assertEquals(1, eschatologyDocs.size)
        assertEquals("Dossier Alpha", eschatologyDocs[0].title)

        val christologyDocs = notebookRepository.searchAndFilter(selectedTag = "CHRISTOLOGY")
        assertEquals(1, christologyDocs.size)
        assertEquals("Dossier Beta", christologyDocs[0].title)
    }

    // 13. Knowledge graph construction from cross-investigation links
    @Test
    fun testKnowledgeGraphBuildsFromCrossInvestigationLinks() {
        val d1 = notebookRepository.createNewInvestigation(title = "Genesis 1 Creation", claimText = "Genesis 1:1-2:3 is liturgical prose.")
        val d2 = notebookRepository.createNewInvestigation(title = "John 1 Prologue", claimText = "John 1:1 echoes Genesis 1:1.")

        val link = InvestigationKnowledgeLink(
            targetDossierId = d2.id,
            targetDossierTitle = d2.effectiveTitle,
            relationshipType = InvestigationLinkType.SAME_BIBLICAL_PASSAGE,
            explanation = "Both passages feature the opening formula 'In the beginning'."
        )
        notebookRepository.addCrossInvestigationLink(d1.id, link)

        val graph = notebookRepository.buildKnowledgeGraph()
        assertNotNull(graph)
        assertEquals(2, graph.nodes.size)
        assertEquals(1, graph.edges.size)

        val edge = graph.edges[0]
        assertEquals(d1.id, edge.sourceDossierId)
        assertEquals(d2.id, edge.targetDossierId)
        assertEquals(InvestigationLinkType.SAME_BIBLICAL_PASSAGE, edge.relationshipType)
    }

    // 14. Knowledge graph navigation between connected dossiers
    @Test
    fun testKnowledgeGraphNavigationBetweenConnectedDossiers() {
        val d1 = notebookRepository.createNewInvestigation(title = "Habakkuk 2:4 Faith", claimText = "The righteous shall live by faith.")
        val d2 = notebookRepository.createNewInvestigation(title = "Romans 1:17 Righteousness", claimText = "Paul cites Habakkuk 2:4.")

        notebookRepository.addCrossInvestigationLink(
            d2.id,
            InvestigationKnowledgeLink(
                targetDossierId = d1.id,
                targetDossierTitle = d1.effectiveTitle,
                relationshipType = InvestigationLinkType.SHARED_SOURCE,
                explanation = "Direct apostolic quotation of Old Testament prophet."
            )
        )

        val graph = notebookRepository.buildKnowledgeGraph()
        val nodeRom = graph.nodes.find { it.id == d2.id }
        val nodeHab = graph.nodes.find { it.id == d1.id }

        assertNotNull(nodeRom)
        assertNotNull(nodeHab)
        assertEquals(1, nodeRom!!.connectionCount)
        assertEquals(1, nodeHab!!.connectionCount)
    }

    // 15. Knowledge graph safely handles broken/deleted links ([Unresolved Link])
    @Test
    fun testKnowledgeGraphSafelyHandlesBrokenDeletedLinks() {
        val d1 = notebookRepository.createNewInvestigation(title = "Living Dossier", claimText = "Active claim.")
        val dTemp = notebookRepository.createNewInvestigation(title = "Doomed Dossier", claimText = "Temporary claim.")

        notebookRepository.addCrossInvestigationLink(
            d1.id,
            InvestigationKnowledgeLink(
                targetDossierId = dTemp.id,
                targetDossierTitle = dTemp.effectiveTitle,
                relationshipType = InvestigationLinkType.FOLLOW_UP_INVESTIGATION,
                explanation = "Follow up planned."
            )
        )

        // Now delete dTemp
        notebookRepository.deleteDossier(dTemp.id)

        val graph = notebookRepository.buildKnowledgeGraph()
        val unresolvedNode = graph.nodes.find { it.id == dTemp.id }
        assertNotNull(unresolvedNode)
        assertTrue(unresolvedNode!!.isMissingOrDeleted)
        assertTrue(unresolvedNode.title.contains("[Unresolved Link]"))

        val edge = graph.edges.find { it.targetDossierId == dTemp.id }
        assertNotNull(edge)
        assertTrue(edge!!.isTargetMissing)
    }

    // 16. Knowledge graph filtering by InvestigationLinkType
    @Test
    fun testKnowledgeGraphFilterByLinkType() {
        val d1 = notebookRepository.createNewInvestigation(title = "Base Doc", claimText = "Base Claim")
        val d2 = notebookRepository.createNewInvestigation(title = "Passage Doc", claimText = "Passage Claim")
        val d3 = notebookRepository.createNewInvestigation(title = "Competing Doc", claimText = "Competing Claim")

        notebookRepository.addCrossInvestigationLink(
            d1.id,
            InvestigationKnowledgeLink(
                targetDossierId = d2.id,
                targetDossierTitle = d2.effectiveTitle,
                relationshipType = InvestigationLinkType.SAME_BIBLICAL_PASSAGE
            )
        )
        notebookRepository.addCrossInvestigationLink(
            d1.id,
            InvestigationKnowledgeLink(
                targetDossierId = d3.id,
                targetDossierTitle = d3.effectiveTitle,
                relationshipType = InvestigationLinkType.CONTRADICTORY_OR_COMPETING_CLAIM
            )
        )

        val filteredGraph = notebookRepository.buildKnowledgeGraph(filterType = InvestigationLinkType.SAME_BIBLICAL_PASSAGE)
        assertEquals(1, filteredGraph.edges.size)
        assertEquals(InvestigationLinkType.SAME_BIBLICAL_PASSAGE, filteredGraph.edges[0].relationshipType)
    }

    // 17. Large archive search and filter performance (50+ dossiers)
    @Test
    fun testLargeArchiveSearchAndFilterPerformance() {
        // Create 55 dossiers
        for (i in 1..55) {
            notebookRepository.createNewInvestigation(
                title = "Historical Dossier #$i",
                claimText = "Theological proposition regarding historical era $i in redemptive chronology.",
                tags = listOf("ARCHIVE_TEST", if (i % 2 == 0) "EVEN" else "ODD")
            )
        }

        val startTime = System.currentTimeMillis()
        val results = notebookRepository.searchAndFilter(
            query = "era 42",
            selectedTag = "EVEN"
        )
        val duration = System.currentTimeMillis() - startTime

        assertEquals(1, results.size)
        assertEquals("Historical Dossier #42", results[0].title)
        assertTrue("Search across 55 dossiers should execute rapidly (< 300ms)", duration < 300)
    }

    // 18. Backward compatibility preserving Phase 1 through 11 fields
    @Test
    fun testBackwardCompatibilityPreservesPhase1Through11Fields() {
        val dossier = buildComprehensiveSampleDossier()
        val json = notebookRepository.exportDossierJson(dossier.id)
        assertNotNull(json)

        // Delete existing dossier so duplicate-protection does not assign a new copy UUID
        notebookRepository.deleteDossier(dossier.id)
        val imported = notebookRepository.importDossierJson(json!!)
        assertNotNull(imported)
        assertEquals(dossier.id, imported!!.id)
        assertEquals(dossier.effectiveTitle, imported.effectiveTitle)
        assertEquals(dossier.hermeneuticalFrameworks.size, imported.hermeneuticalFrameworks.size)
        assertEquals(dossier.interpretationComparisons.size, imported.interpretationComparisons.size)
        assertEquals(dossier.scriptureContexts.size, imported.scriptureContexts.size)
        assertEquals(dossier.canonicalSynthesis?.theologicalSynthesis, imported.canonicalSynthesis?.theologicalSynthesis)
        assertEquals(dossier.comparativeAssessment?.selectedStatement, imported.comparativeAssessment?.selectedStatement)
    }

    // 19. Campaign progression and XP independence
    @Test
    fun testCampaignProgressionAndXpIndependence() {
        gameRepository.recordLevelCompletion(1, 100, DiscernmentSkill.CLAIM_CLARITY, 0)
        val initialXp = gameRepository.playerProgress.value.totalDiscernmentXP
        val initialLevel = gameRepository.playerProgress.value.highestUnlockedLevel

        // Perform export, search, tagging, graph generation
        val dossier = buildComprehensiveSampleDossier()
        exportService.generateInvestigationMarkdown(dossier)
        notebookRepository.searchAndFilter("test")
        notebookRepository.renameTagAcrossArchive("ROMANS", "ROMANS_RENAMED")
        notebookRepository.buildKnowledgeGraph()
        notebookRepository.deleteDossier(dossier.id)

        // Verify zero mutation of player game progress
        val finalXp = gameRepository.playerProgress.value.totalDiscernmentXP
        val finalLevel = gameRepository.playerProgress.value.highestUnlockedLevel

        assertEquals(initialXp, finalXp)
        assertEquals(initialLevel, finalLevel)
    }

    // 20. Offline-first verification: zero network permissions, zero remote AI
    @Test
    fun testOfflineFirstVerificationZeroNetworkPermissions() {
        val manifestFile = File("src/main/AndroidManifest.xml")
        val manifestContent = if (manifestFile.exists()) manifestFile.readText() else {
            File("app/src/main/AndroidManifest.xml").readText()
        }

        assertFalse(
            "Application MUST NOT declare android.permission.INTERNET",
            manifestContent.contains("android.permission.INTERNET")
        )
        assertFalse(
            "Application MUST NOT declare android.permission.ACCESS_NETWORK_STATE",
            manifestContent.contains("ACCESS_NETWORK_STATE")
        )
    }
}
