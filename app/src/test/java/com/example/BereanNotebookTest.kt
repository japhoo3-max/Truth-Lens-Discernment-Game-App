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
class BereanNotebookTest {

    private lateinit var context: Context
    private lateinit var notebookRepository: BereanNotebookRepository
    private lateinit var handoffService: InvestigationHandoffService
    private lateinit var gameRepository: TruthLensRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        // Clean out test dossier directory if present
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
        notebookRepository = BereanNotebookRepository(context, handoffService)
    }

    // 1. Creating multiple independent dossiers
    @Test
    fun testCreatingMultipleIndependentDossiers() {
        val dossier1 = notebookRepository.createInvestigation(
            title = "First Investigation",
            claim = "Claim Alpha",
            status = InvestigationStatus.QUESTION_CAPTURED,
            tags = listOf("alpha", "theology")
        )

        val dossier2 = notebookRepository.createInvestigation(
            title = "Second Investigation",
            claim = "Claim Beta",
            status = InvestigationStatus.INVESTIGATION_IN_PROGRESS,
            tags = listOf("beta", "history")
        )

        assertNotEquals("Dossier IDs must be distinct", dossier1.id, dossier2.id)
        val summaries = notebookRepository.getAllSummaries()
        assertEquals("Repository must contain 2 summaries", 2, summaries.size)
        assertTrue(summaries.any { it.id == dossier1.id && it.title == "First Investigation" })
        assertTrue(summaries.any { it.id == dossier2.id && it.title == "Second Investigation" })
    }

    // 2. Stable identity during ordinary updates
    @Test
    fun testStableIdentityDuringOrdinaryUpdates() {
        val original = notebookRepository.createInvestigation(
            title = "Stable Identity Dossier",
            claim = "Original Claim Text",
            status = InvestigationStatus.QUESTION_CAPTURED,
            tags = listOf("identity")
        )

        val originalId = original.id

        // Perform normal updates
        notebookRepository.updateDossierTitle(originalId, "Updated Title")
        notebookRepository.updateDossierClaimText(originalId, "Modified Claim Text")
        notebookRepository.updateDossierStatus(originalId, InvestigationStatus.ASSESSMENT_PROVISIONAL)
        notebookRepository.updateDossierProvisionalConclusion(originalId, "New Provisional Conclusion")
        notebookRepository.updateDossierUserNotes(originalId, "Added research note")

        val reloaded = notebookRepository.getDossierById(originalId)
        assertNotNull("Dossier must exist with same ID", reloaded)
        assertEquals("ID must remain completely identical across edits", originalId, reloaded?.id)
        assertEquals("Updated Title", reloaded?.title)
        assertEquals("Modified Claim Text", reloaded?.originalClaimText)
        assertEquals(InvestigationStatus.ASSESSMENT_PROVISIONAL, reloaded?.status)
        assertEquals("New Provisional Conclusion", reloaded?.provisionalConclusion?.verdictText)
        assertEquals("Added research note", reloaded?.userNotes)
    }

    // 3. New UUID on duplication
    @Test
    fun testNewUuidOnDuplication() {
        val original = notebookRepository.createInvestigation(
            title = "Base Investigation",
            claim = "Faith and works relationship",
            status = InvestigationStatus.READY_TO_INVESTIGATE,
            tags = listOf("james", "paul")
        )

        val duplicate = notebookRepository.duplicateDossier(original.id)
        assertNotNull("Duplicate must be created successfully", duplicate)
        assertNotEquals("Duplicate must receive a brand new UUID", original.id, duplicate?.id)
        assertTrue("Duplicate title must reflect copy origin", duplicate?.title?.startsWith("Copy of Base Investigation") == true)
        assertEquals("Duplicate must preserve original claim text", original.originalClaimText, duplicate?.originalClaimText)
        assertEquals("Duplicate must preserve tags", original.tags, duplicate?.tags)

        // Verify duplication audit record was added
        val history = duplicate?.revisionHistory ?: emptyList()
        assertTrue("Duplicate must have duplication history entry",
            history.any { it.fieldChanged.contains("DUPLICAT", ignoreCase = true) && it.previousValue?.contains(original.id) == true })
    }

    // 4. Save and reopen from disk
    @Test
    fun testSaveAndReopenFromDisk() {
        val created = notebookRepository.createInvestigation(
            title = "Persistent Investigation",
            claim = "Persistent claim data",
            status = InvestigationStatus.AWAITING_EVIDENCE,
            tags = listOf("storage", "offline")
        )

        val createdId = created.id

        // Reinstantiate a brand-new repository to verify disk persistence
        val freshRepo = BereanNotebookRepository(context, handoffService)
        val loaded = freshRepo.getDossierById(createdId)

        assertNotNull("Dossier must persist and reload from disk", loaded)
        assertEquals("Persistent Investigation", loaded?.title)
        assertEquals("Persistent claim data", loaded?.originalClaimText)
        assertEquals(InvestigationStatus.AWAITING_EVIDENCE, loaded?.status)
        assertEquals(listOf("storage", "offline"), loaded?.tags)
    }

    // 5. Editing one dossier does not alter unrelated dossiers
    @Test
    fun testEditingOneDossierDoesNotAlterUnrelatedDossiers() {
        val d1 = notebookRepository.createInvestigation(
            title = "Dossier One",
            claim = "Claim One",
            status = InvestigationStatus.QUESTION_CAPTURED,
            tags = listOf("one")
        )
        val d2 = notebookRepository.createInvestigation(
            title = "Dossier Two",
            claim = "Claim Two",
            status = InvestigationStatus.READY_TO_INVESTIGATE,
            tags = listOf("two")
        )

        notebookRepository.updateDossierTitle(d1.id, "Dossier One MODIFIED")
        notebookRepository.updateDossierClaimText(d1.id, "Claim One MODIFIED")

        val reloadedD2 = notebookRepository.getDossierById(d2.id)
        assertNotNull(reloadedD2)
        assertEquals("Dossier Two", reloadedD2?.title)
        assertEquals("Claim Two", reloadedD2?.originalClaimText)
        assertEquals(InvestigationStatus.READY_TO_INVESTIGATE, reloadedD2?.status)
        assertEquals(listOf("two"), reloadedD2?.tags)
    }

    // 6. Renaming tracks title change in history
    @Test
    fun testRenamingTracksTitleChangeInHistory() {
        val dossier = notebookRepository.createInvestigation(
            title = "Initial Title",
            claim = "Claim to examine",
            status = InvestigationStatus.QUESTION_CAPTURED,
            tags = emptyList()
        )

        notebookRepository.renameDossier(dossier.id, "Renamed Title")

        val reloaded = notebookRepository.getDossierById(dossier.id)
        assertNotNull(reloaded)
        assertEquals("Renamed Title", reloaded?.title)

        val titleHistory = reloaded?.revisionHistory?.find { it.fieldChanged.equals("title", ignoreCase = true) }
        assertNotNull("History entry for title must be recorded", titleHistory)
        assertEquals("Initial Title", titleHistory?.previousValue)
        assertEquals("Renamed Title", titleHistory?.newValue)
        assertEquals("PLAYER_RENAME", titleHistory?.changeOrigin)
    }

    // 7. Search by title, claim text, and tags
    @Test
    fun testSearchByTitleClaimAndTags() {
        notebookRepository.createInvestigation(
            title = "Jerusalem Council",
            claim = "Gentile believers and circumcision",
            status = InvestigationStatus.INVESTIGATION_IN_PROGRESS,
            tags = listOf("acts15", "history")
        )
        notebookRepository.createInvestigation(
            title = "Berean Examination",
            claim = "Searching the Scriptures daily",
            status = InvestigationStatus.ASSESSMENT_PROVISIONAL,
            tags = listOf("acts17", "methodology")
        )

        // Search by title match
        val titleMatch = notebookRepository.getFilteredAndSorted(searchQuery = "Jerusalem")
        assertEquals(1, titleMatch.size)
        assertEquals("Jerusalem Council", titleMatch.first().title)

        // Search by claim text match
        val claimMatch = notebookRepository.getFilteredAndSorted(searchQuery = "Scriptures daily")
        assertEquals(1, claimMatch.size)
        assertEquals("Berean Examination", claimMatch.first().title)

        // Search by tag match
        val tagMatch = notebookRepository.getFilteredAndSorted(searchQuery = "acts15")
        assertEquals(1, tagMatch.size)
        assertEquals("Jerusalem Council", tagMatch.first().title)
    }

    // 8. Filter by workflow status
    @Test
    fun testFilterByWorkflowStatus() {
        notebookRepository.createInvestigation(
            title = "D1", claim = "C1", status = InvestigationStatus.QUESTION_CAPTURED, tags = emptyList()
        )
        notebookRepository.createInvestigation(
            title = "D2", claim = "C2", status = InvestigationStatus.INVESTIGATION_IN_PROGRESS, tags = emptyList()
        )
        notebookRepository.createInvestigation(
            title = "D3", claim = "C3", status = InvestigationStatus.AWAITING_EVIDENCE, tags = emptyList()
        )
        notebookRepository.createInvestigation(
            title = "D4", claim = "C4", status = InvestigationStatus.ASSESSMENT_PROVISIONAL, tags = emptyList()
        )
        notebookRepository.createInvestigation(
            title = "D5", claim = "C5", status = InvestigationStatus.FURTHER_REVIEW_NEEDED, tags = emptyList()
        )

        val inProgressList = notebookRepository.getFilteredAndSorted(filter = NotebookFilter.IN_PROGRESS)
        assertEquals(1, inProgressList.size)
        assertEquals("D2", inProgressList.first().title)

        val awaitingList = notebookRepository.getFilteredAndSorted(filter = NotebookFilter.AWAITING_EVIDENCE)
        assertEquals(1, awaitingList.size)
        assertEquals("D3", awaitingList.first().title)

        val provisionalList = notebookRepository.getFilteredAndSorted(filter = NotebookFilter.PROVISIONAL)
        assertEquals(1, provisionalList.size)
        assertEquals("D4", provisionalList.first().title)

        val reviewList = notebookRepository.getFilteredAndSorted(filter = NotebookFilter.FURTHER_REVIEW)
        assertEquals(1, reviewList.size)
        assertEquals("D5", reviewList.first().title)
    }

    // 9. Sort by modification date and title
    @Test
    fun testSortByDateAndTitle() {
        val dAlpha = notebookRepository.createInvestigation(
            title = "Alpha Investigation", claim = "C1", status = InvestigationStatus.QUESTION_CAPTURED, tags = emptyList()
        )
        val dBeta = notebookRepository.createInvestigation(
            title = "Beta Investigation", claim = "C2", status = InvestigationStatus.QUESTION_CAPTURED, tags = emptyList()
        )
        val dGamma = notebookRepository.createInvestigation(
            title = "Gamma Investigation", claim = "C3", status = InvestigationStatus.QUESTION_CAPTURED, tags = emptyList()
        )

        val sortAZ = notebookRepository.getFilteredAndSorted(sort = NotebookSort.TITLE_AZ)
        assertEquals("Alpha Investigation", sortAZ[0].title)
        assertEquals("Beta Investigation", sortAZ[1].title)
        assertEquals("Gamma Investigation", sortAZ[2].title)

        val sortZA = notebookRepository.getFilteredAndSorted(sort = NotebookSort.TITLE_ZA)
        assertEquals("Gamma Investigation", sortZA[0].title)
        assertEquals("Beta Investigation", sortZA[1].title)
        assertEquals("Alpha Investigation", sortZA[2].title)
    }

    // 10. Provenance classification preservation
    @Test
    fun testProvenanceClassificationPreservation() {
        val draft = TransferTestDraft(
            claimInput = "Testing provenance preservation",
            conclusionCategory = "Requires Nuance",
            evidenceInput = "Acts 17:11"
        )
        val dossier = handoffService.prepareDossierFromTransferDraft(
            draft = draft,
            levelNumber = 12,
            feedback = null
        )

        assertEquals("Original claim must have PLAYER_INPUT provenance",
            DossierProvenanceType.PLAYER_INPUT, dossier.provisionalConclusion?.provenance)
        assertTrue("Evidence entries must have PLAYER_INPUT provenance",
            dossier.evidenceToExamine.all { it.provenance == DossierProvenanceType.PLAYER_INPUT })
        assertTrue("Evidence must remain unverified",
            dossier.evidenceToExamine.all { !it.isVerified })
    }

    // 11. Provisional conclusion preservation (isProvisional = true)
    @Test
    fun testProvisionalConclusionPreservation() {
        val dossier = notebookRepository.createInvestigation(
            title = "Provisional Test",
            claim = "Does prayer change circumstances?",
            status = InvestigationStatus.ASSESSMENT_PROVISIONAL,
            tags = emptyList()
        )

        val withConclusion = notebookRepository.updateDossierProvisionalConclusion(
            dossier.id,
            "Requires Nuance: Prayer is relational communion rather than transactional coercion."
        )

        assertNotNull(withConclusion?.provisionalConclusion)
        assertTrue("Provisional conclusion must have isProvisional = true",
            withConclusion?.provisionalConclusion?.isProvisional == true)
        assertTrue("Verdict text must preserve provisional nuance",
            withConclusion?.provisionalConclusion?.verdictText?.contains("Requires Nuance") == true)
    }

    // 12. Preserving missing optional fields without fabrication
    @Test
    fun testPreservingMissingOptionalFieldsWithoutFabrication() {
        val minimalDossier = notebookRepository.createInvestigation(
            title = "Minimal Dossier",
            claim = "Minimal claim text",
            status = InvestigationStatus.QUESTION_CAPTURED,
            tags = emptyList()
        )

        assertTrue(minimalDossier.keyTermsToDefine.isEmpty())
        assertTrue(minimalDossier.evidenceToExamine.isEmpty())
        assertTrue(minimalDossier.contextualQuestions.isEmpty())
        assertTrue(minimalDossier.identifiedAssumptions.isEmpty())
        assertNull(minimalDossier.strongestSupportingArgument)
        assertNull(minimalDossier.strongestCounterargument)
        assertTrue(minimalDossier.unresolvedQuestions.isEmpty())
    }

    // 13. JSON export/import round-tripping
    @Test
    fun testJsonExportImportRoundTripping() {
        val original = notebookRepository.createInvestigation(
            title = "Roundtrip Dossier",
            claim = "Testing export and import fidelity",
            status = InvestigationStatus.AWAITING_EVIDENCE,
            tags = listOf("export", "import")
        )
        notebookRepository.updateDossierUserNotes(original.id, "Important scholar note")

        val json = notebookRepository.exportDossierJson(original.id)
        assertNotNull("JSON export must produce valid string", json)

        val imported = handoffService.importFromJson(json!!)
        assertNotNull("Imported dossier must parse correctly", imported)
        assertEquals(original.id, imported?.id)
        assertEquals(original.title, imported?.title)
        assertEquals(original.originalClaimText, imported?.originalClaimText)
        assertEquals(original.status, imported?.status)
        assertEquals(original.tags, imported?.tags)
        assertEquals("Important scholar note", imported?.userNotes)
    }

    // 14. Malformed JSON handling without crashing
    @Test
    fun testMalformedJsonHandlingWithoutCrashing() {
        val malformedJson = "{ invalid json content: 1234, missing braces"
        val result = handoffService.importFromJson(malformedJson)
        assertNull("Malformed JSON must safely return null without throwing unhandled exception", result)
    }

    // 15. Incompatible schema version rejection
    @Test
    fun testIncompatibleSchemaVersionRejection() {
        val incompatibleJson = """
            {
                "schemaVersion": "2.0.0",
                "id": "${UUID.randomUUID()}",
                "originalClaimText": "Future claim structure",
                "title": "Future Dossier"
            }
        """.trimIndent()

        val result = handoffService.importFromJson(incompatibleJson)
        assertNull("Schema version 2.0.0 must be rejected by 1.x importer", result)
    }

    // 16. Duplicate-ID import handling (New Copy vs Reject)
    @Test
    fun testDuplicateIdImportHandling() {
        val existing = notebookRepository.createInvestigation(
            title = "Existing Investigation",
            claim = "Existing claim",
            status = InvestigationStatus.QUESTION_CAPTURED,
            tags = listOf("dup")
        )

        val json = notebookRepository.exportDossierJson(existing.id)!!

        // Mode: REJECT_DUPLICATE -> throws or returns null
        var rejected = false
        try {
            val res = notebookRepository.importDossierJson(json, DuplicateResolutionMode.REJECT_DUPLICATE)
            if (res == null) rejected = true
        } catch (e: Exception) {
            rejected = true
        }
        assertTrue("Importing duplicate ID with REJECT_DUPLICATE must fail or be rejected", rejected)

        // Mode: NEW_COPY -> succeeds with new UUID
        val newCopy = notebookRepository.importDossierJson(json, DuplicateResolutionMode.NEW_COPY)
        assertNotNull("Importing duplicate ID with NEW_COPY must succeed", newCopy)
        assertNotEquals("New copy must have fresh ID", existing.id, newCopy?.id)
        assertTrue("New copy title should reflect imported copy", newCopy?.title?.contains("Existing Investigation") == true)
    }

    // 17. Exporting only selected dossier
    @Test
    fun testExportingOnlySelectedDossier() {
        val d1 = notebookRepository.createInvestigation(
            title = "Secret Dossier 1", claim = "Claim 1", status = InvestigationStatus.QUESTION_CAPTURED, tags = emptyList()
        )
        val d2 = notebookRepository.createInvestigation(
            title = "Secret Dossier 2", claim = "Claim 2", status = InvestigationStatus.QUESTION_CAPTURED, tags = emptyList()
        )

        val d1ExportJson = notebookRepository.exportDossierJson(d1.id)!!
        val d1ExportText = notebookRepository.exportDossierText(d1.id)!!

        assertTrue("D1 export must contain D1 claim", d1ExportJson.contains("Claim 1"))
        assertFalse("D1 export must NOT contain D2 title or claim", d1ExportJson.contains("Secret Dossier 2"))
        assertFalse("D1 export text must NOT contain D2 claim", d1ExportText.contains("Claim 2"))
    }

    // 18. Deleting selected dossier
    @Test
    fun testDeletingSelectedDossier() {
        val d1 = notebookRepository.createInvestigation(
            title = "Dossier to delete", claim = "Delete claim", status = InvestigationStatus.QUESTION_CAPTURED, tags = emptyList()
        )
        val d2 = notebookRepository.createInvestigation(
            title = "Dossier to keep", claim = "Keep claim", status = InvestigationStatus.QUESTION_CAPTURED, tags = emptyList()
        )

        assertNotNull(notebookRepository.deleteDossier(d1.id))

        assertNull("Deleted dossier must no longer be found", notebookRepository.getDossierById(d1.id))
        assertNotNull("Unrelated dossier must remain intact", notebookRepository.getDossierById(d2.id))
        assertEquals(1, notebookRepository.getAllSummaries().size)
    }

    // 19. Undo delete behavior
    @Test
    fun testUndoDeleteBehavior() {
        val dossier = notebookRepository.createInvestigation(
            title = "Restore Me", claim = "Undo delete claim", status = InvestigationStatus.QUESTION_CAPTURED, tags = listOf("undo")
        )

        notebookRepository.deleteDossier(dossier.id)
        assertNull(notebookRepository.getDossierById(dossier.id))
        assertTrue(notebookRepository.hasDeletedDossierToRestore())

        val restored = notebookRepository.undoLastDelete()
        assertNotNull("Undo last delete must restore dossier", restored)
        assertEquals(dossier.id, restored?.id)
        assertEquals("Restore Me", restored?.title)
        assertNotNull(notebookRepository.getDossierById(dossier.id))
    }

    // 20. Preserving campaign progression and XP across notebook operations
    @Test
    fun testPreservingCampaignProgressionAndXpAcrossNotebookOperations() {
        val initialProgress = gameRepository.playerProgress.value
        val initialXp = initialProgress.totalDiscernmentXP
        val initialLevel = initialProgress.highestUnlockedLevel

        // Perform notebook operations
        val d = notebookRepository.createInvestigation(
            title = "XP Isolation Test", claim = "Testing XP", status = InvestigationStatus.QUESTION_CAPTURED, tags = emptyList()
        )
        notebookRepository.updateDossierTitle(d.id, "New Title")
        notebookRepository.deleteDossier(d.id)
        notebookRepository.undoLastDelete()

        val finalProgress = gameRepository.playerProgress.value
        assertEquals("XP must remain identical across notebook actions", initialXp, finalProgress.totalDiscernmentXP)
        assertEquals("Level progression must remain identical", initialLevel, finalProgress.highestUnlockedLevel)
    }

    // 21. Preserving Level 12 transfer drafts
    @Test
    fun testPreservingLevel12TransferDrafts() {
        val testDraft = TransferTestDraft(
            claimInput = "God will always make genuine believers prosperous.",
            selectedKeyTerms = setOf("prosperity", "genuine believers"),
            customTermInput = "",
            evidenceInput = "Phil 4:19 cited without context",
            contextInput = "Written from prison in Philippi",
            assumptionsInput = "Assumes prosperity equals wealth",
            steelmanInput = "Desire to celebrate God's generous provision",
            countercaseInput = "Apostles suffered severe poverty and persecution",
            conclusionCategory = "Requires Nuance",
            nextStepInput = "Check 2 Corinthians 11:23-28"
        )

        gameRepository.saveTransferTestDraft(testDraft)

        val retrievedDraft = gameRepository.loadTransferTestDraft()
        assertEquals(testDraft.claimInput, retrievedDraft.claimInput)

        // Save transfer draft to notebook
        val dossier = notebookRepository.saveTransferDraftAsDossier(
            draft = retrievedDraft,
            levelNumber = 12,
            feedback = null,
            title = "Level 12 Prosperity Claim Investigation"
        )

        assertNotNull(dossier)
        assertEquals("Level 12 Prosperity Claim Investigation", dossier.title)
        assertEquals(testDraft.claimInput, dossier.originalClaimText)
        assertEquals(12, dossier.sourceLevelNumber)
    }

    // 22. Audit trail / history preserved across save/reload
    @Test
    fun testAuditTrailPreservedAcrossSaveReload() {
        val dossier = notebookRepository.createInvestigation(
            title = "Audit Dossier",
            claim = "Audit claim",
            status = InvestigationStatus.QUESTION_CAPTURED,
            tags = emptyList()
        )

        notebookRepository.updateDossierTitle(dossier.id, "Audit Dossier Phase 2")
        notebookRepository.updateDossierStatus(dossier.id, InvestigationStatus.INVESTIGATION_IN_PROGRESS)

        // Re-open in fresh repository
        val freshRepo = BereanNotebookRepository(context, handoffService)
        val loaded = freshRepo.getDossierById(dossier.id)

        assertNotNull(loaded)
        val history = loaded?.revisionHistory ?: emptyList()
        assertTrue("History must record initial creation", history.any { it.fieldChanged.contains("CREATION", ignoreCase = true) })
        assertTrue("History must record title update", history.any { it.fieldChanged.contains("Title", ignoreCase = true) && it.newValue == "Audit Dossier Phase 2" })
        assertTrue("History must record status update", history.any { it.fieldChanged.contains("Status", ignoreCase = true) })
    }

    // 23. Personal notes distinct from verified evidence
    @Test
    fun testPersonalNotesDistinctFromVerifiedEvidence() {
        val dossier = notebookRepository.createInvestigation(
            title = "Notes vs Evidence",
            claim = "Distinction test",
            status = InvestigationStatus.AWAITING_EVIDENCE,
            tags = emptyList()
        )

        notebookRepository.updateDossierUserNotes(dossier.id, "My personal theological thoughts that are unverified.")

        val reloaded = notebookRepository.getDossierById(dossier.id)!!
        assertEquals("My personal theological thoughts that are unverified.", reloaded.userNotes)

        // Export human-readable text
        val textExport = notebookRepository.exportDossierText(reloaded.id)!!
        assertTrue("Export must clearly label personal notes as unverified",
            textExport.contains("Personal Notes [Player Input - Unverified]"))

        // Evidence citations default to unverified
        reloaded.evidenceToExamine.forEach { citation ->
            assertFalse("Evidence citations must default to isVerified = false", citation.isVerified)
        }
    }

    // 24. Regression coverage for Level 1–12 game loops
    @Test
    fun testRegressionCoverageForGameLoops() {
        // Verify all 12 campaign levels exist
        val levels = CampaignDataProvider.campaignLevels
        assertEquals("Campaign One must retain exactly 12 levels", 12, levels.size)

        for (i in 1..12) {
            val level = levels.find { it.levelNumber == i }
            assertNotNull("Level $i must be defined in CampaignDataProvider", level)
            assertTrue("Level $i title must not be blank", level?.title?.isNotBlank() == true)
            assertTrue("Level $i passage must not be blank", level?.claimToExamine?.isNotBlank() == true)
        }

        // Verify scoring engine functions without interference
        val initialProg = gameRepository.playerProgress.value
        assertEquals(1, initialProg.highestUnlockedLevel)
        assertEquals(0, initialProg.totalDiscernmentXP)
    }
}
