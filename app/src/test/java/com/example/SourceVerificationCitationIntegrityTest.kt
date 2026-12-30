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
 * Phase 9: Source Verification and Citation Integrity Test Suite.
 *
 * Implements automated validation for the 20 specifications:
 * 1. Default cautious verification state
 * 2. SourceAccessMethod enum round-trip
 * 3. QuotationContentCheckStatus enum round-trip
 * 4. ContextCheckStatus enum round-trip
 * 5. ClaimRelevanceLevel enum round-trip
 * 6. User-reported check flag preservation & distinction
 * 7. Bibliographic fields serialization & deserialization
 * 8. Subclaim linkage by ID
 * 9. Source discrepancy creation (claimed vs observed)
 * 10. Source discrepancy resolution toggle
 * 11. Discrepancy linkage to evidence item
 * 12. Follow-up research task multi-linkage
 * 13. Accurate evidence review summary computation
 * 14. Absence of composite credibility percentage
 * 15. Scripture exact wording and user-examined flag
 * 16. Scripture notice warning preservation
 * 17. Backward compatibility for legacy Phase 8 JSON
 * 18. Round-trip export and import fidelity
 * 19. Human-readable export verification sections
 * 20. Repository mutation audit tracking
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SourceVerificationCitationIntegrityTest {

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

    // 1. Evidence items default to cautious state
    @Test
    fun testEvidenceItemsDefaultToCautiousState() {
        val item = EvidenceLedgerItem(
            description = "Unchecked citation from internet article"
        )

        assertEquals(EvidenceVerificationStatus.UNVERIFIED, item.verificationStatus)
        assertEquals(SourceAccessMethod.DETAILS_ENTERED_CONTENT_NOT_EXAMINED, item.sourceAccessMethod)
        assertEquals(QuotationContentCheckStatus.UNCHECKED, item.quotationContentCheck)
        assertEquals(ContextCheckStatus.NOT_EXAMINED, item.contextCheck)
        assertEquals(ClaimRelevanceLevel.RELATIONSHIP_UNCLEAR, item.claimRelevance)
        assertFalse(item.isUserReportedCheck)
        assertNull(item.publisherOrInstitution)
        assertNull(item.editionOrVersion)
        assertNull(item.dateAccessedOrExamined)
        assertNull(item.actualQuotationOrPassageExamined)
        assertNull(item.linkedSubclaimId)
    }

    // 2. SourceAccessMethod enum values persist accurately
    @Test
    fun testSourceAccessMethodEnumValuesPersist() {
        SourceAccessMethod.values().forEach { method ->
            val item = EvidenceLedgerItem(
                description = "Source examined via ${method.name}",
                sourceAccessMethod = method
            )
            val dossier = notebookRepository.createInvestigation(
                title = "Access Method Test ${method.name}",
                claim = "Checking access method ${method.name}"
            )
            val updated = notebookRepository.updateEvidenceLedger(dossier.id, listOf(item))
            assertNotNull(updated)
            assertEquals(method, updated!!.evidenceLedger.first().sourceAccessMethod)

            // Test JSON round-trip
            val json = handoffService.exportToJson(updated)
            val imported = handoffService.importFromJson(json)
            assertNotNull(imported)
            assertEquals(method, imported!!.evidenceLedger.first().sourceAccessMethod)
        }
    }

    // 3. QuotationContentCheckStatus enum values persist accurately
    @Test
    fun testQuotationContentCheckStatusEnumValuesPersist() {
        QuotationContentCheckStatus.values().forEach { status ->
            val item = EvidenceLedgerItem(
                description = "Content check test ${status.name}",
                quotationContentCheck = status
            )
            val dossier = notebookRepository.createInvestigation(
                title = "Content Check Test ${status.name}",
                claim = "Checking content check ${status.name}"
            )
            val updated = notebookRepository.updateEvidenceLedger(dossier.id, listOf(item))
            assertNotNull(updated)
            assertEquals(status, updated!!.evidenceLedger.first().quotationContentCheck)

            val json = handoffService.exportToJson(updated)
            val imported = handoffService.importFromJson(json)
            assertNotNull(imported)
            assertEquals(status, imported!!.evidenceLedger.first().quotationContentCheck)
        }
    }

    // 4. ContextCheckStatus enum values persist accurately
    @Test
    fun testContextCheckStatusEnumValuesPersist() {
        ContextCheckStatus.values().forEach { status ->
            val item = EvidenceLedgerItem(
                description = "Context check test ${status.name}",
                contextCheck = status
            )
            val dossier = notebookRepository.createInvestigation(
                title = "Context Check Test ${status.name}",
                claim = "Checking context status ${status.name}"
            )
            val updated = notebookRepository.updateEvidenceLedger(dossier.id, listOf(item))
            assertNotNull(updated)
            assertEquals(status, updated!!.evidenceLedger.first().contextCheck)

            val json = handoffService.exportToJson(updated)
            val imported = handoffService.importFromJson(json)
            assertNotNull(imported)
            assertEquals(status, imported!!.evidenceLedger.first().contextCheck)
        }
    }

    // 5. ClaimRelevanceLevel enum values persist accurately
    @Test
    fun testClaimRelevanceLevelEnumValuesPersist() {
        ClaimRelevanceLevel.values().forEach { level ->
            val item = EvidenceLedgerItem(
                description = "Relevance test ${level.name}",
                claimRelevance = level
            )
            val dossier = notebookRepository.createInvestigation(
                title = "Relevance Test ${level.name}",
                claim = "Checking claim relevance ${level.name}"
            )
            val updated = notebookRepository.updateEvidenceLedger(dossier.id, listOf(item))
            assertNotNull(updated)
            assertEquals(level, updated!!.evidenceLedger.first().claimRelevance)

            val json = handoffService.exportToJson(updated)
            val imported = handoffService.importFromJson(json)
            assertNotNull(imported)
            assertEquals(level, imported!!.evidenceLedger.first().claimRelevance)
        }
    }

    // 6. User-reported check flag is preserved and distinguishable
    @Test
    fun testUserReportedCheckFlagPreservedAndDistinguishable() {
        val checkedItem = EvidenceLedgerItem(
            description = "Josephus Antiquities 18.3.3",
            sourceTitle = "Antiquities of the Jews",
            isUserReportedCheck = true,
            verificationStatus = EvidenceVerificationStatus.VERIFIED
        )
        val uncheckedItem = EvidenceLedgerItem(
            description = "Quoted by popular blog without citation",
            isUserReportedCheck = false,
            verificationStatus = EvidenceVerificationStatus.UNVERIFIED
        )

        val dossier = notebookRepository.createInvestigation(
            title = "User Reported Check Test",
            claim = "Historical accounts"
        )
        val updated = notebookRepository.updateEvidenceLedger(dossier.id, listOf(checkedItem, uncheckedItem))
        assertNotNull(updated)

        assertTrue(updated!!.evidenceLedger[0].isUserReportedCheck)
        assertFalse(updated.evidenceLedger[1].isUserReportedCheck)

        val textExport = handoffService.formatHumanReadableExport(updated)
        assertTrue(textExport.contains("User-Reported Check (TRUTH LENS does not certify external sources)"))
        assertTrue(textExport.contains("Unchecked by User"))
    }

    // 7. Bibliographic fields serialize and deserialize accurately
    @Test
    fun testBibliographicFieldsSerialization() {
        val item = EvidenceLedgerItem(
            description = "Justin Martyr Dialogue with Trypho",
            sourceTitle = "Dialogue with Trypho",
            authorOrInstitution = "Justin Martyr",
            publisherOrInstitution = "Catholic University of America Press",
            editionOrVersion = "Fathers of the Church Vol 6",
            publicationOrCompositionDate = "c. 155-160 AD",
            passageOrPageLocation = "Chapter 48.4",
            dateAccessedOrExamined = "2026-11-01",
            bibliographicNotes = "English translation by Thomas B. Falls, revised by Thomas P. Halton",
            sourceClassification = SourceClassificationType.CHURCH_HISTORICAL
        )

        val dossier = notebookRepository.createInvestigation(
            title = "Bibliographic Test",
            claim = "Patristic testimony"
        )
        val saved = notebookRepository.updateEvidenceLedger(dossier.id, listOf(item))
        assertNotNull(saved)

        val json = handoffService.exportToJson(saved!!)
        val reloaded = handoffService.importFromJson(json)
        assertNotNull(reloaded)

        val reloadedItem = reloaded!!.evidenceLedger.first()
        assertEquals("Justin Martyr Dialogue with Trypho", reloadedItem.description)
        assertEquals("Catholic University of America Press", reloadedItem.publisherOrInstitution)
        assertEquals("Fathers of the Church Vol 6", reloadedItem.editionOrVersion)
        assertEquals("c. 155-160 AD", reloadedItem.publicationOrCompositionDate)
        assertEquals("Chapter 48.4", reloadedItem.passageOrPageLocation)
        assertEquals("2026-11-01", reloadedItem.dateAccessedOrExamined)
        assertEquals("English translation by Thomas B. Falls, revised by Thomas P. Halton", reloadedItem.bibliographicNotes)
        assertEquals(SourceClassificationType.CHURCH_HISTORICAL, reloadedItem.sourceClassification)
    }

    // 8. Evidence item links to subclaim by ID
    @Test
    fun testEvidenceItemLinksToSubclaimById() {
        val subclaimId = UUID.randomUUID().toString()
        val subclaim = DecomposedSubclaimItem(
            id = subclaimId,
            wording = "Subclaim: Early Christians met on Sunday",
            classification = SubclaimClassification.FACTUAL
        )
        val evidence = EvidenceLedgerItem(
            description = "Pliny the Younger Epistles 10.96",
            sourceTitle = "Epistulae",
            linkedSubclaimId = subclaimId
        )

        val dossier = notebookRepository.createInvestigation(title = "Subclaim Link Test", claim = "Early worship")
        notebookRepository.updateSubclaims(dossier.id, listOf(subclaim))
        val updated = notebookRepository.updateEvidenceLedger(dossier.id, listOf(evidence))
        assertNotNull(updated)

        assertEquals(subclaimId, updated!!.evidenceLedger.first().linkedSubclaimId)

        val json = handoffService.exportToJson(updated)
        val imported = handoffService.importFromJson(json)
        assertNotNull(imported)
        assertEquals(subclaimId, imported!!.evidenceLedger.first().linkedSubclaimId)
    }

    // 9. Source discrepancies can be created with expected vs observed details
    @Test
    fun testSourceDiscrepanciesCreationWithExpectedVsObserved() {
        val discrepancy = SourceDiscrepancyItem(
            sourceTitle = "Eusebius Historia Ecclesiastica 3.39",
            description = "Divergence regarding Matthew composition language",
            expected = "Claimed that Papias said Matthew wrote Greek directly",
            actuallyObserved = "Greek text states Matthew composed sayings in Hebrew/Aramaic dialect",
            isResolved = false,
            furtherExaminationNeeded = "Examine whether 'Hebraidi dialektoi' refers to language or Hebrew style",
            notes = "Crucial distinction often blurred in secondary apologetics books"
        )

        val dossier = notebookRepository.createInvestigation(
            title = "Discrepancy Test",
            claim = "Gospel origins"
        )
        val updated = notebookRepository.addSourceDiscrepancy(dossier.id, discrepancy)
        assertNotNull(updated)
        assertEquals(1, updated!!.sourceDiscrepancies.size)

        val retrieved = updated.sourceDiscrepancies.first()
        assertEquals("Eusebius Historia Ecclesiastica 3.39", retrieved.sourceTitle)
        assertEquals("Claimed that Papias said Matthew wrote Greek directly", retrieved.expected)
        assertEquals("Greek text states Matthew composed sayings in Hebrew/Aramaic dialect", retrieved.actuallyObserved)
        assertFalse(retrieved.isResolved)
    }

    // 10. Source discrepancy resolution status toggles and persists
    @Test
    fun testSourceDiscrepancyResolutionStatusToggle() {
        val discrepancy = SourceDiscrepancyItem(
            sourceTitle = "Jerome Commentary on Galatians",
            description = "Apparent contradiction on Peter in Antioch",
            isResolved = false
        )
        val dossier = notebookRepository.createInvestigation(title = "Toggle Test", claim = "Peter in Antioch")
        notebookRepository.addSourceDiscrepancy(dossier.id, discrepancy)

        // Mark resolved
        val resolved = notebookRepository.resolveSourceDiscrepancy(dossier.id, discrepancy.id, true)
        assertNotNull(resolved)
        assertTrue(resolved!!.sourceDiscrepancies.first().isResolved)

        // Reopen
        val reopened = notebookRepository.resolveSourceDiscrepancy(dossier.id, discrepancy.id, false)
        assertNotNull(reopened)
        assertFalse(reopened!!.sourceDiscrepancies.first().isResolved)
    }

    // 11. Discrepancy links to evidence item by ID
    @Test
    fun testDiscrepancyLinksToEvidenceItemById() {
        val evidenceId = UUID.randomUUID().toString()
        val evidence = EvidenceLedgerItem(
            id = evidenceId,
            description = "Tertullian Apology 21",
            sourceTitle = "Apologeticus"
        )
        val discrepancy = SourceDiscrepancyItem(
            evidenceId = evidenceId,
            sourceTitle = "Tertullian Apology 21",
            description = "Omission of qualifying clause in citation"
        )

        val dossier = notebookRepository.createInvestigation(title = "Evidence Link Test", claim = "Tertullian claim")
        notebookRepository.updateEvidenceLedger(dossier.id, listOf(evidence))
        val updated = notebookRepository.addSourceDiscrepancy(dossier.id, discrepancy)
        assertNotNull(updated)

        assertEquals(evidenceId, updated!!.sourceDiscrepancies.first().evidenceId)

        val json = handoffService.exportToJson(updated)
        val imported = handoffService.importFromJson(json)
        assertNotNull(imported)
        assertEquals(evidenceId, imported!!.sourceDiscrepancies.first().evidenceId)
    }

    // 12. Follow-up research task multi-linkage (evidence, subclaim, discrepancy)
    @Test
    fun testFollowUpResearchTaskMultiLinkage() {
        val evId = "ev-101"
        val subId = "sub-202"
        val discId = "disc-303"

        val step = InvestigativeFollowUpStep(
            description = "Compare Latin text against Greek fragment",
            linkedEvidenceId = evId,
            linkedSubclaimId = subId,
            linkedDiscrepancyId = discId
        )

        val dossier = notebookRepository.createInvestigation(title = "Task Linkage Test", claim = "Linkage claim")
        val updated = notebookRepository.updateFollowUpSteps(dossier.id, listOf(step))
        assertNotNull(updated)

        val retrievedStep = updated!!.followUpSteps.first()
        assertEquals(evId, retrievedStep.linkedEvidenceId)
        assertEquals(subId, retrievedStep.linkedSubclaimId)
        assertEquals(discId, retrievedStep.linkedDiscrepancyId)

        val json = handoffService.exportToJson(updated)
        val imported = handoffService.importFromJson(json)
        assertNotNull(imported)
        val importedStep = imported!!.followUpSteps.first()
        assertEquals(evId, importedStep.linkedEvidenceId)
        assertEquals(subId, importedStep.linkedSubclaimId)
        assertEquals(discId, importedStep.linkedDiscrepancyId)
    }

    // 13. Evidence review summary computes correct counts across all dimensions
    @Test
    fun testEvidenceReviewSummaryComputation() {
        val item1 = EvidenceLedgerItem(
            description = "Item 1 unexamined",
            category = EvidenceCategory.SUPPORTING,
            sourceAccessMethod = SourceAccessMethod.DETAILS_ENTERED_CONTENT_NOT_EXAMINED,
            quotationContentCheck = QuotationContentCheckStatus.UNCHECKED,
            contextCheck = ContextCheckStatus.NOT_EXAMINED,
            claimRelevance = ClaimRelevanceLevel.RELATIONSHIP_UNCLEAR
        )
        val item2 = EvidenceLedgerItem(
            description = "Item 2 physical checked",
            category = EvidenceCategory.DIRECT,
            sourceAccessMethod = SourceAccessMethod.PHYSICAL_COPY_EXAMINED,
            quotationContentCheck = QuotationContentCheckStatus.EXACT_WORDING_CHECKED,
            contextCheck = ContextCheckStatus.IMMEDIATE_CONTEXT_EXAMINED,
            claimRelevance = ClaimRelevanceLevel.DIRECTLY_ADDRESSES_PROPOSITION,
            isUserReportedCheck = true
        )
        val item3 = EvidenceLedgerItem(
            description = "Item 3 challenging digital",
            category = EvidenceCategory.CHALLENGING,
            sourceAccessMethod = SourceAccessMethod.DIGITAL_COPY_EXAMINED,
            quotationContentCheck = QuotationContentCheckStatus.PARAPHRASE_CHECKED,
            contextCheck = ContextCheckStatus.WIDER_DOCUMENT_OR_CHAPTER_EXAMINED,
            claimRelevance = ClaimRelevanceLevel.CHALLENGES_PROPOSITION,
            isUserReportedCheck = true
        )
        val item4 = EvidenceLedgerItem(
            description = "Item 4 contextual",
            category = EvidenceCategory.CONTEXTUAL,
            sourceAccessMethod = SourceAccessMethod.ACCESS_UNAVAILABLE,
            quotationContentCheck = QuotationContentCheckStatus.CANNOT_VERIFY_WITH_AVAILABLE_MATERIAL,
            contextCheck = ContextCheckStatus.CONTEXT_REMAINS_UNCERTAIN,
            claimRelevance = ClaimRelevanceLevel.PROVIDES_CONTEXT
        )

        val disc1 = SourceDiscrepancyItem(sourceTitle = "Source A", description = "Open discrepancy", isResolved = false)
        val disc2 = SourceDiscrepancyItem(sourceTitle = "Source B", description = "Resolved discrepancy", isResolved = true)

        val step1 = InvestigativeFollowUpStep(description = "Open step", isCompleted = false)
        val step2 = InvestigativeFollowUpStep(description = "Done step", isCompleted = true)

        val dossier = InvestigationDossier(
            originalClaimText = "Testing Review Summary",
            evidenceLedger = listOf(item1, item2, item3, item4),
            sourceDiscrepancies = listOf(disc1, disc2),
            followUpSteps = listOf(step1, step2)
        )

        val summary = dossier.evidenceReviewSummary
        assertEquals(4, summary.totalEvidenceCount)
        assertEquals(2, summary.unexaminedDetailsCount) // item1 (DETAILS_ENTERED) + item4 (ACCESS_UNAVAILABLE)
        assertEquals(2, summary.contentCheckedCount) // item2 (EXACT_WORDING) + item3 (PARAPHRASE)
        assertEquals(2, summary.contextExaminedCount) // item2 (IMMEDIATE) + item3 (WIDER_DOCUMENT)
        assertEquals(1, summary.unresolvedDiscrepanciesCount) // disc1
        assertEquals(1, summary.uncertainRelevanceCount) // item1 (RELATIONSHIP_UNCLEAR)
        assertEquals(2, summary.supportingCount) // item1 + item2
        assertEquals(1, summary.challengingCount) // item3
        assertEquals(1, summary.inconclusiveCount) // item4 (CONTEXTUAL)
        assertEquals(1, summary.openResearchTasksCount) // step1
    }

    // 14. Evidence review summary does not compute or expose composite percentage
    @Test
    fun testEvidenceReviewSummaryExcludesCredibilityPercentage() {
        val summary = EvidenceReviewSummary(
            totalEvidenceCount = 10,
            unexaminedDetailsCount = 2,
            contentCheckedCount = 8,
            contextExaminedCount = 6,
            unresolvedDiscrepanciesCount = 1,
            uncertainRelevanceCount = 2,
            supportingCount = 7,
            challengingCount = 2,
            inconclusiveCount = 1,
            openResearchTasksCount = 3
        )

        // Reflection test: ensure no field represents percentage or floating point truth score
        val fields = summary::class.java.declaredFields
        for (field in fields) {
            assertEquals(
                "EvidenceReviewSummary must only contain discrete Int counters, not floating point or composite scores: ${field.name}",
                Int::class.javaPrimitiveType,
                field.type
            )
        }
    }

    // 15. Scripture context items preserve exact wording examined and user-examined flag
    @Test
    fun testScriptureContextItemsExactWordingAndUserExaminedFlag() {
        val scripture = ScriptureContextItem(
            book = "John",
            chapterAndVerse = "1:1",
            translation = "NA28 / Greek",
            exactWordingExamined = "Ἐν ἀρχῇ ἦν ὁ λόγος, καὶ ὁ λόγος ἦν πρὸς τὸν θεόν, καὶ θεὸς ἦν ὁ λόγος.",
            isWordingExaminedByUser = true,
            proposedCanonicalConnection = "Genesis 1:1, Proverbs 8:22-31",
            applicationToClaim = "Direct textual evidence for pre-existence and deity"
        )

        val dossier = notebookRepository.createInvestigation(title = "Scripture Exact Wording Test", claim = "John 1:1 claim")
        val updated = notebookRepository.updateScriptureContexts(dossier.id, listOf(scripture))
        assertNotNull(updated)

        val saved = updated!!.scriptureContexts.first()
        assertEquals("Ἐν ἀρχῇ ἦν ὁ λόγος, καὶ ὁ λόγος ἦν πρὸς τὸν θεόν, καὶ θεὸς ἦν ὁ λόγος.", saved.exactWordingExamined)
        assertTrue(saved.isWordingExaminedByUser)
        assertEquals("Genesis 1:1, Proverbs 8:22-31", saved.proposedCanonicalConnection)
        assertEquals("Direct textual evidence for pre-existence and deity", saved.applicationToClaim)

        val json = handoffService.exportToJson(updated)
        val imported = handoffService.importFromJson(json)
        assertNotNull(imported)
        val importedItem = imported!!.scriptureContexts.first()
        assertEquals(saved.exactWordingExamined, importedItem.exactWordingExamined)
        assertTrue(importedItem.isWordingExaminedByUser)
        assertEquals(saved.proposedCanonicalConnection, importedItem.proposedCanonicalConnection)
        assertEquals(saved.applicationToClaim, importedItem.applicationToClaim)
    }

    // 16. Scripture context items include text warning notice
    @Test
    fun testScriptureContextItemIncludesTextWarning() {
        val scripture = ScriptureContextItem(
            book = "Romans",
            chapterAndVerse = "8:28"
        )
        assertTrue(
            scripture.applicationTextWarning.contains("TRUTH LENS™ does not independently authenticate translations")
        )
    }

    // 17. Backward compatibility: legacy Phase 8 JSON lacking Phase 9 fields imports cleanly
    @Test
    fun testBackwardCompatibilityLegacyPhase8Json() {
        val legacyPhase8Json = """
        {
            "id": "legacy-dossier-001",
            "schemaVersion": "1.0.0",
            "createdAtEpochMs": 1700000000000,
            "lastModifiedEpochMs": 1700000000000,
            "sourceCampaignId": "learn_to_see",
            "sourceLevelNumber": 12,
            "sourceLevelTitle": "The Transfer Test",
            "isFromUnfinishedDraft": false,
            "title": "Legacy Phase 8 Investigation",
            "status": "ASSESSMENT_PROVISIONAL",
            "tags": ["Legacy", "Phase8"],
            "originalClaimText": "Legacy claim without phase 9 fields",
            "evidenceLedger": [
                {
                    "id": "legacy-ev-1",
                    "description": "Legacy evidence description",
                    "category": "SUPPORTING",
                    "sourceTitle": "Josephus Wars",
                    "passageOrPageLocation": "Book 2",
                    "verificationStatus": "UNVERIFIED",
                    "userInterpretation": "Legacy user note",
                    "provenance": "PLAYER_INPUT"
                }
            ],
            "scriptureContexts": [
                {
                    "id": "legacy-sc-1",
                    "book": "Mark",
                    "chapterAndVerse": "1:1",
                    "immediateLiteraryContext": "Opening gospel line"
                }
            ],
            "followUpSteps": [
                {
                    "id": "legacy-step-1",
                    "description": "Check commentary",
                    "isCompleted": false
                }
            ]
        }
        """.trimIndent()

        val imported = handoffService.importFromJson(legacyPhase8Json)
        assertNotNull(imported)
        assertEquals("legacy-dossier-001", imported!!.id)
        assertEquals(1, imported.evidenceLedger.size)

        val ev = imported.evidenceLedger.first()
        assertEquals("Legacy evidence description", ev.description)
        // Verify default Phase 9 fields populated cautiously:
        assertEquals(SourceAccessMethod.DETAILS_ENTERED_CONTENT_NOT_EXAMINED, ev.sourceAccessMethod)
        assertEquals(QuotationContentCheckStatus.UNCHECKED, ev.quotationContentCheck)
        assertEquals(ContextCheckStatus.NOT_EXAMINED, ev.contextCheck)
        assertEquals(ClaimRelevanceLevel.RELATIONSHIP_UNCLEAR, ev.claimRelevance)
        assertFalse(ev.isUserReportedCheck)
        assertNull(ev.publisherOrInstitution)
        assertNull(ev.editionOrVersion)
        assertNull(ev.dateAccessedOrExamined)

        // Verify scripture has defaults
        val sc = imported.scriptureContexts.first()
        assertNull(sc.exactWordingExamined)
        assertFalse(sc.isWordingExaminedByUser)
        assertTrue(sc.applicationTextWarning.isNotBlank())

        // Verify follow up steps has null linkages
        val fs = imported.followUpSteps.first()
        assertNull(fs.linkedEvidenceId)
        assertNull(fs.linkedSubclaimId)
        assertNull(fs.linkedDiscrepancyId)

        // Verify discrepancies list is empty
        assertTrue(imported.sourceDiscrepancies.isEmpty())
    }

    // 18. Round-trip export and import fidelity preserves all Phase 9 fields
    @Test
    fun testRoundTripExportAndImportPreservesAllPhase9Fields() {
        val evidenceItem = EvidenceLedgerItem(
            id = "roundtrip-ev-1",
            description = "Detailed archaeological inscription",
            category = EvidenceCategory.DIRECT,
            sourceTitle = "Tel Dan Inscription",
            authorOrInstitution = "Israel Antiquities Authority",
            publisherOrInstitution = "Israel Exploration Journal",
            editionOrVersion = "Editio Princeps (Biran & Naveh)",
            publicationOrCompositionDate = "c. 840 BC",
            passageOrPageLocation = "Fragments A, B1, B2",
            dateAccessedOrExamined = "2026-10-20",
            bibliographicNotes = "Biran and Naveh, An Aramaic Stele Fragment from Tel Dan",
            sourceClassification = SourceClassificationType.ARCHAEOLOGY_EPIGRAPHY,
            sourceAccessMethod = SourceAccessMethod.RELIABLE_REPRODUCTION_EXAMINED,
            quotationContentCheck = QuotationContentCheckStatus.EXACT_WORDING_CHECKED,
            actualQuotationOrPassageExamined = "bytdwd (House of David)",
            quotationLocation = "Line 9",
            quotationDifferencesNotes = "Word divider omitted between by and tdwd in early popular reports",
            contextCheck = ContextCheckStatus.HISTORICAL_OR_LITERARY_CONTEXT_EXAMINED,
            contextFindingsNotes = "Victory stele erected by King of Aram-Damascus, probably Hazael",
            claimRelevance = ClaimRelevanceLevel.DIRECTLY_ADDRESSES_PROPOSITION,
            relevanceExplanation = "Direct extrabiblical epigraphic witness to Davidic dynasty",
            isUserReportedCheck = true,
            linkedSubclaimId = "subclaim-davidic-line"
        )

        val discrepancy = SourceDiscrepancyItem(
            id = "roundtrip-disc-1",
            evidenceId = "roundtrip-ev-1",
            sourceTitle = "Tel Dan Inscription",
            description = "Divergence between popular claim of 'House of Beloved' and published reading",
            expected = "Popular claim: 'bytdwd' might mean 'house of beloved' or 'house of uncle'",
            actuallyObserved = "Scholarly consensus confirms 'bytdwd' parallels 'byt-omri' (House of Omri)",
            isResolved = true,
            furtherExaminationNeeded = "Review Davies (1994) objection and subsequent rejoinders",
            notes = "Epigraphic consensus firmly settled by discovery of B1/B2 fragments in 1994"
        )

        val scriptureItem = ScriptureContextItem(
            id = "roundtrip-sc-1",
            book = "2 Samuel",
            chapterAndVerse = "7:12-16",
            translation = "ESV / MT",
            exactWordingExamined = "I will raise up your offspring after you... and I will establish the throne of his kingdom forever.",
            isWordingExaminedByUser = true,
            immediateLiteraryContext = "Nathan's oracle to David regarding the temple and unconditional dynasty",
            widerBookContext = "Transition from united monarchy to dynastic succession promise",
            historicalCulturalContext = "Ancient Near Eastern royal grant covenant genre",
            canonicalConnections = "Psalm 89, Isaiah 9:6-7, Luke 1:32-33",
            proposedCanonicalConnection = "Covenant fulfillment in Jesus as the Son of David",
            applicationToClaim = "Theological foundation for messianic title and continuity"
        )

        val step = InvestigativeFollowUpStep(
            id = "roundtrip-fs-1",
            description = "Consult Hebrew Union College excavation reports",
            isCompleted = false,
            notes = "Review Dr. Gila Cook's site photography",
            linkedEvidenceId = "roundtrip-ev-1",
            linkedSubclaimId = "subclaim-davidic-line",
            linkedDiscrepancyId = "roundtrip-disc-1"
        )

        val originalDossier = InvestigationDossier(
            id = "full-roundtrip-dossier",
            originalClaimText = "The House of David was a historical dynasty documented outside Scripture",
            workingClaimText = "Extrabiblical 9th-century BC epigraphic evidence confirms the Davidic dynasty name",
            evidenceLedger = listOf(evidenceItem),
            sourceDiscrepancies = listOf(discrepancy),
            scriptureContexts = listOf(scriptureItem),
            followUpSteps = listOf(step)
        )

        val json = handoffService.exportToJson(originalDossier)
        val imported = handoffService.importFromJson(json)
        assertNotNull(imported)

        // Verify evidence ledger item
        val reloadedEv = imported!!.evidenceLedger.first()
        assertEquals(evidenceItem.id, reloadedEv.id)
        assertEquals(evidenceItem.publisherOrInstitution, reloadedEv.publisherOrInstitution)
        assertEquals(evidenceItem.editionOrVersion, reloadedEv.editionOrVersion)
        assertEquals(evidenceItem.publicationOrCompositionDate, reloadedEv.publicationOrCompositionDate)
        assertEquals(evidenceItem.passageOrPageLocation, reloadedEv.passageOrPageLocation)
        assertEquals(evidenceItem.dateAccessedOrExamined, reloadedEv.dateAccessedOrExamined)
        assertEquals(evidenceItem.bibliographicNotes, reloadedEv.bibliographicNotes)
        assertEquals(evidenceItem.sourceClassification, reloadedEv.sourceClassification)
        assertEquals(evidenceItem.sourceAccessMethod, reloadedEv.sourceAccessMethod)
        assertEquals(evidenceItem.quotationContentCheck, reloadedEv.quotationContentCheck)
        assertEquals(evidenceItem.actualQuotationOrPassageExamined, reloadedEv.actualQuotationOrPassageExamined)
        assertEquals(evidenceItem.quotationLocation, reloadedEv.quotationLocation)
        assertEquals(evidenceItem.quotationDifferencesNotes, reloadedEv.quotationDifferencesNotes)
        assertEquals(evidenceItem.contextCheck, reloadedEv.contextCheck)
        assertEquals(evidenceItem.contextFindingsNotes, reloadedEv.contextFindingsNotes)
        assertEquals(evidenceItem.claimRelevance, reloadedEv.claimRelevance)
        assertEquals(evidenceItem.relevanceExplanation, reloadedEv.relevanceExplanation)
        assertEquals(evidenceItem.isUserReportedCheck, reloadedEv.isUserReportedCheck)
        assertEquals(evidenceItem.linkedSubclaimId, reloadedEv.linkedSubclaimId)

        // Verify discrepancy
        val reloadedDisc = imported.sourceDiscrepancies.first()
        assertEquals(discrepancy.id, reloadedDisc.id)
        assertEquals(discrepancy.evidenceId, reloadedDisc.evidenceId)
        assertEquals(discrepancy.expected, reloadedDisc.expected)
        assertEquals(discrepancy.actuallyObserved, reloadedDisc.actuallyObserved)
        assertEquals(discrepancy.isResolved, reloadedDisc.isResolved)
        assertEquals(discrepancy.furtherExaminationNeeded, reloadedDisc.furtherExaminationNeeded)
        assertEquals(discrepancy.notes, reloadedDisc.notes)

        // Verify scripture
        val reloadedSc = imported.scriptureContexts.first()
        assertEquals(scriptureItem.id, reloadedSc.id)
        assertEquals(scriptureItem.exactWordingExamined, reloadedSc.exactWordingExamined)
        assertEquals(scriptureItem.isWordingExaminedByUser, reloadedSc.isWordingExaminedByUser)
        assertEquals(scriptureItem.proposedCanonicalConnection, reloadedSc.proposedCanonicalConnection)
        assertEquals(scriptureItem.applicationToClaim, reloadedSc.applicationToClaim)

        // Verify follow up step
        val reloadedStep = imported.followUpSteps.first()
        assertEquals(step.id, reloadedStep.id)
        assertEquals(step.linkedEvidenceId, reloadedStep.linkedEvidenceId)
        assertEquals(step.linkedSubclaimId, reloadedStep.linkedSubclaimId)
        assertEquals(step.linkedDiscrepancyId, reloadedStep.linkedDiscrepancyId)
    }

    // 19. Human-readable export contains verification dimensions and review summary
    @Test
    fun testHumanReadableExportContainsVerificationDimensionsAndReviewSummary() {
        val evidenceItem = EvidenceLedgerItem(
            description = "Tacitus Annals 15.44",
            sourceTitle = "Annals",
            authorOrInstitution = "Cornelius Tacitus",
            publisherOrInstitution = "Teubner Classical Library",
            sourceAccessMethod = SourceAccessMethod.PHYSICAL_COPY_EXAMINED,
            quotationContentCheck = QuotationContentCheckStatus.EXACT_WORDING_CHECKED,
            contextCheck = ContextCheckStatus.HISTORICAL_OR_LITERARY_CONTEXT_EXAMINED,
            claimRelevance = ClaimRelevanceLevel.DIRECTLY_ADDRESSES_PROPOSITION,
            isUserReportedCheck = true
        )
        val discrepancy = SourceDiscrepancyItem(
            sourceTitle = "Tacitus Annals 15.44",
            description = "Spelling variation of Chrestianos vs Christianos",
            expected = "Claimed that Tacitus used modern spelling exclusively",
            actuallyObserved = "Medicean manuscript shows original 'Chrestianos' with erasure",
            isResolved = true
        )

        val dossier = InvestigationDossier(
            originalClaimText = "Tacitus mentions Christus executed under Pontius Pilate",
            evidenceLedger = listOf(evidenceItem),
            sourceDiscrepancies = listOf(discrepancy)
        )

        val text = handoffService.formatHumanReadableExport(dossier)
        assertTrue(text.contains("EVIDENCE TO INVESTIGATE & SOURCE VERIFICATION"))
        assertTrue(text.contains("User-Reported Check (TRUTH LENS does not certify external sources)"))
        assertTrue(text.contains("Access Method: Physical Copy Examined"))
        assertTrue(text.contains("Content Check: Exact Wording Checked Against Source"))
        assertTrue(text.contains("Context Check: Historical / Literary Context Examined"))
        assertTrue(text.contains("Relevance to Claim: Directly Addresses Proposition"))
        assertTrue(text.contains("SOURCE DISCREPANCIES"))
        assertTrue(text.contains("RESOLVED"))
        assertTrue(text.contains("EVIDENCE REVIEW SUMMARY (NEUTRAL RESEARCH STATUS)"))
        assertTrue(text.contains("Total Evidence Recorded: 1"))
        assertTrue(text.contains("Notice: This review summary is an objective inventory of user-recorded research actions"))
    }

    // 20. Repository mutations update audit history appropriately
    @Test
    fun testRepositoryMutationsUpdateAuditHistory() {
        val dossier = notebookRepository.createInvestigation(
            title = "Audit History Verification Test",
            claim = "Audit testing claim"
        )
        val initialHistoryCount = dossier.revisionHistory.size

        // Add discrepancy
        val discrepancy = SourceDiscrepancyItem(
            sourceTitle = "Origen Contra Celsum",
            description = "Celsus quotation divergence"
        )
        val withDisc = notebookRepository.addSourceDiscrepancy(dossier.id, discrepancy)
        assertNotNull(withDisc)
        assertTrue(withDisc!!.revisionHistory.size > initialHistoryCount)
        val lastEntry = withDisc.revisionHistory.last()
        assertEquals("ADD_DISCREPANCY", lastEntry.changeOrigin)
        assertTrue(lastEntry.newValue?.contains("Origen Contra Celsum") == true)

        // Resolve discrepancy
        val withResolved = notebookRepository.resolveSourceDiscrepancy(dossier.id, discrepancy.id, true)
        assertNotNull(withResolved)
        val resolveEntry = withResolved!!.revisionHistory.last()
        assertEquals("RESOLVE_DISCREPANCY", resolveEntry.changeOrigin)
        assertTrue(resolveEntry.newValue?.contains("Resolved discrepancy") == true)

        // Update evidence item
        val ev = EvidenceLedgerItem(
            description = "New evidence item",
            sourceTitle = "Josephus"
        )
        val withEv = notebookRepository.updateEvidenceItem(dossier.id, ev)
        assertNotNull(withEv)
        val evEntry = withEv!!.revisionHistory.last()
        assertEquals("EVIDENCE_ITEM_EDIT", evEntry.changeOrigin)
    }
}
