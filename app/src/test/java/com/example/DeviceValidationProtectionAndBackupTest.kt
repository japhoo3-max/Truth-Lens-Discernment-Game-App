package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.*
import com.example.core.model.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Phase 13: Device Validation, Data Protection & Release Readiness Test Suite
 *
 * Verifies all 20 required scenarios:
 * 1. Complete Notebook backup (.truthlensbackup creation & atomic write)
 * 2. Backup manifest generation & privacy guarantees
 * 3. SHA-256 checksum validation & tamper detection
 * 4. Successful restore into an empty Notebook
 * 5. Merge restoration (SKIP_EXISTING and IMPORT_AS_NEW_COPY)
 * 6. Replacement restoration (REPLACE_ALL)
 * 7. Duplicate dossier detection during pre-restore inspection
 * 8. Legacy dossier compatibility inside backup archives & SharedPreferences migration
 * 9. Phase 11 hermeneutical framework & multi-tradition data preservation
 * 10. Phase 12 tag preservation across backup/restore
 * 11. Cross-investigation knowledge-link preservation & connected-only Knowledge Graph filtering
 * 12. Malformed backup & malformed JSON import error handling
 * 13. Truncated archive detection & non-destructive rejection
 * 14. Interrupted restore rollback & startup crash recovery (.tmp/.bak cleanup)
 * 15. Large archive validation & measured timings across 10, 100, 500, and 1,000 dossiers
 * 16. Campaign progression isolation during backup/restore
 * 17. XP & skill progression isolation during backup/restore
 * 18. Research document Markdown & multi-page PDF export regression after restore
 * 19. FileProvider, OS backup/data-extraction rules & Manifest zero-network permission verification
 * 20. Offline password-protected AES-256-GCM encrypted backup roundtrip & wrong-password rejection
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DeviceValidationProtectionAndBackupTest {

    private lateinit var context: Context
    private lateinit var handoffService: InvestigationHandoffService
    private lateinit var gameRepository: TruthLensRepository
    private lateinit var notebookRepository: BereanNotebookRepository
    private lateinit var exportService: ResearchDocumentExportService
    private lateinit var tempBackupDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        cleanStorageDirs()

        val prefs = context.getSharedPreferences("truth_lens_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        handoffService = InvestigationHandoffServiceImpl()
        gameRepository = TruthLensRepository(context)
        notebookRepository = BereanNotebookRepository(context, handoffService, gameRepository)
        exportService = ResearchDocumentExportService(handoffService)
        tempBackupDir = File(context.cacheDir, "test_backups").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }
    }

    private fun cleanStorageDirs() {
        listOf("berean_notebook_dossiers", "backup_staging", "backup_rollback", "research_exports", "backups").forEach { dirName ->
            val dir = File(context.filesDir, dirName)
            if (dir.exists()) dir.deleteRecursively()
        }
    }

    private fun buildRichDossier(
        id: String = UUID.randomUUID().toString(),
        title: String = "Romans 7 Regenerate Perspective",
        claim: String = "Paul speaks from a regenerate believer's perspective in Romans 7:14-25.",
        tags: List<String> = listOf("ROMANS", "HERMENEUTICS", "SANCTIFICATION"),
        linkedTargetId: String? = null,
        linkedTargetTitle: String? = null
    ): InvestigationDossier {
        val base = InvestigationDossier(
            id = id,
            title = title,
            originalClaimText = claim,
            workingClaimText = "Refined claim: $claim",
            status = InvestigationStatus.ASSESSMENT_PROVISIONAL,
            tags = tags,
            userNotes = "Examine present-tense shifts from v. 7-13 to v. 14-25.",
            richSubclaims = listOf(
                DecomposedSubclaimItem(
                    wording = "Inner delight in God's law reflects spiritual renewal.",
                    classification = SubclaimClassification.INTERPRETIVE,
                    whyItMatters = "Distinguishes covenantal delight from hostility (Rom 8:7)."
                )
            ),
            richDefinedTerms = listOf(
                DefinedTermItem(
                    term = "Sarx (Flesh)",
                    proposedMeaning = "Remaining indwelling sin principle",
                    alternativeMeanings = listOf("Mortal physical frame", "Adamic pre-conversion realm")
                )
            ),
            evidenceLedger = listOf(
                EvidenceLedgerItem(
                    description = "NA28 Greek verb tense transition from aorist (7:7-13) to present (7:14-25).",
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
                    immediateLiteraryContext = "Bridges death to law (7:1-6) and Spirit life (8:1-11).",
                    widerBookContext = "Justification and sanctification argument.",
                    historicalCulturalContext = "First-century house churches in Rome."
                )
            ),
            hermeneuticalFrameworks = listOf(
                HermeneuticalFrameworkItem(
                    frameworkType = HermeneuticalFrameworkType.GRAMMATICAL_HISTORICAL,
                    methodDescription = "Syntactic and discourse-tense analysis in Koine Greek.",
                    interpretiveQuestion = "Does first-person present tense indicate rhetorical solidarity or autobiography?",
                    historicalDevelopmentSource = "Reformation & Patristic commentaries",
                    isHistoricalAttributionVerified = false
                )
            ),
            interpretiveOperations = listOf(
                InterpretiveOperationRecord(
                    operation = InterpretiveOperationType.GRAMMAR_AND_SYNTAX,
                    userQuestionAnswered = "Role of dramatic present vs past aorist",
                    userEvidenceRequired = "Morphological comparison across Rom 7"
                )
            ),
            interpretationComparisons = listOf(
                InterpretationComparisonRecord(
                    title = "Augustinian / Reformed Regenerate Reading",
                    centralInterpretation = "Paul describes the ongoing conflict of the believer.",
                    historicalAttribution = HistoricalTraditionAttribution(
                        traditionCategory = HistoricalTraditionCategory.EARLY_CHRISTIAN_PATRISTIC,
                        attributedInterpreterOrCommunity = "Later Augustine (Retractationes)",
                        sourceExaminationStatus = SourceAccessMethod.PRIMARY_SOURCE_EXAMINED,
                        isAttributionDisputed = false
                    ),
                    explanatoryScope = "Accounts for v. 22 delight in God's law.",
                    explanatoryLimitations = "Must explain v. 14 'sold under sin' language.",
                    fairSummarySteelman = "Only a regenerate mind genuinely delights in God's law.",
                    strongestObjectionToAddress = "Contrast with Romans 6:6 freedom from slavery to sin."
                )
            ),
            canonicalSynthesis = CanonicalSynthesisWorkspace(
                passageWording = "Romans 7:14-25",
                theologicalSynthesis = "Already-not-yet tension of sanctification prior to bodily redemption.",
                intertextualConnections = listOf(
                    IntertextualConnection(
                        sourcePassage = "Romans 7:22",
                        targetPassage = "Psalm 1:2",
                        connectionType = IntertextualConnectionType.DIRECT_ALLUSION,
                        relationshipExplanation = "Shared motif of delighting in Torah.",
                        isLiteraryDependenceDemonstrated = false
                    )
                )
            ),
            visualArgumentTree = VisualArgumentTree(
                treeTitle = "Regenerate Tension Argument Tree",
                nodes = listOf(
                    ArgumentTreeNode(
                        title = "Main Thesis",
                        nodeType = ArgumentNodeType.MAIN_CONCLUSION,
                        text = claim
                    )
                )
            ),
            comparativeAssessment = ComparativeAssessmentDetails(
                selectedStatement = ComparativeAssessmentStatement.BOTH_REMAIN_PLAUSIBLE,
                principalReason = "Both readings capture strong textual tensions in Rom 7-8.",
                strongestUnresolvedObjection = "Meaning of 'sold under sin' in v. 14.",
                whatCouldChangeComparison = "Closer lexical parallels to rhetorical prosopopoeia in Greco-Roman diatribe."
            ),
            crossInvestigationLinks = if (linkedTargetId != null) {
                listOf(
                    InvestigationKnowledgeLink(
                        targetDossierId = linkedTargetId,
                        targetDossierTitle = linkedTargetTitle ?: "Linked Study",
                        relationshipType = InvestigationLinkType.SAME_BIBLICAL_PASSAGE,
                        explanation = "Both studies examine Romans 7-8 sanctification."
                    )
                )
            } else emptyList(),
            provisionalConclusion = DossierProvisionalConclusion(
                verdictText = "Provisional leaning toward regenerate reading with open exegetical questions."
            )
        )
        return notebookRepository.saveDossier(base, changeSummary = "Seeded rich dossier", origin = "TEST_SEED")
    }

    // 1. Complete Notebook backup (.truthlensbackup creation)
    @Test
    fun test01_completeNotebookBackupCreation() {
        val d1 = notebookRepository.createNewInvestigation("Study One", "Claim Alpha", tags = listOf("ALPHA"))
        val d2 = notebookRepository.createNewInvestigation("Study Two", "Claim Beta", tags = listOf("BETA"))

        val backupFile = File(tempBackupDir, "complete_notebook$TRUTH_LENS_BACKUP_EXTENSION")
        val manifest = notebookRepository.createBackup(backupFile, appVersionName = "1.13", appVersionCode = 13)

        assertTrue("Backup file should exist", backupFile.exists())
        assertTrue("Backup file should be non-empty", backupFile.length() > 100L)
        assertEquals(2, manifest.dossierCount)
        assertFalse("Temp .tmp file must not linger", File(tempBackupDir, "${backupFile.name}.tmp").exists())

        ZipFile(backupFile).use { zip ->
            assertNotNull(zip.getEntry("manifest.json"))
            assertNotNull(zip.getEntry("dossiers/${d1.id}.json"))
            assertNotNull(zip.getEntry("dossiers/${d2.id}.json"))
        }
    }

    // 2. Backup manifest generation & privacy guarantee
    @Test
    fun test02_backupManifestGenerationAndPrivacy() {
        val sensitiveClaim = "Confidential private prayer journal proposition #98765"
        notebookRepository.createNewInvestigation("Private Study", sensitiveClaim, tags = listOf("TAG1", "TAG2"))

        val backupFile = File(tempBackupDir, "manifest_check$TRUTH_LENS_BACKUP_EXTENSION")
        val manifest = notebookRepository.createBackup(backupFile, appVersionName = "1.13.0", appVersionCode = 130)

        assertEquals(CURRENT_BACKUP_SCHEMA_VERSION, manifest.backupSchemaVersion)
        assertEquals("1.13.0", manifest.appVersionName)
        assertEquals(130, manifest.appVersionCode)
        assertEquals(1, manifest.dossierCount)
        assertEquals(2, manifest.uniqueTagCount)
        assertTrue(manifest.archiveSha256.length == 64)
        assertTrue(manifest.epistemicIntegrityNotice.contains("does NOT authenticate", ignoreCase = true))

        ZipFile(backupFile).use { zip ->
            val manifestJson = zip.getInputStream(zip.getEntry("manifest.json")).bufferedReader().readText()
            assertFalse("Manifest must NOT leak user claim text", manifestJson.contains("Confidential private prayer"))
            val parsed = JSONObject(manifestJson)
            assertEquals("1.0.0", parsed.getString("backupSchemaVersion"))
            assertEquals(1, parsed.getInt("dossierCount"))
        }
    }

    // 3. Checksum validation & tamper detection
    @Test
    fun test03_checksumValidationDetectsTampering() {
        val dossier = notebookRepository.createNewInvestigation("Integrity Study", "Original unmodified claim")
        val validArchive = File(tempBackupDir, "intact$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(validArchive)

        val okResult = notebookRepository.inspectBackupFile(validArchive)
        assertTrue(okResult is BackupInspectionResult.Valid)

        // Rebuild archive with one modified byte in dossier JSON without updating manifest SHA-256
        val tamperedArchive = File(tempBackupDir, "tampered$TRUTH_LENS_BACKUP_EXTENSION")
        ZipFile(validArchive).use { srcZip ->
            ZipOutputStream(tamperedArchive.outputStream()).use { zos ->
                val entries = srcZip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val bytes = srcZip.getInputStream(entry).readBytes()
                    zos.putNextEntry(ZipEntry(entry.name))
                    if (entry.name == "dossiers/${dossier.id}.json") {
                        val modified = String(bytes, Charsets.UTF_8).replace("Original unmodified claim", "Tampered claim text")
                        zos.write(modified.toByteArray(Charsets.UTF_8))
                    } else {
                        zos.write(bytes)
                    }
                    zos.closeEntry()
                }
            }
        }

        val tamperedResult = notebookRepository.inspectBackupFile(tamperedArchive)
        assertTrue("Tampered archive must fail verification", tamperedResult is BackupInspectionResult.Invalid)
        assertEquals(BackupErrorCode.CHECKSUM_MISMATCH, (tamperedResult as BackupInspectionResult.Invalid).errorCode)
    }

    // 4. Successful restore into an empty Notebook
    @Test
    fun test04_restoreIntoEmptyNotebookPreservesContent() {
        val original = buildRichDossier()
        val backupFile = File(tempBackupDir, "empty_restore$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(backupFile)

        // Wipe notebook & legacy prefs cleanly to simulate fresh install
        cleanStorageDirs()
        context.getSharedPreferences("truth_lens_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        val freshGameRepo = TruthLensRepository(context)
        val freshRepo = BereanNotebookRepository(context, handoffService, freshGameRepo)
        assertTrue(freshRepo.getAllSummaries().isEmpty())

        val inspection = freshRepo.inspectBackupFile(backupFile) as BackupInspectionResult.Valid
        val restoreResult = freshRepo.restoreFromBackup(inspection, RestoreMode.MERGE_KEEP_EXISTING)
        assertTrue(restoreResult is BackupRestoreResult.Success)
        assertEquals(1, (restoreResult as BackupRestoreResult.Success).restoredCount)

        val restored = freshRepo.getDossier(original.id)
        assertNotNull(restored)
        assertEquals(original.effectiveTitle, restored!!.effectiveTitle)
        assertEquals(original.originalClaimText, restored.originalClaimText)
        assertEquals(original.workingClaimText, restored.workingClaimText)
        assertEquals(original.userNotes, restored.userNotes)
        assertEquals(1, restored.effectiveEvidenceLedger.size)
        assertEquals(1, restored.scriptureContexts.size)
    }

    // 5. Merge restoration (both SKIP_EXISTING and IMPORT_AS_NEW_COPY)
    @Test
    fun test05_mergeRestorationSkipAndNewCopyStrategies() {
        val shared = notebookRepository.createNewInvestigation("Original Local Title", "Shared claim")
        val onlyInBackup = notebookRepository.createNewInvestigation("Backup Only Study", "Claim B")
        val backupFile = File(tempBackupDir, "merge_test$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(backupFile)

        // Mutate shared locally and delete backup-only study locally
        notebookRepository.renameDossier(shared.id, "Locally Edited Title")
        notebookRepository.deleteDossier(onlyInBackup.id)

        // Strategy A: SKIP_EXISTING protects locally edited version and adds missing one
        val inspA = notebookRepository.inspectBackupFile(backupFile) as BackupInspectionResult.Valid
        val resA = notebookRepository.restoreFromBackup(
            validated = inspA,
            mode = RestoreMode.MERGE_KEEP_EXISTING,
            duplicateStrategy = MergeDuplicateStrategy.SKIP_EXISTING
        ) as BackupRestoreResult.Success
        assertEquals(1, resA.restoredCount)
        assertEquals(1, resA.skippedDuplicatesCount)
        assertEquals("Locally Edited Title", notebookRepository.getDossier(shared.id)!!.effectiveTitle)
        assertNotNull(notebookRepository.getDossier(onlyInBackup.id))

        // Strategy B: IMPORT_AS_NEW_COPY preserves local AND creates distinct copy
        val inspB = notebookRepository.inspectBackupFile(backupFile) as BackupInspectionResult.Valid
        val resB = notebookRepository.restoreFromBackup(
            validated = inspB,
            mode = RestoreMode.MERGE_KEEP_EXISTING,
            duplicateStrategy = MergeDuplicateStrategy.IMPORT_AS_NEW_COPY
        ) as BackupRestoreResult.Success
        assertEquals(2, resB.mergedNewCopiesCount)
        assertEquals(4, notebookRepository.getAllSummaries().size)
        assertEquals("Locally Edited Title", notebookRepository.getDossier(shared.id)!!.effectiveTitle)
        assertTrue(notebookRepository.getAllSummaries().any { it.title.contains("(Backup Copy)") })
    }

    // 6. Replacement restoration (REPLACE_ALL)
    @Test
    fun test06_replacementRestorationWithValidatedBackup() {
        val kept = notebookRepository.createNewInvestigation("Archived Study", "Claim to keep")
        val backupFile = File(tempBackupDir, "replace_all$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(backupFile)

        val extra = notebookRepository.createNewInvestigation("Temporary Extra", "Claim to remove on replace")
        assertEquals(2, notebookRepository.getAllSummaries().size)

        val inspection = notebookRepository.inspectBackupFile(backupFile) as BackupInspectionResult.Valid
        val restoreResult = notebookRepository.restoreFromBackup(inspection, RestoreMode.REPLACE_ALL)
        assertTrue(restoreResult is BackupRestoreResult.Success)
        assertEquals(1, notebookRepository.getAllSummaries().size)
        assertNotNull(notebookRepository.getDossier(kept.id))
        assertNull(notebookRepository.getDossier(extra.id))
    }

    // 7. Duplicate dossier detection during pre-restore inspection
    @Test
    fun test07_duplicateDossierDetectionPreview() {
        val d1 = notebookRepository.createNewInvestigation("Study One", "Claim 1")
        val d2 = notebookRepository.createNewInvestigation("Study Two", "Claim 2")
        val backupFile = File(tempBackupDir, "dup_detect$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(backupFile)

        // Delete d2 locally and add a new local study d3
        notebookRepository.deleteDossier(d2.id)
        notebookRepository.createNewInvestigation("Local Only", "Claim 3")

        val inspection = notebookRepository.inspectBackupFile(backupFile) as BackupInspectionResult.Valid
        assertEquals(listOf(d1.id), inspection.duplicateIds)
        assertEquals(1, inspection.newDossierCount)
        assertEquals(2, inspection.manifest.dossierCount)
    }

    // 8. Legacy dossier compatibility inside backups & SharedPreferences migration
    @Test
    fun test08_legacyDossierCompatibilityInBackupAndMigration() {
        val legacyId = UUID.randomUUID().toString()
        val legacyJson = """
            {
              "id": "$legacyId",
              "schemaVersion": "1.0.0",
              "originalClaimText": "Legacy Phase 6 claim from Transfer Test",
              "createdAtEpochMs": 1700000000000,
              "lastModifiedEpochMs": 1700000005000
            }
        """.trimIndent()

        // Package valid checksummed backup containing minimal Phase 6 JSON
        val service = NotebookBackupService(handoffService)
        val entryName = "dossiers/$legacyId.json"
        val entryBytes = legacyJson.toByteArray(Charsets.UTF_8)
        val entrySha = service.computeSha256Hex(entryBytes)
        val archiveSha = service.computeSha256Hex("$entryName:$entrySha".toByteArray(Charsets.UTF_8))

        val manifestJson = JSONObject().apply {
            put("backupId", "legacy-backup-1")
            put("backupSchemaVersion", "1.0.0")
            put("dossierCount", 1)
            put("archiveSha256", archiveSha)
            put("entryChecksums", JSONObject().apply { put(entryName, entrySha) })
        }.toString()

        val legacyBackup = File(tempBackupDir, "legacy_compat$TRUTH_LENS_BACKUP_EXTENSION")
        ZipOutputStream(legacyBackup.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifestJson.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
            zos.putNextEntry(ZipEntry(entryName))
            zos.write(entryBytes)
            zos.closeEntry()
        }

        val inspection = notebookRepository.inspectBackupFile(legacyBackup)
        assertTrue(inspection is BackupInspectionResult.Valid)
        val restoreRes = notebookRepository.restoreFromBackup(
            inspection as BackupInspectionResult.Valid,
            RestoreMode.MERGE_KEEP_EXISTING
        )
        assertTrue(restoreRes is BackupRestoreResult.Success)
        assertEquals("Legacy Phase 6 claim from Transfer Test", notebookRepository.getDossier(legacyId)?.originalClaimText)

        // Also test legacy SharedPreferences single-dossier migration
        cleanStorageDirs()
        val legacyId2 = UUID.randomUUID().toString()
        gameRepository.saveLatestDossierJson(
            """{"id":"$legacyId2","schemaVersion":"1.0.0","originalClaimText":"Migrated Prefs Claim","createdAtEpochMs":1700000000000,"lastModifiedEpochMs":1700000000000}"""
        )
        val migratedRepo = BereanNotebookRepository(context, handoffService, gameRepository)
        assertNotNull(migratedRepo.getDossier(legacyId2))
    }

    // 9. Phase 11 hermeneutical framework & multi-tradition preservation
    @Test
    fun test09_phase11DataPreservationAcrossBackupAndRestore() {
        val original = buildRichDossier()
        val backupFile = File(tempBackupDir, "phase11_roundtrip$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(backupFile)

        cleanStorageDirs()
        val restoredRepo = BereanNotebookRepository(context, handoffService, gameRepository)
        val inspection = restoredRepo.inspectBackupFile(backupFile) as BackupInspectionResult.Valid
        restoredRepo.restoreFromBackup(inspection, RestoreMode.REPLACE_ALL)

        val restored = restoredRepo.getDossier(original.id)!!
        assertEquals(1, restored.hermeneuticalFrameworks.size)
        assertEquals(HermeneuticalFrameworkType.GRAMMATICAL_HISTORICAL, restored.hermeneuticalFrameworks.first().frameworkType)
        assertEquals(1, restored.interpretiveOperations.size)
        assertEquals(1, restored.interpretationComparisons.size)
        assertEquals("Augustinian / Reformed Regenerate Reading", restored.interpretationComparisons.first().title)
        assertNotNull(restored.canonicalSynthesis)
        assertEquals(1, restored.canonicalSynthesis!!.intertextualConnections.size)
        assertNotNull(restored.visualArgumentTree)
        assertEquals(ComparativeAssessmentStatement.BOTH_REMAIN_PLAUSIBLE, restored.comparativeAssessment?.selectedStatement)
    }

    // 10. Phase 12 tag preservation across backup/restore
    @Test
    fun test10_phase12TagPreservationAcrossBackupAndRestore() {
        val d = buildRichDossier(tags = listOf("ECCLESIOLOGY", "JUSTIFICATION", "COVENANT"))
        val backupFile = File(tempBackupDir, "tags_roundtrip$TRUTH_LENS_BACKUP_EXTENSION")
        val manifest = notebookRepository.createBackup(backupFile)
        assertEquals(3, manifest.uniqueTagCount)

        cleanStorageDirs()
        val restoredRepo = BereanNotebookRepository(context, handoffService, gameRepository)
        val inspection = restoredRepo.inspectBackupFile(backupFile) as BackupInspectionResult.Valid
        restoredRepo.restoreFromBackup(inspection, RestoreMode.REPLACE_ALL)

        val restored = restoredRepo.getDossier(d.id)!!
        assertEquals(listOf("ECCLESIOLOGY", "JUSTIFICATION", "COVENANT"), restored.tags)
        assertEquals(1, restoredRepo.searchAndFilter(selectedTag = "COVENANT").size)
    }

    // 11. Cross-investigation knowledge-link preservation & connected-only graph filtering
    @Test
    fun test11_knowledgeLinkPreservationAndConnectedOnlyGraph() {
        val target = notebookRepository.createNewInvestigation("Romans 8 Spirit Study", "Life in the Spirit")
        val linked = buildRichDossier(linkedTargetId = target.id, linkedTargetTitle = target.effectiveTitle)
        val isolated = notebookRepository.createNewInvestigation("Unlinked Genesis Study", "Isolated study")

        val backupFile = File(tempBackupDir, "links_roundtrip$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(backupFile)

        cleanStorageDirs()
        val restoredRepo = BereanNotebookRepository(context, handoffService, gameRepository)
        val inspection = restoredRepo.inspectBackupFile(backupFile) as BackupInspectionResult.Valid
        restoredRepo.restoreFromBackup(inspection, RestoreMode.REPLACE_ALL)

        val fullGraph = restoredRepo.buildKnowledgeGraph(connectedOnly = false)
        assertEquals(3, fullGraph.nodes.size)
        assertEquals(1, fullGraph.edges.size)

        val connectedGraph = restoredRepo.buildKnowledgeGraph(connectedOnly = true)
        assertEquals(2, connectedGraph.nodes.size)
        assertFalse(connectedGraph.nodes.any { it.id == isolated.id })
        assertTrue(connectedGraph.nodes.any { it.id == linked.id })
        assertTrue(connectedGraph.nodes.any { it.id == target.id })
    }

    // 12. Malformed backup & malformed JSON import error handling
    @Test
    fun test12_malformedBackupAndImportErrorHandling() {
        val existing = notebookRepository.createNewInvestigation("Safe Study", "Must stay intact")

        // A. Random non-ZIP file
        val nonZip = File(tempBackupDir, "not_a_zip$TRUTH_LENS_BACKUP_EXTENSION").apply {
            writeText("THIS IS NOT A ZIP ARCHIVE")
        }
        val resNonZip = notebookRepository.inspectBackupFile(nonZip) as BackupInspectionResult.Invalid
        assertEquals(BackupErrorCode.MALFORMED_ARCHIVE, resNonZip.errorCode)

        // B. ZIP missing manifest.json
        val missingManifest = File(tempBackupDir, "no_manifest$TRUTH_LENS_BACKUP_EXTENSION")
        ZipOutputStream(missingManifest.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("dossiers/abc.json"))
            zos.write("{}".toByteArray())
            zos.closeEntry()
        }
        val resMissingManifest = notebookRepository.inspectBackupFile(missingManifest) as BackupInspectionResult.Invalid
        assertEquals(BackupErrorCode.MISSING_MANIFEST, resMissingManifest.errorCode)

        // C. Unsupported backup schema version 2.0.0
        val unsupportedSchema = File(tempBackupDir, "v2$TRUTH_LENS_BACKUP_EXTENSION")
        ZipOutputStream(unsupportedSchema.outputStream()).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write("""{"backupId":"b1","backupSchemaVersion":"2.0.0","dossierCount":0,"archiveSha256":"abc","entryChecksums":{}}""".toByteArray())
            zos.closeEntry()
        }
        val resSchema = notebookRepository.inspectBackupFile(unsupportedSchema) as BackupInspectionResult.Invalid
        assertEquals(BackupErrorCode.UNSUPPORTED_SCHEMA, resSchema.errorCode)

        // D. Single JSON import detailed errors
        assertTrue(notebookRepository.importDossierFromJson("") is DossierImportResult.Error)
        assertTrue(notebookRepository.importDossierFromJson("{bad json") is DossierImportResult.Error)
        assertTrue(notebookRepository.importDossierFromJson("""{"id":"x","schemaVersion":"9.0.0","originalClaimText":"ok"}""") is DossierImportResult.Error)
        assertTrue(notebookRepository.importDossierFromJson("""{"id":"x","schemaVersion":"1.0.0","originalClaimText":"   "}""") is DossierImportResult.Error)

        assertEquals(1, notebookRepository.getAllSummaries().size)
        assertNotNull(notebookRepository.getDossier(existing.id))
    }

    // 13. Truncated archive detection
    @Test
    fun test13_truncatedArchiveHandling() {
        notebookRepository.createNewInvestigation("Complete Study", "Claim for truncation test")
        val fullBackup = File(tempBackupDir, "full$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(fullBackup)

        val fullBytes = fullBackup.readBytes()
        assertTrue(fullBytes.size > 40)
        val truncatedBackup = File(tempBackupDir, "truncated$TRUTH_LENS_BACKUP_EXTENSION").apply {
            writeBytes(fullBytes.copyOfRange(0, fullBytes.size - 30))
        }

        val inspection = notebookRepository.inspectBackupFile(truncatedBackup)
        assertTrue(inspection is BackupInspectionResult.Invalid)
        assertEquals(BackupErrorCode.MALFORMED_ARCHIVE, (inspection as BackupInspectionResult.Invalid).errorCode)
        assertEquals(1, notebookRepository.getAllSummaries().size)
    }

    // 14. Interrupted restore rollback & startup crash recovery (.tmp / .bak)
    @Test
    fun test14_interruptedRestoreRollbackAndStartupCrashRecovery() {
        val original = notebookRepository.createNewInvestigation("Original Safe Study", "Original Claim")

        // Create a backup with 3 different dossiers from a temporary list via BackupService
        val incomingBackup = File(tempBackupDir, "incoming_three$TRUTH_LENS_BACKUP_EXTENSION")
        val incomingDossiers = (1..3).map { idx ->
            InvestigationDossier(
                id = "incoming-$idx",
                title = "Incoming $idx",
                originalClaimText = "Incoming claim $idx"
            )
        }
        NotebookBackupService(handoffService).createBackup(incomingDossiers, incomingBackup)

        val validated = notebookRepository.inspectBackupFile(incomingBackup) as BackupInspectionResult.Valid
        val failedRestore = notebookRepository.restoreFromBackup(
            validated = validated,
            mode = RestoreMode.REPLACE_ALL,
            simulateFailureAfterCount = 1
        )
        assertTrue("Simulated failure must return Failure", failedRestore is BackupRestoreResult.Failure)
        assertTrue((failedRestore as BackupRestoreResult.Failure).wasRollbackPerformed)

        // Original dossier must remain untouched; incoming dossiers must NOT remain partially committed
        assertEquals(1, notebookRepository.getAllSummaries().size)
        assertNotNull(notebookRepository.getDossier(original.id))
        assertNull(notebookRepository.getDossier("incoming-1"))

        // Now simulate startup recovery: write an orphaned .tmp and corrupt primary .json while .bak is intact
        val storageDir = File(context.filesDir, "berean_notebook_dossiers")
        // Save original again to ensure .bak copy exists
        notebookRepository.renameDossier(original.id, "Recovered Title Check")
        File(storageDir, "orphan_write.json.tmp").writeText("{partial")
        File(storageDir, "${original.id}.json").writeText("{CORRUPTED_PRIMARY_JSON")

        val recoveredRepo = BereanNotebookRepository(context, handoffService, gameRepository)
        val recovered = recoveredRepo.getDossier(original.id)
        assertNotNull("Primary JSON corruption must recover from .bak copy", recovered)
        assertFalse(File(storageDir, "orphan_write.json.tmp").exists())
        assertTrue(recoveredRepo.getStartupRecoveryWarnings().isNotEmpty())
    }

    // 15. Large archive validation & measured performance across 10, 100, 500, and 1,000 dossiers
    @Test
    fun test15_largeArchiveValidationAndMeasuredTimings() {
        val counts = listOf(10, 100, 500, 1000)
        val reportLines = mutableListOf<String>()

        counts.forEach { n ->
            cleanStorageDirs()
            val storageDir = File(context.filesDir, "berean_notebook_dossiers").apply { mkdirs() }
            val dossierList = (1..n).map { idx ->
                val targetIdx = if (idx < n) idx + 1 else 1
                InvestigationDossier(
                    id = "scale-$n-$idx",
                    title = "Archive Investigation #$idx",
                    originalClaimText = "Historical claim evaluation #$idx concerning manuscript attestation.",
                    status = InvestigationStatus.entries[idx % InvestigationStatus.entries.size],
                    tags = listOf("SCALE_TEST", "GROUP_${idx % 5}"),
                    userNotes = if (idx == n / 2) "Unique needle phrase: Codex Sinaiticus folio" else "Standard note $idx",
                    crossInvestigationLinks = if (idx % 10 == 1) {
                        listOf(
                            InvestigationKnowledgeLink(
                                targetDossierId = "scale-$n-$targetIdx",
                                targetDossierTitle = "Archive Investigation #$targetIdx",
                                relationshipType = InvestigationLinkType.SAME_BIBLICAL_PASSAGE
                            )
                        )
                    } else emptyList()
                )
            }

            // Seed files on disk cleanly to benchmark real cold repository startup + operations
            dossierList.forEach { d ->
                File(storageDir, "${d.id}.json").writeText(handoffService.exportToJson(d))
            }

            val tLoadStart = System.nanoTime()
            val scaleRepo = BereanNotebookRepository(context, handoffService, gameRepository)
            val loadMs = (System.nanoTime() - tLoadStart) / 1_000_000L

            assertEquals(n, scaleRepo.getAllSummaries().size)

            val tSearchStart = System.nanoTime()
            val searchHits = scaleRepo.searchAndFilter(query = "Codex Sinaiticus", selectedTag = "SCALE_TEST")
            val searchMs = (System.nanoTime() - tSearchStart) / 1_000_000L
            assertEquals(1, searchHits.size)

            val tGraphStart = System.nanoTime()
            val connectedGraph = scaleRepo.buildKnowledgeGraph(connectedOnly = true)
            val graphMs = (System.nanoTime() - tGraphStart) / 1_000_000L
            assertTrue(connectedGraph.nodes.size < n || n <= 10)

            val backupFile = File(tempBackupDir, "scale_$n$TRUTH_LENS_BACKUP_EXTENSION")
            val tBackupStart = System.nanoTime()
            val manifest = scaleRepo.createBackup(backupFile)
            val backupMs = (System.nanoTime() - tBackupStart) / 1_000_000L
            assertEquals(n, manifest.dossierCount)

            val tInspectStart = System.nanoTime()
            val inspected = scaleRepo.inspectBackupFile(backupFile) as BackupInspectionResult.Valid
            val inspectMs = (System.nanoTime() - tInspectStart) / 1_000_000L
            assertEquals(n, inspected.dossiers.size)

            val tRestoreStart = System.nanoTime()
            val restored = scaleRepo.restoreFromBackup(inspected, RestoreMode.REPLACE_ALL) as BackupRestoreResult.Success
            val restoreMs = (System.nanoTime() - tRestoreStart) / 1_000_000L
            assertEquals(n, restored.restoredCount)

            val summaryLine = "N=$n load=${loadMs}ms search=${searchMs}ms graph=${graphMs}ms backup=${backupMs}ms inspect=${inspectMs}ms restore=${restoreMs}ms bytes=${backupFile.length()}"
            reportLines.add(summaryLine)
            println("PHASE13_BENCHMARK: $summaryLine")
        }

        assertEquals(4, reportLines.size)
    }

    // 16. Campaign progression isolation during backup/restore
    @Test
    fun test16_campaignProgressionIsolationDuringBackupRestore() {
        gameRepository.recordLevelCompletion(1, 90, DiscernmentSkill.CLAIM_CLARITY, 0)
        gameRepository.recordLevelCompletion(2, 95, DiscernmentSkill.ASSUMPTION_DETECTION, 0)
        val beforeProgress = gameRepository.playerProgress.value

        notebookRepository.createNewInvestigation("Study Before Restore", "Claim X")
        val backupFile = File(tempBackupDir, "campaign_iso$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(backupFile)

        val inspected = notebookRepository.inspectBackupFile(backupFile) as BackupInspectionResult.Valid
        notebookRepository.restoreFromBackup(inspected, RestoreMode.REPLACE_ALL)

        val afterProgress = gameRepository.playerProgress.value
        assertEquals(beforeProgress.completedLevelNumbers, afterProgress.completedLevelNumbers)
        assertEquals(beforeProgress.masteredLevelNumbers, afterProgress.masteredLevelNumbers)
        assertEquals(beforeProgress.highestUnlockedLevel, afterProgress.highestUnlockedLevel)
    }

    // 17. XP progression isolation during backup/restore
    @Test
    fun test17_xpProgressionIsolationDuringBackupRestore() {
        gameRepository.recordLevelCompletion(1, 88, DiscernmentSkill.CLAIM_CLARITY, 1)
        gameRepository.recordDailyBereanCompleted("2026-11-13", 45)
        val xpBefore = gameRepository.playerProgress.value.totalDiscernmentXP
        val skillsBefore = gameRepository.playerProgress.value.skillRatings
        assertTrue(xpBefore > 0)

        notebookRepository.createNewInvestigation("XP Check Study", "Claim Y")
        val backupFile = File(tempBackupDir, "xp_iso$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(backupFile)

        val inspected = notebookRepository.inspectBackupFile(backupFile) as BackupInspectionResult.Valid
        notebookRepository.restoreFromBackup(inspected, RestoreMode.MERGE_KEEP_EXISTING)

        assertEquals(xpBefore, gameRepository.playerProgress.value.totalDiscernmentXP)
        assertEquals(skillsBefore, gameRepository.playerProgress.value.skillRatings)
    }

    // 18. Research document export & long PDF pagination regression after restore
    @Test
    fun test18_researchDocumentExportRegressionAndLongPdf() {
        val longParagraph = (1..45).joinToString(" ") { idx ->
            "Clause $idx: careful exegetical and historical analysis requires distinguishing attested witnesses from interpretive extrapolation."
        }
        val rich = buildRichDossier().copy(
            userNotes = longParagraph,
            provisionalConclusion = DossierProvisionalConclusion(verdictText = longParagraph)
        )
        notebookRepository.saveDossier(rich, origin = "TEST_UPDATE")

        val backupFile = File(tempBackupDir, "export_regression$TRUTH_LENS_BACKUP_EXTENSION")
        notebookRepository.createBackup(backupFile)

        cleanStorageDirs()
        val restoredRepo = BereanNotebookRepository(context, handoffService, gameRepository)
        val inspected = restoredRepo.inspectBackupFile(backupFile) as BackupInspectionResult.Valid
        restoredRepo.restoreFromBackup(inspected, RestoreMode.REPLACE_ALL)

        val restoredDossier = restoredRepo.getDossier(rich.id)!!
        val md = exportService.generateInvestigationMarkdown(restoredDossier)
        val compMd = exportService.generateComparisonMarkdown(restoredDossier)
        assertTrue(md.contains("RESEARCH INTEGRITY"))
        assertTrue(compMd.contains("MULTI-TRADITION COMPARISON REPORT"))

        val pdfOut = File(tempBackupDir, "restored_dossier.pdf")
        val compPdfOut = File(tempBackupDir, "restored_comparison.pdf")
        exportService.generateInvestigationPdf(context, restoredDossier, pdfOut)
        exportService.generateComparisonPdf(context, restoredDossier, compPdfOut)

        assertTrue(pdfOut.exists() && pdfOut.length() > 500L)
        assertTrue(compPdfOut.exists() && compPdfOut.length() > 500L)
        val pdfBytes = pdfOut.readBytes()
        assertTrue("Valid PDF header expected", String(pdfBytes.copyOfRange(0, 5), Charsets.US_ASCII).startsWith("%PDF-"))
    }

    // 19. FileProvider, OS backup/data-extraction opt-out rules & zero-network Manifest verification
    @Test
    fun test19_fileProviderBackupRulesAndManifestSecurity() {
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val pkgInfo = pm.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_PROVIDERS
        )

        val perms = pkgInfo.requestedPermissions?.toList() ?: emptyList()
        assertFalse("No INTERNET permission allowed", perms.contains("android.permission.INTERNET"))
        assertFalse("No ACCESS_NETWORK_STATE permission allowed", perms.contains("android.permission.ACCESS_NETWORK_STATE"))
        assertFalse("No READ_EXTERNAL_STORAGE allowed", perms.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse("No WRITE_EXTERNAL_STORAGE allowed", perms.contains("android.permission.WRITE_EXTERNAL_STORAGE"))
        assertFalse("No READ_MEDIA_IMAGES allowed", perms.contains("android.permission.READ_MEDIA_IMAGES"))

        val appFlags = pkgInfo.applicationInfo?.flags ?: 0
        assertEquals(
            "OS Auto Backup must be disabled (android:allowBackup=false) for private research",
            0,
            appFlags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP
        )

        val providers = pkgInfo.providers?.toList() ?: emptyList()
        val fp = providers.find { it.authority == "${context.packageName}.fileprovider" }
        assertNotNull("FileProvider must be registered", fp)
        assertFalse("FileProvider must not be exported", fp!!.exported)
        assertTrue("FileProvider must grant URI permissions", fp.grantUriPermissions)

        // Verify XML resources compile & contain strict exclusions and narrowed paths
        fun dumpXmlTags(resId: Int): String {
            val parser = context.resources.getXml(resId)
            return buildString {
                var event = parser.eventType
                while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    if (event == org.xmlpull.v1.XmlPullParser.START_TAG) {
                        append(parser.name).append(":")
                        for (i in 0 until parser.attributeCount) {
                            append(parser.getAttributeValue(i)).append(";")
                        }
                    }
                    event = parser.next()
                }
            }
        }

        val extractionText = dumpXmlTags(R.xml.data_extraction_rules)
        assertFalse("data_extraction_rules must NOT include domains", extractionText.contains("include:"))
        assertTrue(extractionText.contains("exclude:"))
        assertTrue(extractionText.contains("berean_notebook_dossiers"))
        assertTrue(extractionText.contains("sharedpref"))
        assertTrue(extractionText.contains("research_exports"))
        assertTrue(extractionText.contains("backups"))
        assertTrue(extractionText.contains("backup_staging"))
        assertTrue(extractionText.contains("backup_rollback"))

        val backupRulesText = dumpXmlTags(R.xml.backup_rules)
        assertFalse("backup_rules must NOT include domains", backupRulesText.contains("include:"))
        assertTrue(backupRulesText.contains("exclude:"))
        assertTrue(backupRulesText.contains("berean_notebook_dossiers"))
        assertTrue(backupRulesText.contains("sharedpref"))

        val pathsText = dumpXmlTags(R.xml.research_export_paths)
        assertTrue(pathsText.contains("research_exports/"))
        assertTrue(pathsText.contains("backups/"))
        assertTrue(pathsText.contains("backup_shares/"))
    }

    // 20. Offline password-protected AES-256-GCM encrypted backup roundtrip & wrong-password rejection
    @Test
    fun test20_offlineEncryptedBackupRoundtripAndWrongPasswordRejection() {
        val secretClaim = "Encrypted discernment dossier proposition 777"
        val dossier = notebookRepository.createNewInvestigation("Encrypted Study", secretClaim, tags = listOf("ENCRYPTED"))

        val encBackup = File(tempBackupDir, "encrypted$TRUTH_LENS_BACKUP_EXTENSION")
        val manifest = notebookRepository.createBackup(encBackup, password = "Berean-Strong-Pass-2026")
        assertTrue(manifest.isEncrypted)
        assertNotNull(manifest.kdfSaltBase64)

        // Inspect raw entry inside ZIP to prove plaintext claim is encrypted on disk
        ZipFile(encBackup).use { zip ->
            val encEntry = zip.getEntry("dossiers/${dossier.id}.json.enc")
            assertNotNull("Encrypted entry must use .json.enc suffix", encEntry)
            val rawText = String(zip.getInputStream(encEntry).readBytes(), Charsets.UTF_8)
            assertFalse("Plaintext claim must NOT appear in encrypted ZIP entry", rawText.contains("proposition 777"))
        }

        // Inspect without password -> PasswordRequired(isIncorrectAttempt = false)
        val noPwd = notebookRepository.inspectBackupFile(encBackup, password = null)
        assertTrue(noPwd is BackupInspectionResult.PasswordRequired)
        assertFalse((noPwd as BackupInspectionResult.PasswordRequired).isIncorrectAttempt)

        // Inspect with wrong password -> PasswordRequired(isIncorrectAttempt = true)
        val wrongPwd = notebookRepository.inspectBackupFile(encBackup, password = "wrong-password")
        assertTrue(wrongPwd is BackupInspectionResult.PasswordRequired)
        assertTrue((wrongPwd as BackupInspectionResult.PasswordRequired).isIncorrectAttempt)

        // Inspect with correct password -> Valid and restores full claim
        cleanStorageDirs()
        val freshRepo = BereanNotebookRepository(context, handoffService, gameRepository)
        val valid = freshRepo.inspectBackupFile(encBackup, password = "Berean-Strong-Pass-2026") as BackupInspectionResult.Valid
        val restoreRes = freshRepo.restoreFromBackup(valid, RestoreMode.REPLACE_ALL) as BackupRestoreResult.Success
        assertEquals(1, restoreRes.restoredCount)
        assertEquals(secretClaim, freshRepo.getDossier(dossier.id)?.originalClaimText)
    }
}
