package com.example.core.data

import android.content.Context
import com.example.core.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

enum class DuplicateResolutionMode {
    NEW_COPY,
    REJECT_DUPLICATE
}

sealed class DossierImportResult {
    data class Success(val dossier: InvestigationDossier, val isNewCopy: Boolean) : DossierImportResult()
    data class Error(val reason: String) : DossierImportResult()
}

/**
 * Repository managing the Berean Notebook: a persistent, multi-dossier investigation
 * archive that preserves investigations, provenance, uncertainty, and revision history.
 *
 * Fully offline-first. Storage is isolated per dossier file in context.filesDir/berean_notebook_dossiers,
 * with atomic temp-file writes, .bak crash recovery, and transactional .truthlensbackup restore.
 */
class BereanNotebookRepository(
    private val context: Context,
    private val handoffService: InvestigationHandoffService = InvestigationHandoffServiceImpl(),
    private val legacyPrefsRepository: TruthLensRepository? = null
) {
    private val storageDir: File = File(context.filesDir, "berean_notebook_dossiers").apply {
        if (!exists()) mkdirs()
    }

    private val stagingDir: File = File(context.filesDir, "backup_staging")
    private val rollbackDir: File = File(context.filesDir, "backup_rollback")
    private val manifestFile: File = File(storageDir, "archive_manifest.json")
    private val backupService: NotebookBackupService = NotebookBackupService(handoffService)

    // In-memory cache for fast reactivity
    private val dossiersCache = mutableMapOf<String, InvestigationDossier>()
    private val _summaries = MutableStateFlow<List<DossierArchiveSummary>>(emptyList())
    val summaries: StateFlow<List<DossierArchiveSummary>> = _summaries.asStateFlow()

    // Startup recovery notices (e.g. recovered interrupted write or skipped corrupted entry)
    private val startupRecoveryWarnings = mutableListOf<String>()

    // Undo cache for accidental deletion
    private var lastDeletedDossier: InvestigationDossier? = null

    init {
        recoverInterruptedOperations()
        loadAllFromDisk()
        migrateLegacyDossierIfNeeded()
    }

    fun getStartupRecoveryWarnings(): List<String> = startupRecoveryWarnings.toList()

    @Synchronized
    private fun recoverInterruptedOperations() {
        // Clean orphaned .tmp files from interrupted dossier/manifest writes
        storageDir.listFiles { f -> f.isFile && f.name.endsWith(".tmp") }?.forEach { tmp ->
            tmp.delete()
            startupRecoveryWarnings.add("Cleaned incomplete temporary save '${tmp.nameWithoutExtension}'.")
        }

        // If an earlier restore failed before cleanup, recover rollback snapshot if primary storage is empty
        if (rollbackDir.exists()) {
            val currentJsons = storageDir.listFiles { f ->
                f.isFile && f.extension == "json" && f.name != "archive_manifest.json"
            } ?: emptyArray()
            val rollbackJsons = rollbackDir.listFiles { f -> f.isFile && f.extension == "json" } ?: emptyArray()
            if (currentJsons.isEmpty() && rollbackJsons.isNotEmpty()) {
                rollbackJsons.forEach { bak ->
                    bak.copyTo(File(storageDir, bak.name), overwrite = true)
                }
                startupRecoveryWarnings.add("Recovered Berean Notebook from interrupted restore rollback snapshot.")
            }
            rollbackDir.deleteRecursively()
        }

        if (stagingDir.exists()) {
            stagingDir.deleteRecursively()
        }
    }

    @Synchronized
    private fun loadAllFromDisk() {
        dossiersCache.clear()
        val jsonFiles = storageDir.listFiles { file ->
            file.isFile && file.extension == "json" && file.name != "archive_manifest.json"
        } ?: emptyArray()

        jsonFiles.forEach { file ->
            try {
                val content = file.readText()
                val dossier = handoffService.importFromJson(content)
                if (dossier != null) {
                    dossiersCache[dossier.id] = dossier
                } else {
                    // Attempt fallback to .bak if primary file was corrupted
                    val bakFile = File(storageDir, "${file.name}.bak")
                    val recovered = if (bakFile.exists()) handoffService.importFromJson(bakFile.readText()) else null
                    if (recovered != null) {
                        dossiersCache[recovered.id] = recovered
                        writeDossierToDisk(recovered)
                        startupRecoveryWarnings.add("Recovered '${recovered.effectiveTitle}' from local backup copy.")
                    } else {
                        startupRecoveryWarnings.add("Skipped unreadable dossier file '${file.name}'.")
                    }
                }
            } catch (_: Exception) {
                startupRecoveryWarnings.add("Skipped unreadable dossier file '${file.name}'.")
            }
        }

        refreshSummaries()
    }

    @Synchronized
    private fun refreshSummaries() {
        val list = dossiersCache.values
            .map { it.toSummary() }
            .sortedByDescending { it.lastModifiedEpochMs }
        _summaries.value = list
        saveManifest(list)
    }

    private fun saveManifest(list: List<DossierArchiveSummary>) {
        val tempManifest = File(storageDir, "archive_manifest.json.tmp")
        try {
            val root = JSONObject()
            val arr = JSONArray()
            list.forEach { summary ->
                val sObj = JSONObject().apply {
                    put("id", summary.id)
                    put("title", summary.title)
                    put("claimPreview", summary.claimPreview)
                    put("createdAtEpochMs", summary.createdAtEpochMs)
                    put("lastModifiedEpochMs", summary.lastModifiedEpochMs)
                    put("status", summary.status.name)
                    put("isProvisional", summary.isProvisional)
                    put("isFromUnfinishedDraft", summary.isFromUnfinishedDraft)
                    val tArr = JSONArray()
                    summary.tags.forEach { tArr.put(it) }
                    put("tags", tArr)
                }
                arr.put(sObj)
            }
            root.put("items", arr)
            tempManifest.writeText(root.toString())
            if (!tempManifest.renameTo(manifestFile)) {
                manifestFile.writeText(root.toString())
                tempManifest.delete()
            }
        } catch (_: Exception) {
            tempManifest.delete()
            // Manifest write failure is non-fatal since dossier files are source of truth
        }
    }

    /**
     * Checks if a legacy single dossier exists in SharedPreferences and migrates it
     * into the Berean Notebook collection so existing user work is preserved.
     */
    private fun migrateLegacyDossierIfNeeded() {
        val legacyJson = legacyPrefsRepository?.loadLatestDossierJson()
        if (!legacyJson.isNullOrBlank()) {
            val legacyDossier = handoffService.importFromJson(legacyJson)
            if (legacyDossier != null && !dossiersCache.containsKey(legacyDossier.id)) {
                val prepared = if (legacyDossier.title.isNullOrBlank()) {
                    legacyDossier.copy(
                        title = "Saved Transfer Investigation",
                        status = InvestigationStatus.ASSESSMENT_PROVISIONAL,
                        tags = listOf("Transfer Test", "Campaign One")
                    )
                } else legacyDossier
                saveDossier(prepared, changeSummary = "Migrated from legacy game session", origin = "LEGACY_MIGRATION")
            }
        }
    }

    @Synchronized
    fun getAllSummaries(): List<DossierArchiveSummary> {
        return _summaries.value
    }

    @Synchronized
    fun getDossier(id: String): InvestigationDossier? {
        val cached = dossiersCache[id]
        if (cached != null) return cached

        val file = File(storageDir, "$id.json")
        if (file.exists()) {
            return try {
                val dossier = handoffService.importFromJson(file.readText())
                if (dossier != null) {
                    dossiersCache[id] = dossier
                }
                dossier
            } catch (e: Exception) {
                null
            }
        }
        return null
    }

    /**
     * Saves or updates a dossier with stable identity and audit change tracking.
     */
    @Synchronized
    fun saveDossier(
        dossier: InvestigationDossier,
        changeSummary: String? = null,
        origin: String = "PLAYER_EDIT"
    ): InvestigationDossier {
        val existing = dossiersCache[dossier.id]
        val updatedHistory = dossier.revisionHistory.toMutableList()

        if (existing != null) {
            // Track meaningful changes between existing and updated
            if (existing.title != dossier.title) {
                updatedHistory.add(
                    DossierHistoryEntry(
                        dossierId = dossier.id,
                        fieldChanged = "Title",
                        previousValue = existing.effectiveTitle,
                        newValue = dossier.effectiveTitle,
                        changeOrigin = origin
                    )
                )
            }
            if (existing.originalClaimText != dossier.originalClaimText) {
                updatedHistory.add(
                    DossierHistoryEntry(
                        dossierId = dossier.id,
                        fieldChanged = "Claim Wording",
                        previousValue = existing.originalClaimText,
                        newValue = dossier.originalClaimText,
                        changeOrigin = origin
                    )
                )
            }
            if (existing.workingClaimText != dossier.workingClaimText && dossier.workingClaimText != null) {
                updatedHistory.add(
                    DossierHistoryEntry(
                        dossierId = dossier.id,
                        fieldChanged = "Working Claim Wording",
                        previousValue = existing.workingClaimText ?: existing.originalClaimText,
                        newValue = dossier.workingClaimText,
                        changeOrigin = origin
                    )
                )
            }
            if (existing.status != dossier.status) {
                updatedHistory.add(
                    DossierHistoryEntry(
                        dossierId = dossier.id,
                        fieldChanged = "Investigation Status",
                        previousValue = existing.status.label,
                        newValue = dossier.status.label,
                        changeOrigin = origin
                    )
                )
            }
            if (existing.provisionalConclusion?.verdictText != dossier.provisionalConclusion?.verdictText) {
                updatedHistory.add(
                    DossierHistoryEntry(
                        dossierId = dossier.id,
                        fieldChanged = "Provisional Conclusion",
                        previousValue = existing.provisionalConclusion?.verdictText,
                        newValue = dossier.provisionalConclusion?.verdictText,
                        changeOrigin = origin
                    )
                )
            }
            if (existing.userNotes != dossier.userNotes) {
                updatedHistory.add(
                    DossierHistoryEntry(
                        dossierId = dossier.id,
                        fieldChanged = "Personal Research Notes",
                        previousValue = existing.userNotes?.take(50),
                        newValue = dossier.userNotes?.take(50),
                        changeOrigin = origin
                    )
                )
            }
            if (changeSummary != null) {
                updatedHistory.add(
                    DossierHistoryEntry(
                        dossierId = dossier.id,
                        fieldChanged = origin,
                        newValue = changeSummary,
                        changeOrigin = origin
                    )
                )
            }
        } else if (changeSummary != null) {
            updatedHistory.add(
                DossierHistoryEntry(
                    dossierId = dossier.id,
                    fieldChanged = "INITIAL_CREATION",
                    newValue = changeSummary,
                    changeOrigin = origin
                )
            )
        }

        val finalized = dossier.copy(
            revisionHistory = updatedHistory,
            lastModifiedEpochMs = System.currentTimeMillis()
        )

        dossiersCache[finalized.id] = finalized
        writeDossierToDisk(finalized)
        refreshSummaries()

        // Also keep legacy single key in sync for backwards compatibility
        legacyPrefsRepository?.saveLatestDossierJson(handoffService.exportToJson(finalized))

        return finalized
    }

    private fun writeDossierToDisk(dossier: InvestigationDossier) {
        val targetFile = File(storageDir, "${dossier.id}.json")
        val tempFile = File(storageDir, "${dossier.id}.json.tmp")
        val bakFile = File(storageDir, "${dossier.id}.json.bak")
        try {
            val json = handoffService.exportToJson(dossier)
            tempFile.writeText(json)
            if (targetFile.exists() && targetFile.length() > 0) {
                targetFile.copyTo(bakFile, overwrite = true)
            }
            if (!tempFile.renameTo(targetFile)) {
                targetFile.writeText(json)
                tempFile.delete()
            }
        } catch (_: Exception) {
            tempFile.delete()
        }
    }

    /**
     * Creates a new investigation from scratch.
     */
    @Synchronized
    fun createNewInvestigation(
        title: String,
        claimText: String,
        initialStatus: InvestigationStatus = InvestigationStatus.QUESTION_CAPTURED,
        tags: List<String> = emptyList()
    ): InvestigationDossier {
        val id = UUID.randomUUID().toString()
        val dossier = InvestigationDossier(
            id = id,
            title = title.trim().ifEmpty { null },
            originalClaimText = claimText.trim(),
            status = initialStatus,
            tags = tags,
            revisionHistory = listOf(
                DossierHistoryEntry(
                    dossierId = id,
                    fieldChanged = "INITIAL_CREATION",
                    newValue = "New investigation created in Berean Notebook",
                    changeOrigin = "PLAYER_CREATED"
                )
            )
        )
        return saveDossier(dossier, origin = "PLAYER_CREATED")
    }

    /**
     * Duplicates an existing dossier with a new UUID and distinct title,
     * fully preserving provenance, uncertainty, and analysis.
     */
    @Synchronized
    fun duplicateDossier(sourceId: String): InvestigationDossier? {
        val source = getDossier(sourceId) ?: return null
        val newId = UUID.randomUUID().toString()
        val duplicated = source.copy(
            id = newId,
            title = "Copy of ${source.effectiveTitle}",
            createdAtEpochMs = System.currentTimeMillis(),
            lastModifiedEpochMs = System.currentTimeMillis(),
            revisionHistory = listOf(
                DossierHistoryEntry(
                    dossierId = newId,
                    fieldChanged = "DUPLICATED",
                    previousValue = "Source ID: ${source.id}",
                    newValue = "Duplicated from: ${source.effectiveTitle}",
                    changeOrigin = "DUPLICATION"
                )
            )
        )
        return saveDossier(duplicated, origin = "DUPLICATION")
    }

    /**
     * Renames an investigation and tracks the title change in the history log.
     */
    @Synchronized
    fun renameDossier(id: String, newTitle: String): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(title = newTitle.trim())
        return saveDossier(updated, origin = "PLAYER_RENAME")
    }

    /**
     * Deletes a dossier and caches it in memory to allow one-tap Undo.
     * Deleting an investigation has ZERO effect on campaign progress, XP, or unlocks.
     */
    @Synchronized
    fun deleteDossier(id: String): InvestigationDossier? {
        val target = getDossier(id) ?: return null
        lastDeletedDossier = target

        dossiersCache.remove(id)
        val file = File(storageDir, "$id.json")
        if (file.exists()) {
            file.delete()
        }

        refreshSummaries()
        return target
    }

    /**
     * Restores the most recently deleted dossier.
     */
    @Synchronized
    fun undoLastDelete(): InvestigationDossier? {
        val toRestore = lastDeletedDossier ?: return null
        lastDeletedDossier = null
        return saveDossier(toRestore, changeSummary = "Restored via Undo", origin = "UNDO_RESTORE")
    }

    fun hasDeletedDossierToRestore(): Boolean = lastDeletedDossier != null

    /**
     * Imports a JSON dossier payload with comprehensive validation and duplicate resolution.
     */
    @Synchronized
    fun importDossierFromJson(
        jsonString: String,
        duplicateMode: DuplicateResolutionMode = DuplicateResolutionMode.NEW_COPY
    ): DossierImportResult {
        val parsed = when (val parseResult = handoffService.importFromJsonDetailed(jsonString)) {
            is DossierJsonParseResult.Failure -> return DossierImportResult.Error(parseResult.userMessage)
            is DossierJsonParseResult.Success -> parseResult.dossier
        }

        val validation = handoffService.validateDossier(parsed)
        if (!validation.isValid) {
            return DossierImportResult.Error("Validation failed: ${validation.issues.joinToString("; ")}")
        }

        val existingWithSameId = dossiersCache[parsed.id]
        val (finalDossier, isNewCopy) = if (existingWithSameId != null) {
            when (duplicateMode) {
                DuplicateResolutionMode.NEW_COPY -> {
                    val newId = UUID.randomUUID().toString()
                    val newTitle = "${parsed.effectiveTitle} (Imported Copy)"
                    val history = parsed.revisionHistory.toMutableList().apply {
                        add(
                            DossierHistoryEntry(
                                dossierId = newId,
                                fieldChanged = "IMPORT_DUPLICATE_RESOLVED",
                                previousValue = "Original ID: ${parsed.id}",
                                newValue = "Assigned new ID to prevent overwriting existing investigation.",
                                changeOrigin = "IMPORT"
                            )
                        )
                    }
                    Pair(parsed.copy(id = newId, title = newTitle, revisionHistory = history), true)
                }
                DuplicateResolutionMode.REJECT_DUPLICATE -> {
                    return DossierImportResult.Error("An investigation with ID '${parsed.id}' already exists in your Berean Notebook. Import was rejected to prevent accidental overwrite.")
                }
            }
        } else {
            Pair(parsed, false)
        }

        saveDossier(finalDossier, changeSummary = "Imported from JSON", origin = "IMPORT")
        return DossierImportResult.Success(finalDossier, isNewCopy)
    }

    /**
     * Real-time search, filter, and sort across the local dossier collection.
     */
    /**
     * Real-time full-text search, filter, and sort across the local dossier collection.
     * Searches across titles, claims, subclaims, definitions, notes, evidence ledger, scriptures,
     * frameworks, comparative matrices, and conclusions.
     */
    fun searchAndFilter(
        query: String = "",
        filter: NotebookFilter = NotebookFilter.ALL,
        sort: NotebookSort = NotebookSort.LAST_MODIFIED,
        selectedTag: String? = null
    ): List<DossierArchiveSummary> {
        val trimmedQuery = query.trim().lowercase()

        return _summaries.value.filter { summary ->
            // Filter by workflow status / category
            val matchesFilter = when (filter) {
                NotebookFilter.ALL -> true
                NotebookFilter.IN_PROGRESS -> summary.status == InvestigationStatus.INVESTIGATION_IN_PROGRESS
                NotebookFilter.AWAITING_EVIDENCE -> summary.status == InvestigationStatus.AWAITING_EVIDENCE
                NotebookFilter.PROVISIONAL -> summary.status == InvestigationStatus.ASSESSMENT_PROVISIONAL
                NotebookFilter.FURTHER_REVIEW -> summary.status == InvestigationStatus.FURTHER_REVIEW_NEEDED
                NotebookFilter.UNFINISHED -> summary.isFromUnfinishedDraft
            }

            // Filter by tag if selected
            val matchesTag = selectedTag == null || summary.tags.any { it.equals(selectedTag, ignoreCase = true) }

            // Full-text search query
            val matchesQuery = if (trimmedQuery.isEmpty()) true else {
                // 1. Fast match on summary fields
                summary.title.lowercase().contains(trimmedQuery) ||
                    summary.claimPreview.lowercase().contains(trimmedQuery) ||
                    summary.tags.any { it.lowercase().contains(trimmedQuery) } ||
                    // 2. Deep match on comprehensive dossier fields in memory
                    dossiersCache[summary.id]?.let { d ->
                        d.workingClaimText?.lowercase()?.contains(trimmedQuery) == true ||
                            d.userNotes?.lowercase()?.contains(trimmedQuery) == true ||
                            d.richSubclaims.any { sc ->
                                sc.wording.lowercase().contains(trimmedQuery) ||
                                    sc.whyItMatters.lowercase().contains(trimmedQuery) ||
                                    sc.evidenceNeeded.lowercase().contains(trimmedQuery) ||
                                    sc.openQuestions.lowercase().contains(trimmedQuery)
                            } ||
                            d.richDefinedTerms.any { dt ->
                                dt.term.lowercase().contains(trimmedQuery) ||
                                    dt.proposedMeaning.lowercase().contains(trimmedQuery) ||
                                    dt.alternativeMeanings.any { it.lowercase().contains(trimmedQuery) } ||
                                    dt.whyDistinctionMatters.lowercase().contains(trimmedQuery)
                            } ||
                            d.effectiveEvidenceLedger.any { el ->
                                el.description.lowercase().contains(trimmedQuery) ||
                                    (el.sourceTitle?.lowercase()?.contains(trimmedQuery) == true) ||
                                    (el.passageOrPageLocation?.lowercase()?.contains(trimmedQuery) == true) ||
                                    (el.authorOrInstitution?.lowercase()?.contains(trimmedQuery) == true) ||
                                    el.bibliographicNotes.lowercase().contains(trimmedQuery) ||
                                    el.userInterpretation.lowercase().contains(trimmedQuery) ||
                                    el.limitationsOrQuestions.lowercase().contains(trimmedQuery) ||
                                    el.explanatoryNote.lowercase().contains(trimmedQuery)
                            } ||
                            d.scriptureContexts.any { sc ->
                                sc.book.lowercase().contains(trimmedQuery) ||
                                    sc.chapterAndVerse.lowercase().contains(trimmedQuery) ||
                                    (sc.exactWordingExamined?.lowercase()?.contains(trimmedQuery) == true) ||
                                    sc.immediateLiteraryContext.lowercase().contains(trimmedQuery) ||
                                    sc.widerBookContext.lowercase().contains(trimmedQuery) ||
                                    sc.historicalCulturalContext.lowercase().contains(trimmedQuery) ||
                                    sc.canonicalConnections.lowercase().contains(trimmedQuery) ||
                                    sc.applicationToClaim.lowercase().contains(trimmedQuery)
                            } ||
                            d.canonicalSynthesis?.let { cs ->
                                cs.passageWording.lowercase().contains(trimmedQuery) ||
                                    cs.immediateLiteraryContext.lowercase().contains(trimmedQuery) ||
                                    cs.argumentOfBiblicalBook.lowercase().contains(trimmedQuery) ||
                                    cs.historicalCulturalSetting.lowercase().contains(trimmedQuery) ||
                                    cs.genreAndLiteraryFeatures.lowercase().contains(trimmedQuery) ||
                                    cs.theologicalSynthesis.lowercase().contains(trimmedQuery) ||
                                    cs.contemporaryApplication.lowercase().contains(trimmedQuery) ||
                                    cs.intertextualConnections.any { ic ->
                                        ic.sourcePassage.lowercase().contains(trimmedQuery) ||
                                            ic.targetPassage.lowercase().contains(trimmedQuery) ||
                                            ic.relationshipExplanation.lowercase().contains(trimmedQuery)
                                    }
                            } == true ||
                            d.argumentMap?.let { am ->
                                am.mainConclusion.lowercase().contains(trimmedQuery) ||
                                    am.premises.any { it.statement.lowercase().contains(trimmedQuery) } ||
                                    am.intermediateConclusions.any { it.lowercase().contains(trimmedQuery) }
                            } == true ||
                            d.visualArgumentTree?.nodes?.any { node ->
                                node.title.lowercase().contains(trimmedQuery) ||
                                    node.text.lowercase().contains(trimmedQuery) ||
                                    node.explanatoryNote.lowercase().contains(trimmedQuery)
                            } == true ||
                            d.steelmanDetails?.let { sm ->
                                sm.mainArgument.lowercase().contains(trimmedQuery) ||
                                    sm.strongestEvidence.lowercase().contains(trimmedQuery) ||
                                    sm.defenderConsiderations.lowercase().contains(trimmedQuery)
                            } == true ||
                            d.countercaseDetails?.let { cc ->
                                cc.centralObjection.lowercase().contains(trimmedQuery) ||
                                    cc.challengingEvidence.lowercase().contains(trimmedQuery) ||
                                    cc.missingPremises.lowercase().contains(trimmedQuery)
                            } == true ||
                            d.competingInterpretationsList.any { ci ->
                                ci.title.lowercase().contains(trimmedQuery) ||
                                    ci.assertion.lowercase().contains(trimmedQuery) ||
                                    ci.reliedEvidence.lowercase().contains(trimmedQuery) ||
                                    ci.strongestConsideration.lowercase().contains(trimmedQuery) ||
                                    ci.principalDifficulty.lowercase().contains(trimmedQuery)
                            } ||
                            d.interpretationComparisons.any { comp ->
                                comp.title.lowercase().contains(trimmedQuery) ||
                                    comp.centralInterpretation.lowercase().contains(trimmedQuery) ||
                                    comp.contextualArgument.lowercase().contains(trimmedQuery) ||
                                    comp.explanatoryScope.lowercase().contains(trimmedQuery) ||
                                    comp.explanatoryLimitations.lowercase().contains(trimmedQuery) ||
                                    comp.fairSummarySteelman.lowercase().contains(trimmedQuery) ||
                                    comp.strongestObjectionToAddress.lowercase().contains(trimmedQuery) ||
                                    comp.historicalAttribution?.let { ha ->
                                        ha.attributedInterpreterOrCommunity.lowercase().contains(trimmedQuery) ||
                                            ha.relevantWorkOrDocument.lowercase().contains(trimmedQuery) ||
                                            ha.exactInterpretiveClaim.lowercase().contains(trimmedQuery) ||
                                            ha.disputeNotes.lowercase().contains(trimmedQuery)
                                    } == true
                            } ||
                            d.hermeneuticalFrameworks.any { hf ->
                                hf.methodDescription.lowercase().contains(trimmedQuery) ||
                                    hf.interpretiveQuestion.lowercase().contains(trimmedQuery) ||
                                    (hf.historicalDevelopmentSource?.lowercase()?.contains(trimmedQuery) == true)
                            } ||
                            d.interpretiveOperations.any { io ->
                                io.userQuestionAnswered.lowercase().contains(trimmedQuery) ||
                                    io.userEvidenceRequired.lowercase().contains(trimmedQuery) ||
                                    io.userWhatItCanEstablish.lowercase().contains(trimmedQuery)
                            } ||
                            d.followUpSteps.any { fs ->
                                fs.description.lowercase().contains(trimmedQuery) ||
                                    fs.notes.lowercase().contains(trimmedQuery)
                            } ||
                            d.teachItBack?.let { tb ->
                                tb.claimAssertionSummary.lowercase().contains(trimmedQuery) ||
                                    tb.evidenceEstablishedSummary.lowercase().contains(trimmedQuery) ||
                                    tb.keyAssumptionsSummary.lowercase().contains(trimmedQuery) ||
                                    tb.strongestCounterargumentSummary.lowercase().contains(trimmedQuery)
                            } == true ||
                            d.crossInvestigationLinks.any { cl ->
                                cl.targetDossierTitle.lowercase().contains(trimmedQuery) ||
                                    cl.explanation.lowercase().contains(trimmedQuery)
                            } ||
                            d.provisionalConclusion?.let { pc ->
                                pc.verdictText.lowercase().contains(trimmedQuery)
                            } == true ||
                            d.comparativeAssessment?.let { ca ->
                                ca.principalReason.lowercase().contains(trimmedQuery) ||
                                    ca.mostImportantEvidence.lowercase().contains(trimmedQuery) ||
                                    ca.strongestUnresolvedObjection.lowercase().contains(trimmedQuery) ||
                                    ca.whatCouldChangeComparison.lowercase().contains(trimmedQuery)
                            } == true
                    } ?: false
            }

            matchesFilter && matchesTag && matchesQuery
        }.let { filtered ->
            // Sort
            when (sort) {
                NotebookSort.LAST_MODIFIED -> filtered.sortedByDescending { it.lastModifiedEpochMs }
                NotebookSort.DATE_CREATED_NEWEST -> filtered.sortedByDescending { it.createdAtEpochMs }
                NotebookSort.DATE_CREATED_OLDEST -> filtered.sortedBy { it.createdAtEpochMs }
                NotebookSort.TITLE_AZ -> filtered.sortedBy { it.title.lowercase() }
                NotebookSort.TITLE_ZA -> filtered.sortedByDescending { it.title.lowercase() }
                NotebookSort.RELEVANCE -> {
                    if (trimmedQuery.isEmpty()) {
                        filtered.sortedByDescending { it.lastModifiedEpochMs }
                    } else {
                        filtered.sortedByDescending { summary ->
                            var score = 0
                            if (summary.title.lowercase().contains(trimmedQuery)) score += 20
                            if (summary.claimPreview.lowercase().contains(trimmedQuery)) score += 10
                            if (summary.tags.any { it.lowercase().contains(trimmedQuery) }) score += 8
                            dossiersCache[summary.id]?.let { d ->
                                if (d.workingClaimText?.lowercase()?.contains(trimmedQuery) == true) score += 10
                                if (d.userNotes?.lowercase()?.contains(trimmedQuery) == true) score += 5
                                if (d.effectiveEvidenceLedger.any { it.description.lowercase().contains(trimmedQuery) || (it.sourceTitle?.lowercase()?.contains(trimmedQuery) == true) }) score += 6
                                if (d.scriptureContexts.any { it.book.lowercase().contains(trimmedQuery) || (it.exactWordingExamined?.lowercase()?.contains(trimmedQuery) == true) }) score += 6
                                if (d.interpretationComparisons.any { it.title.lowercase().contains(trimmedQuery) || it.centralInterpretation.lowercase().contains(trimmedQuery) }) score += 6
                                if (d.hermeneuticalFrameworks.any { it.methodDescription.lowercase().contains(trimmedQuery) || it.interpretiveQuestion.lowercase().contains(trimmedQuery) }) score += 6
                                if (d.provisionalConclusion?.verdictText?.lowercase()?.contains(trimmedQuery) == true) score += 5
                                if (d.comparativeAssessment?.principalReason?.lowercase()?.contains(trimmedQuery) == true) score += 5
                            }
                            score
                        }
                    }
                }
            }
        }
    }

    // --- Phase 12: Tag Management ---

    @Synchronized
    fun getAllTags(): List<String> {
        val usedTags = dossiersCache.values.flatMap { it.tags }.toSet()
        return (STANDARD_THEOLOGICAL_TAGS + usedTags).distinct().sorted()
    }

    @Synchronized
    fun addTagToDossier(id: String, tag: String): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val cleanTag = tag.trim().uppercase()
        if (cleanTag.isEmpty() || existing.tags.contains(cleanTag)) return existing
        val updated = existing.copy(tags = existing.tags + cleanTag)
        return saveDossier(updated, changeSummary = "Added tag: $cleanTag", origin = "TAG_EDIT")
    }

    @Synchronized
    fun removeTagFromDossier(id: String, tag: String): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        if (!existing.tags.contains(tag)) return existing
        val updated = existing.copy(tags = existing.tags - tag)
        return saveDossier(updated, changeSummary = "Removed tag: $tag", origin = "TAG_EDIT")
    }

    @Synchronized
    fun renameTagAcrossArchive(oldTag: String, newTag: String): Int {
        val cleanOld = oldTag.trim()
        val cleanNew = newTag.trim().uppercase()
        if (cleanOld.isEmpty() || cleanNew.isEmpty() || cleanOld.equals(cleanNew, ignoreCase = true)) return 0

        var modifiedCount = 0
        val targets = dossiersCache.values.filter { it.tags.any { t -> t.equals(cleanOld, ignoreCase = true) } }
        targets.forEach { dossier ->
            val updatedTags = dossier.tags.map { if (it.equals(cleanOld, ignoreCase = true)) cleanNew else it }.distinct()
            saveDossier(dossier.copy(tags = updatedTags), changeSummary = "Renamed tag '$cleanOld' to '$cleanNew'", origin = "TAG_RENAME")
            modifiedCount++
        }
        return modifiedCount
    }

    @Synchronized
    fun deleteTagAcrossArchive(tag: String): Int {
        val cleanTag = tag.trim()
        if (cleanTag.isEmpty()) return 0

        var modifiedCount = 0
        val targets = dossiersCache.values.filter { it.tags.any { t -> t.equals(cleanTag, ignoreCase = true) } }
        targets.forEach { dossier ->
            val updatedTags = dossier.tags.filterNot { it.equals(cleanTag, ignoreCase = true) }
            saveDossier(dossier.copy(tags = updatedTags), changeSummary = "Deleted tag '$cleanTag' from archive", origin = "TAG_DELETE")
            modifiedCount++
        }
        return modifiedCount
    }

    // --- Phase 12: Knowledge Graph Generation ---

    @Synchronized
    fun buildKnowledgeGraph(
        filterType: InvestigationLinkType? = null,
        connectedOnly: Boolean = false
    ): InvestigationKnowledgeGraph {
        val nodesMap = mutableMapOf<String, InvestigationGraphNode>()
        val edgesList = mutableListOf<InvestigationGraphEdge>()

        if (!connectedOnly) {
            // Add all active dossiers as primary nodes
            dossiersCache.values.forEach { dossier ->
                nodesMap[dossier.id] = InvestigationGraphNode(
                    id = dossier.id,
                    title = dossier.effectiveTitle,
                    status = dossier.status,
                    tags = dossier.tags,
                    connectionCount = 0,
                    isMissingOrDeleted = false
                )
            }
        }

        // Traverse cross-investigation links
        dossiersCache.values.forEach { sourceDossier ->
            sourceDossier.crossInvestigationLinks.forEach { link ->
                if (filterType == null || link.relationshipType == filterType) {
                    if (connectedOnly && !nodesMap.containsKey(sourceDossier.id)) {
                        nodesMap[sourceDossier.id] = InvestigationGraphNode(
                            id = sourceDossier.id,
                            title = sourceDossier.effectiveTitle,
                            status = sourceDossier.status,
                            tags = sourceDossier.tags,
                            connectionCount = 0,
                            isMissingOrDeleted = false
                        )
                    }

                    val targetDossier = dossiersCache[link.targetDossierId]
                    val targetExists = targetDossier != null

                    if (connectedOnly && targetDossier != null && !nodesMap.containsKey(targetDossier.id)) {
                        nodesMap[targetDossier.id] = InvestigationGraphNode(
                            id = targetDossier.id,
                            title = targetDossier.effectiveTitle,
                            status = targetDossier.status,
                            tags = targetDossier.tags,
                            connectionCount = 0,
                            isMissingOrDeleted = false
                        )
                    }

                    // If target missing / deleted, create placeholder node safely
                    if (!targetExists && !nodesMap.containsKey(link.targetDossierId)) {
                        nodesMap[link.targetDossierId] = InvestigationGraphNode(
                            id = link.targetDossierId,
                            title = "[Unresolved Link] ${link.targetDossierTitle}",
                            status = InvestigationStatus.FURTHER_REVIEW_NEEDED,
                            tags = emptyList(),
                            connectionCount = 0,
                            isMissingOrDeleted = true
                        )
                    }

                    edgesList.add(
                        InvestigationGraphEdge(
                            id = link.id,
                            sourceDossierId = sourceDossier.id,
                            sourceDossierTitle = sourceDossier.effectiveTitle,
                            targetDossierId = link.targetDossierId,
                            targetDossierTitle = link.targetDossierTitle,
                            relationshipType = link.relationshipType,
                            explanation = link.explanation,
                            isTargetMissing = !targetExists
                        )
                    )
                }
            }
        }

        // Update connection counts
        val counts = mutableMapOf<String, Int>()
        edgesList.forEach { edge ->
            counts[edge.sourceDossierId] = (counts[edge.sourceDossierId] ?: 0) + 1
            counts[edge.targetDossierId] = (counts[edge.targetDossierId] ?: 0) + 1
        }

        val finalNodes = nodesMap.values.map { node ->
            node.copy(connectionCount = counts[node.id] ?: 0)
        }.sortedByDescending { it.connectionCount }

        return InvestigationKnowledgeGraph(
            nodes = finalNodes,
            edges = edgesList,
            activeFilterType = filterType
        )
    }

    // Convenience aliases and mutation methods
    fun getDossierById(id: String): InvestigationDossier? = getDossier(id)

    fun createInvestigation(
        title: String,
        claim: String,
        status: InvestigationStatus = InvestigationStatus.QUESTION_CAPTURED,
        tags: List<String> = emptyList()
    ): InvestigationDossier = createNewInvestigation(title, claim, status, tags)

    fun updateDossierTitle(id: String, newTitle: String): InvestigationDossier? = renameDossier(id, newTitle)

    @Synchronized
    fun updateDossierClaimText(id: String, newClaim: String): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(originalClaimText = newClaim)
        return saveDossier(updated, origin = "PLAYER_EDIT")
    }

    @Synchronized
    fun updateDossierStatus(id: String, newStatus: InvestigationStatus): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(status = newStatus)
        return saveDossier(updated, origin = "PLAYER_EDIT")
    }

    @Synchronized
    fun updateDossierProvisionalConclusion(id: String, newConclusion: String): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val prevConclusion = existing.provisionalConclusion ?: DossierProvisionalConclusion(verdictText = newConclusion)
        val updated = existing.copy(
            provisionalConclusion = prevConclusion.copy(verdictText = newConclusion)
        )
        return saveDossier(updated, origin = "PLAYER_EDIT")
    }

    @Synchronized
    fun updateDossierUserNotes(id: String, notes: String): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(userNotes = notes)
        return saveDossier(updated, origin = "PLAYER_EDIT")
    }

    @Synchronized
    fun exportDossierJson(id: String): String? {
        val dossier = getDossier(id) ?: return null
        return handoffService.exportToJson(dossier)
    }

    @Synchronized
    fun exportDossierText(id: String): String? {
        val dossier = getDossier(id) ?: return null
        return handoffService.formatHumanReadableExport(dossier)
    }

    fun importDossierJson(json: String, duplicateMode: DuplicateResolutionMode = DuplicateResolutionMode.NEW_COPY): InvestigationDossier? {
        val res = importDossierFromJson(json, duplicateMode)
        return when (res) {
            is DossierImportResult.Success -> res.dossier
            is DossierImportResult.Error -> null
        }
    }

    fun getFilteredAndSorted(
        searchQuery: String = "",
        filter: NotebookFilter = NotebookFilter.ALL,
        sort: NotebookSort = NotebookSort.LAST_MODIFIED,
        tag: String? = null
    ): List<DossierArchiveSummary> = searchAndFilter(query = searchQuery, filter = filter, sort = sort, selectedTag = tag)

    @Synchronized
    fun updateWorkingClaim(id: String, workingClaim: String): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(workingClaimText = workingClaim.trim())
        return saveDossier(updated, origin = "PLAYER_EDIT")
    }

    @Synchronized
    fun updateSubclaims(id: String, subclaims: List<DecomposedSubclaimItem>): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(richSubclaims = subclaims)
        return saveDossier(updated, origin = "DECOMPOSITION_EDIT")
    }

    @Synchronized
    fun updateDefinedTerms(id: String, terms: List<DefinedTermItem>): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(richDefinedTerms = terms)
        return saveDossier(updated, origin = "DEFINITIONS_EDIT")
    }

    @Synchronized
    fun updateEvidenceLedger(id: String, ledger: List<EvidenceLedgerItem>): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(evidenceLedger = ledger)
        return saveDossier(updated, origin = "EVIDENCE_LEDGER_EDIT")
    }

    @Synchronized
    fun updateScriptureContexts(id: String, contexts: List<ScriptureContextItem>): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(scriptureContexts = contexts)
        return saveDossier(updated, origin = "SCRIPTURE_CONTEXT_EDIT")
    }

    @Synchronized
    fun updateArgumentMap(id: String, argumentMap: ArgumentStructureMap): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(argumentMap = argumentMap)
        return saveDossier(updated, origin = "ARGUMENT_MAP_EDIT")
    }

    @Synchronized
    fun updateSteelmanDetails(id: String, details: SteelmanCaseDetails): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(steelmanDetails = details)
        return saveDossier(updated, origin = "STEELMAN_EDIT")
    }

    @Synchronized
    fun updateCountercaseDetails(id: String, details: CountercaseDetails): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(countercaseDetails = details)
        return saveDossier(updated, origin = "COUNTERCASE_EDIT")
    }

    @Synchronized
    fun updateCompetingInterpretations(id: String, list: List<CompetingInterpretationEntry>): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(competingInterpretationsList = list)
        return saveDossier(updated, origin = "INTERPRETATIONS_EDIT")
    }

    @Synchronized
    fun updateEvidentialAssessment(id: String, assessment: EvidentialAssessmentDetails): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(evidentialAssessment = assessment)
        return saveDossier(updated, origin = "ASSESSMENT_EDIT")
    }

    @Synchronized
    fun updateFollowUpSteps(id: String, steps: List<InvestigativeFollowUpStep>): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(followUpSteps = steps)
        return saveDossier(updated, origin = "NEXT_STEPS_EDIT")
    }

    @Synchronized
    fun updateTeachItBack(id: String, teachItBack: TeachItBackSynthesis): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(teachItBack = teachItBack)
        return saveDossier(updated, origin = "TEACH_IT_BACK_EDIT")
    }

    // --- Phase 9: Source Verification & Citation Integrity ---

    @Synchronized
    fun updateSourceDiscrepancies(id: String, list: List<SourceDiscrepancyItem>): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(sourceDiscrepancies = list)
        return saveDossier(updated, origin = "DISCREPANCIES_EDIT")
    }

    @Synchronized
    fun addSourceDiscrepancy(id: String, item: SourceDiscrepancyItem): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updatedList = existing.sourceDiscrepancies + item
        val updated = existing.copy(sourceDiscrepancies = updatedList)
        return saveDossier(updated, changeSummary = "Logged source discrepancy: ${item.sourceTitle}", origin = "ADD_DISCREPANCY")
    }

    @Synchronized
    fun resolveSourceDiscrepancy(id: String, discrepancyId: String, isResolved: Boolean): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updatedList = existing.sourceDiscrepancies.map {
            if (it.id == discrepancyId) it.copy(isResolved = isResolved) else it
        }
        val updated = existing.copy(sourceDiscrepancies = updatedList)
        val statusLabel = if (isResolved) "Resolved" else "Reopened"
        return saveDossier(updated, changeSummary = "$statusLabel discrepancy $discrepancyId", origin = "RESOLVE_DISCREPANCY")
    }

    @Synchronized
    fun updateEvidenceItem(id: String, evidenceItem: EvidenceLedgerItem): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val currentLedger = existing.effectiveEvidenceLedger
        val found = currentLedger.any { it.id == evidenceItem.id }
        val updatedLedger = if (found) {
            currentLedger.map { if (it.id == evidenceItem.id) evidenceItem else it }
        } else {
            currentLedger + evidenceItem
        }
        val updated = existing.copy(evidenceLedger = updatedLedger)
        return saveDossier(updated, changeSummary = "Updated evidence item: ${evidenceItem.description}", origin = "EVIDENCE_ITEM_EDIT")
    }

    // --- Phase 11: Hermeneutical Frameworks & Multi-Tradition Comparison ---

    @Synchronized
    fun updateHermeneuticalFrameworks(id: String, frameworks: List<HermeneuticalFrameworkItem>): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(hermeneuticalFrameworks = frameworks)
        return saveDossier(updated, changeSummary = "Updated hermeneutical frameworks (${frameworks.size} records)", origin = "FRAMEWORKS_EDIT")
    }

    @Synchronized
    fun updateInterpretiveOperations(id: String, operations: List<InterpretiveOperationRecord>): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(interpretiveOperations = operations)
        return saveDossier(updated, changeSummary = "Updated interpretive operations (${operations.size} operations)", origin = "OPERATIONS_EDIT")
    }

    @Synchronized
    fun updateInterpretationComparisons(id: String, comparisons: List<InterpretationComparisonRecord>): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(interpretationComparisons = comparisons)
        return saveDossier(updated, changeSummary = "Updated interpretation comparison matrix (${comparisons.size} interpretations)", origin = "COMPARISON_MATRIX_EDIT")
    }

    @Synchronized
    fun updateCanonicalSynthesis(id: String, synthesis: CanonicalSynthesisWorkspace): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(canonicalSynthesis = synthesis)
        return saveDossier(updated, changeSummary = "Updated canonical and intertextual synthesis", origin = "CANONICAL_SYNTHESIS_EDIT")
    }

    @Synchronized
    fun updateVisualArgumentTree(id: String, tree: VisualArgumentTree): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(visualArgumentTree = tree)
        return saveDossier(updated, changeSummary = "Updated visual argument tree (${tree.nodes.size} nodes)", origin = "ARGUMENT_TREE_EDIT")
    }

    @Synchronized
    fun updateCrossInvestigationLinks(id: String, links: List<InvestigationKnowledgeLink>): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(crossInvestigationLinks = links)
        return saveDossier(updated, changeSummary = "Updated cross-investigation links (${links.size} links)", origin = "LINKS_EDIT")
    }

    @Synchronized
    fun addCrossInvestigationLink(sourceId: String, link: InvestigationKnowledgeLink): InvestigationDossier? {
        val existing = getDossier(sourceId) ?: return null
        val updatedList = existing.crossInvestigationLinks + link
        val updated = existing.copy(crossInvestigationLinks = updatedList)
        return saveDossier(updated, changeSummary = "Linked to dossier: ${link.targetDossierTitle}", origin = "ADD_LINK")
    }

    @Synchronized
    fun removeCrossInvestigationLink(sourceId: String, linkId: String): InvestigationDossier? {
        val existing = getDossier(sourceId) ?: return null
        val updatedList = existing.crossInvestigationLinks.filter { it.id != linkId }
        val updated = existing.copy(crossInvestigationLinks = updatedList)
        return saveDossier(updated, changeSummary = "Removed cross-investigation link $linkId", origin = "REMOVE_LINK")
    }

    @Synchronized
    fun updateComparativeAssessment(id: String, assessment: ComparativeAssessmentDetails): InvestigationDossier? {
        val existing = getDossier(id) ?: return null
        val updated = existing.copy(comparativeAssessment = assessment)
        return saveDossier(updated, changeSummary = "Updated comparative assessment: ${assessment.selectedStatement.label}", origin = "COMPARATIVE_ASSESSMENT_EDIT")
    }

    @Synchronized
    fun updateEntireDossier(dossier: InvestigationDossier, changeSummary: String? = null): InvestigationDossier {
        return saveDossier(dossier, changeSummary = changeSummary, origin = "WORKSPACE_SAVE")
    }

    // ========================================================================
    // PHASE 14: AI-ASSISTED INVESTIGATION PROPOSAL REVIEW LIFECYCLE
    // ========================================================================

    /**
     * Records a validated, unverified AI proposal envelope onto the dossier without altering
     * the user's claims, subclaims, evidence, or provisional conclusions.
     */
    @Synchronized
    fun recordAiProposal(
        dossierId: String,
        envelope: AiAssistedProposalEnvelope
    ): InvestigationDossier? {
        val existing = getDossier(dossierId) ?: return null
        val pendingEnvelope = envelope.copy(
            dossierId = dossierId,
            reviewState = AiProposalReviewState.PENDING_REVIEW
        )
        val updatedList = existing.aiProposals.filterNot { it.id == pendingEnvelope.id } + pendingEnvelope
        val updated = existing.copy(aiProposals = updatedList)
        return saveDossier(
            dossier = updated,
            changeSummary = "Recorded unverified AI ${pendingEnvelope.capability.label} proposal (${pendingEnvelope.providerModelIdentifier})",
            origin = "AI_PROPOSAL_RECORDED"
        )
    }

    /**
     * Commits explicitly user-selected (and optionally edited) items from an AI Claim Decomposition
     * proposal into the dossier. Never overwrites originalClaimText, workingClaimText, or
     * provisionalConclusion, and never marks AI-suggested citations as VERIFIED.
     */
    @Synchronized
    fun acceptAiClaimDecompositionItems(
        dossierId: String,
        envelopeId: String,
        selectedSubclaims: List<AiProposedSubclaim> = emptyList(),
        selectedTerms: List<AiProposedTerm> = emptyList(),
        selectedAssumptions: List<AiProposedAssumption> = emptyList(),
        selectedQuestions: List<AiProposedClarificationQuestion> = emptyList(),
        selectedCitations: List<AiProposedCitation> = emptyList(),
        editedNotes: String = "",
        wasEdited: Boolean = false
    ): InvestigationDossier? {
        val existing = getDossier(dossierId) ?: return null
        val targetEnvelope = existing.aiProposals.find { it.id == envelopeId } ?: return null
        val newlyAppliedIds = mutableListOf<String>()

        // 1. Subclaims (deduplicated by normalized wording)
        val existingSubclaimKeys = existing.richSubclaims.map { it.wording.trim().lowercase() }.toMutableSet()
        val addedSubclaims = mutableListOf<DecomposedSubclaimItem>()
        selectedSubclaims.forEach { sc ->
            val cleanWording = sc.wording.trim()
            if (cleanWording.isNotEmpty() && existingSubclaimKeys.add(cleanWording.lowercase())) {
                val safeProvenance = if (sc.provenance == DossierProvenanceType.VERIFIED_SOURCE ||
                    sc.provenance == DossierProvenanceType.PLAYER_INPUT ||
                    sc.provenance == DossierProvenanceType.GAME_FEEDBACK
                ) {
                    DossierProvenanceType.UNVERIFIED_CLAIM
                } else {
                    sc.provenance
                }
                val item = DecomposedSubclaimItem(
                    wording = cleanWording,
                    whyItMatters = sc.whyItMatters.trim(),
                    classification = sc.classification,
                    evidenceNeeded = sc.evidenceNeeded.trim(),
                    provenance = safeProvenance,
                    isAiAssistedOrigin = true,
                    isUserReviewed = true,
                    aiModelIdentifier = targetEnvelope.providerModelIdentifier
                )
                addedSubclaims.add(item)
                newlyAppliedIds.add(sc.id)
            }
        }

        // 2. Key Terms (deduplicated by normalized term)
        val existingTermKeys = existing.richDefinedTerms.map { it.term.trim().lowercase() }.toMutableSet()
        val addedTerms = mutableListOf<DefinedTermItem>()
        selectedTerms.forEach { t ->
            val cleanTerm = t.term.trim()
            if (cleanTerm.isNotEmpty() && existingTermKeys.add(cleanTerm.lowercase())) {
                val distinctionText = listOf(t.ambiguities.trim(), t.definitionsRequiringVerification.trim())
                    .filter { it.isNotEmpty() }
                    .joinToString(" | ")
                val safeProv = if (t.provenance == DossierProvenanceType.VERIFIED_SOURCE ||
                    t.provenance == DossierProvenanceType.PLAYER_INPUT ||
                    t.provenance == DossierProvenanceType.GAME_FEEDBACK
                ) {
                    DossierProvenanceType.INTERPRETATION
                } else {
                    t.provenance
                }
                addedTerms.add(
                    DefinedTermItem(
                        term = cleanTerm,
                        proposedMeaning = t.contextualMeaning.ifBlank { t.ordinaryMeaning }.trim(),
                        alternativeMeanings = t.possibleTheologicalMeanings.filter { it.isNotBlank() },
                        whyDistinctionMatters = distinctionText,
                        sourceOrProvenance = "AI Proposal (User Reviewed — Verification Required)",
                        isUnresolved = true,
                        provenance = safeProv,
                        isAiAssistedOrigin = true
                    )
                )
                newlyAppliedIds.add(t.id)
            }
        }

        // 3. Embedded Assumptions -> identifiedAssumptions + argumentMap.premises
        val existingAssumptionKeys = existing.identifiedAssumptions.map { it.content.trim().lowercase() }.toMutableSet()
        val existingPremiseKeys = existing.argumentMap.premises.map { it.statement.trim().lowercase() }.toMutableSet()
        val addedAssumptions = mutableListOf<DossierEntryItem>()
        val addedPremises = mutableListOf<ArgumentPremiseItem>()
        selectedAssumptions.forEach { a ->
            val cleanStmt = a.statement.trim()
            if (cleanStmt.isNotEmpty()) {
                if (existingAssumptionKeys.add(cleanStmt.lowercase())) {
                    val safeProv = if (a.provenance == DossierProvenanceType.VERIFIED_SOURCE ||
                        a.provenance == DossierProvenanceType.PLAYER_INPUT ||
                        a.provenance == DossierProvenanceType.GAME_FEEDBACK
                    ) {
                        DossierProvenanceType.INFERENCE
                    } else {
                        a.provenance
                    }
                    addedAssumptions.add(
                        DossierEntryItem(
                            content = cleanStmt,
                            provenance = safeProv,
                            contextNote = a.whyItMatters.trim().ifEmpty { "AI-proposed assumption (user reviewed)" },
                            isVerified = false
                        )
                    )
                }
                if (existingPremiseKeys.add(cleanStmt.lowercase())) {
                    addedPremises.add(
                        ArgumentPremiseItem(
                            statement = cleanStmt,
                            isBridgeAssumption = a.isImplicitBridge,
                            supportingReason = if (a.whyItMatters.isNotBlank()) {
                                "AI-proposed assumption (user reviewed): ${a.whyItMatters.trim()}"
                            } else {
                                "AI-proposed assumption (user reviewed)"
                            }
                        )
                    )
                }
                newlyAppliedIds.add(a.id)
            }
        }

        // 4. Questions requiring clarification -> unresolvedQuestions
        val existingQuestionKeys = existing.unresolvedQuestions.map { it.content.trim().lowercase() }.toMutableSet()
        val addedQuestions = mutableListOf<DossierEntryItem>()
        selectedQuestions.forEach { q ->
            val cleanQ = q.question.trim()
            if (cleanQ.isNotEmpty() && existingQuestionKeys.add(cleanQ.lowercase())) {
                addedQuestions.add(
                    DossierEntryItem(
                        content = cleanQ,
                        provenance = DossierProvenanceType.OPEN_QUESTION,
                        contextNote = q.whyItMatters.trim().takeIf { it.isNotEmpty() },
                        isVerified = false
                    )
                )
                newlyAppliedIds.add(q.id)
            }
        }

        // 5. Proposed citations -> evidenceLedger STRICTLY as UNVERIFIED / UNVERIFIED_CLAIM
        val existingEvidenceKeys = existing.evidenceLedger.map { it.description.trim().lowercase() }.toMutableSet()
        val addedEvidence = mutableListOf<EvidenceLedgerItem>()
        selectedCitations.forEach { c ->
            val desc = listOf(c.sourceTitle.trim(), c.passageOrLocation.trim())
                .filter { it.isNotEmpty() }
                .joinToString(" — ")
            if (desc.isNotEmpty() && existingEvidenceKeys.add(desc.lowercase())) {
                addedEvidence.add(
                    EvidenceLedgerItem(
                        description = desc,
                        sourceTitle = c.sourceTitle.trim(),
                        passageOrPageLocation = c.passageOrLocation.trim().takeIf { it.isNotEmpty() },
                        verificationStatus = EvidenceVerificationStatus.UNVERIFIED,
                        sourceAccessMethod = SourceAccessMethod.DETAILS_ENTERED_CONTENT_NOT_EXAMINED,
                        quotationContentCheck = QuotationContentCheckStatus.UNCHECKED,
                        contextCheck = ContextCheckStatus.NOT_EXAMINED,
                        claimRelevance = ClaimRelevanceLevel.RELATIONSHIP_UNCLEAR,
                        explanatoryNote = buildString {
                            append("AI-proposed citation (User Reviewed — Source & wording UNVERIFIED).")
                            if (c.proposedRelevance.isNotBlank()) {
                                append(" Proposed relevance: ").append(c.proposedRelevance.trim())
                            }
                        },
                        provenance = DossierProvenanceType.UNVERIFIED_CLAIM,
                        isUserReportedCheck = false
                    )
                )
                newlyAppliedIds.add(c.id)
            }
        }

        val nextReviewState = if (wasEdited) {
            AiProposalReviewState.ACCEPTED_WITH_EDITS
        } else {
            AiProposalReviewState.ACCEPTED
        }
        val updatedEnvelopes = existing.aiProposals.map { env ->
            if (env.id == envelopeId) {
                env.copy(
                    reviewState = nextReviewState,
                    reviewedAtEpochMs = System.currentTimeMillis(),
                    userReviewNotes = editedNotes.trim().ifEmpty { env.userReviewNotes },
                    appliedItemIds = (env.appliedItemIds + newlyAppliedIds).distinct()
                )
            } else {
                env
            }
        }

        val updated = existing.copy(
            richSubclaims = existing.richSubclaims + addedSubclaims,
            richDefinedTerms = existing.richDefinedTerms + addedTerms,
            identifiedAssumptions = existing.identifiedAssumptions + addedAssumptions,
            argumentMap = existing.argumentMap.copy(
                premises = existing.argumentMap.premises + addedPremises
            ),
            unresolvedQuestions = existing.unresolvedQuestions + addedQuestions,
            evidenceLedger = existing.evidenceLedger + addedEvidence,
            aiProposals = updatedEnvelopes
        )

        val originTag = if (wasEdited) "AI_PROPOSAL_EDITED" else "AI_PROPOSAL_ACCEPTED"
        val summary = "User reviewed & integrated ${addedSubclaims.size} subclaim(s), ${addedTerms.size} term(s), " +
            "${addedAssumptions.size} assumption(s), ${addedQuestions.size} open question(s), ${addedEvidence.size} unverified citation(s) from AI proposal"
        return saveDossier(updated, changeSummary = summary, origin = originTag)
    }

    @Synchronized
    fun rejectAiProposal(
        dossierId: String,
        envelopeId: String,
        reasonNote: String = ""
    ): InvestigationDossier? {
        val existing = getDossier(dossierId) ?: return null
        if (existing.aiProposals.none { it.id == envelopeId }) return null
        val updatedEnvelopes = existing.aiProposals.map { env ->
            if (env.id == envelopeId) {
                env.copy(
                    reviewState = AiProposalReviewState.REJECTED,
                    reviewedAtEpochMs = System.currentTimeMillis(),
                    userReviewNotes = reasonNote.trim().ifEmpty { env.userReviewNotes }
                )
            } else {
                env
            }
        }
        val updated = existing.copy(aiProposals = updatedEnvelopes)
        return saveDossier(
            dossier = updated,
            changeSummary = "User rejected AI proposal $envelopeId",
            origin = "AI_PROPOSAL_REJECTED"
        )
    }

    @Synchronized
    fun markAiProposalUnverified(
        dossierId: String,
        envelopeId: String,
        note: String = ""
    ): InvestigationDossier? {
        val existing = getDossier(dossierId) ?: return null
        if (existing.aiProposals.none { it.id == envelopeId }) return null
        val updatedEnvelopes = existing.aiProposals.map { env ->
            if (env.id == envelopeId) {
                env.copy(
                    reviewState = AiProposalReviewState.MARKED_UNVERIFIED,
                    reviewedAtEpochMs = System.currentTimeMillis(),
                    userReviewNotes = note.trim().ifEmpty { env.userReviewNotes }
                )
            } else {
                env
            }
        }
        val updated = existing.copy(aiProposals = updatedEnvelopes)
        return saveDossier(
            dossier = updated,
            changeSummary = "Marked AI proposal $envelopeId as unverified",
            origin = "AI_PROPOSAL_MARKED_UNVERIFIED"
        )
    }

    @Synchronized
    fun saveAiQuestionsAsOpenQuestions(
        dossierId: String,
        envelopeId: String,
        questionTexts: List<String>
    ): InvestigationDossier? {
        val existing = getDossier(dossierId) ?: return null
        if (existing.aiProposals.none { it.id == envelopeId }) return null
        val existingKeys = existing.unresolvedQuestions.map { it.content.trim().lowercase() }.toMutableSet()
        val newQuestions = questionTexts.mapNotNull { raw ->
            val clean = raw.trim()
            if (clean.isNotEmpty() && existingKeys.add(clean.lowercase())) {
                DossierEntryItem(
                    content = clean,
                    provenance = DossierProvenanceType.OPEN_QUESTION,
                    contextNote = "Saved from AI clarification questions (user reviewed)",
                    isVerified = false
                )
            } else {
                null
            }
        }
        val updatedEnvelopes = existing.aiProposals.map { env ->
            if (env.id == envelopeId) {
                env.copy(
                    reviewState = AiProposalReviewState.SAVED_AS_OPEN_QUESTION,
                    reviewedAtEpochMs = System.currentTimeMillis()
                )
            } else {
                env
            }
        }
        val updated = existing.copy(
            unresolvedQuestions = existing.unresolvedQuestions + newQuestions,
            aiProposals = updatedEnvelopes
        )
        return saveDossier(
            dossier = updated,
            changeSummary = "Saved ${newQuestions.size} AI clarification question(s) as Open Questions",
            origin = "AI_PROPOSAL_QUESTIONS_SAVED"
        )
    }

    @Synchronized
    fun markAiProposalClarificationRequested(
        dossierId: String,
        envelopeId: String
    ): InvestigationDossier? {
        val existing = getDossier(dossierId) ?: return null
        if (existing.aiProposals.none { it.id == envelopeId }) return null
        val updatedEnvelopes = existing.aiProposals.map { env ->
            if (env.id == envelopeId) {
                env.copy(
                    reviewState = AiProposalReviewState.CLARIFICATION_REQUESTED,
                    reviewedAtEpochMs = System.currentTimeMillis()
                )
            } else {
                env
            }
        }
        val updated = existing.copy(aiProposals = updatedEnvelopes)
        return saveDossier(
            dossier = updated,
            changeSummary = "Requested follow-up clarification on AI proposal $envelopeId",
            origin = "AI_CLARIFICATION_REQUESTED"
        )
    }

    @Synchronized
    fun saveTransferDraftAsDossier(
        draft: TransferTestDraft,
        levelNumber: Int = 12,
        feedback: FeedbackResult? = null,
        title: String? = null
    ): InvestigationDossier {
        val dossier = handoffService.prepareDossierFromTransferDraft(
            draft = draft,
            levelNumber = levelNumber,
            feedback = feedback
        )
        val withTitle = if (!title.isNullOrBlank()) {
            dossier.copy(title = title)
        } else {
            dossier
        }
        return saveDossier(withTitle, changeSummary = "Saved from Level 12 Transfer Test", origin = "TRANSFER_TEST")
    }

    // ========================================================================
    // PHASE 13: COMPLETE NOTEBOOK BACKUP, INTEGRITY & TRANSACTIONAL RESTORE
    // ========================================================================

    @Synchronized
    fun getAllDossiersSnapshot(): List<InvestigationDossier> = dossiersCache.values.toList()

    @Synchronized
    fun createBackup(
        outputFile: File,
        appVersionName: String = "1.0",
        appVersionCode: Int = 1,
        password: String? = null
    ): BackupManifest {
        return backupService.createBackup(
            dossiers = dossiersCache.values.toList(),
            outputFile = outputFile,
            appVersionName = appVersionName,
            appVersionCode = appVersionCode,
            password = password
        )
    }

    @Synchronized
    fun createBackupToStream(
        outputStream: OutputStream,
        appVersionName: String = "1.0",
        appVersionCode: Int = 1,
        password: String? = null
    ): BackupManifest {
        return backupService.createBackupToStream(
            dossiers = dossiersCache.values.toList(),
            outputStream = outputStream,
            appVersionName = appVersionName,
            appVersionCode = appVersionCode,
            password = password
        )
    }

    @Synchronized
    fun inspectBackupFile(backupFile: File, password: String? = null): BackupInspectionResult {
        return backupService.inspectBackupFile(
            backupFile = backupFile,
            existingDossierIds = dossiersCache.keys.toSet(),
            password = password
        )
    }

    @Synchronized
    fun inspectBackupStream(inputStream: InputStream, password: String? = null): BackupInspectionResult {
        return backupService.inspectBackupStream(
            inputStream = inputStream,
            existingDossierIds = dossiersCache.keys.toSet(),
            password = password
        )
    }

    /**
     * Transactionally restores a validated backup into the Berean Notebook using disk staging
     * and rollback protection so an interrupted or failing restore never leaves partial corruption.
     */
    @Synchronized
    fun restoreFromBackup(
        validated: BackupInspectionResult.Valid,
        mode: RestoreMode,
        duplicateStrategy: MergeDuplicateStrategy = MergeDuplicateStrategy.SKIP_EXISTING,
        simulateFailureAfterCount: Int? = null
    ): BackupRestoreResult {
        val originalSnapshot = dossiersCache.toMap()
        val stagedFiles = mutableListOf<Pair<String, String>>()
        var skippedDuplicates = 0
        var mergedNewCopies = 0

        try {
            // Prepare staging directory cleanly
            if (stagingDir.exists()) stagingDir.deleteRecursively()
            stagingDir.mkdirs()

            if (rollbackDir.exists()) rollbackDir.deleteRecursively()
            rollbackDir.mkdirs()

            // 1. Determine final list of dossiers to write
            val dossiersToWrite = mutableListOf<InvestigationDossier>()
            when (mode) {
                RestoreMode.REPLACE_ALL -> {
                    dossiersToWrite.addAll(validated.dossiers)
                }
                RestoreMode.MERGE_KEEP_EXISTING -> {
                    validated.dossiers.forEach { incoming ->
                        val isDuplicate = originalSnapshot.containsKey(incoming.id)
                        if (!isDuplicate) {
                            dossiersToWrite.add(incoming)
                        } else if (duplicateStrategy == MergeDuplicateStrategy.IMPORT_AS_NEW_COPY) {
                            val copyId = UUID.randomUUID().toString()
                            val history = incoming.revisionHistory.toMutableList().apply {
                                add(
                                    DossierHistoryEntry(
                                        dossierId = copyId,
                                        fieldChanged = "BACKUP_MERGE_COPY",
                                        previousValue = "Original ID: ${incoming.id}",
                                        newValue = "Imported as copy during backup merge (${validated.manifest.backupId})",
                                        changeOrigin = "BACKUP_MERGE"
                                    )
                                )
                            }
                            dossiersToWrite.add(
                                incoming.copy(
                                    id = copyId,
                                    title = "${incoming.effectiveTitle} (Backup Copy)",
                                    revisionHistory = history
                                )
                            )
                            mergedNewCopies++
                        } else {
                            skippedDuplicates++
                        }
                    }
                }
            }

            // 2. Stage all serialized payloads to stagingDir first
            dossiersToWrite.forEachIndexed { index, dossier ->
                if (simulateFailureAfterCount != null && index >= simulateFailureAfterCount) {
                    throw IllegalStateException("Simulated restore interruption during staging")
                }
                val json = handoffService.exportToJson(dossier)
                File(stagingDir, "${dossier.id}.json").writeText(json)
                stagedFiles.add(dossier.id to json)
            }

            // 3. Snapshot existing live files into rollbackDir before modifying storageDir
            storageDir.listFiles { f ->
                f.isFile && f.extension == "json" && f.name != "archive_manifest.json"
            }?.forEach { liveFile ->
                liveFile.copyTo(File(rollbackDir, liveFile.name), overwrite = true)
            }

            // 4. Apply changes atomically to storageDir and in-memory cache
            if (mode == RestoreMode.REPLACE_ALL) {
                storageDir.listFiles { f ->
                    f.isFile && (f.extension == "json" || f.extension == "bak") && f.name != "archive_manifest.json"
                }?.forEach { it.delete() }
                dossiersCache.clear()
            }

            dossiersToWrite.forEachIndexed { index, dossier ->
                if (simulateFailureAfterCount != null && index >= simulateFailureAfterCount) {
                    throw IllegalStateException("Simulated restore interruption during commit")
                }
                val stagedFile = File(stagingDir, "${dossier.id}.json")
                val targetFile = File(storageDir, "${dossier.id}.json")
                if (!stagedFile.renameTo(targetFile)) {
                    stagedFile.copyTo(targetFile, overwrite = true)
                }
                dossiersCache[dossier.id] = dossier
            }

            // 5. Refresh archive manifest & cleanup staging/rollback
            refreshSummaries()
            stagingDir.deleteRecursively()
            rollbackDir.deleteRecursively()

            return BackupRestoreResult.Success(
                restoredCount = dossiersToWrite.size,
                skippedDuplicatesCount = skippedDuplicates,
                mergedNewCopiesCount = mergedNewCopies,
                backupId = validated.manifest.backupId,
                mode = mode
            )
        } catch (_: Exception) {
            // Rollback disk and memory cleanly so Notebook is never left half-restored
            var rolledBack = false
            try {
                if (rollbackDir.exists()) {
                    storageDir.listFiles { f ->
                        f.isFile && f.extension == "json" && f.name != "archive_manifest.json"
                    }?.forEach { it.delete() }
                    rollbackDir.listFiles { f -> f.isFile && f.extension == "json" }?.forEach { bak ->
                        bak.copyTo(File(storageDir, bak.name), overwrite = true)
                    }
                    rolledBack = true
                }
            } catch (_: Exception) {
                rolledBack = false
            } finally {
                dossiersCache.clear()
                dossiersCache.putAll(originalSnapshot)
                refreshSummaries()
                stagingDir.deleteRecursively()
                rollbackDir.deleteRecursively()
            }

            return BackupRestoreResult.Failure(
                userMessage = "Restore was interrupted and rolled back safely. Your existing Berean Notebook was preserved without partial changes.",
                wasRollbackPerformed = rolledBack
            )
        }
    }
}

