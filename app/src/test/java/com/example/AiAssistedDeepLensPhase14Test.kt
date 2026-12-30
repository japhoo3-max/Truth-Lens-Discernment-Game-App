package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.*
import com.example.core.model.*
import com.example.viewmodel.TruthLensViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Phase 14: AI-Assisted Deep Lens Investigation Engine Test Suite.
 *
 * Covers:
 * - Privacy-scoped request construction & exclusion guarantees
 * - Strict schema, provenance, and epistemic validation (all rejection paths)
 * - HTTPS transport enforcement & HTTP failure modes via fake AiBackendTransport
 * - Explicit human-review lifecycle (Pending, Accept, Edit-Before-Accept, Reject, Mark Unverified, Save Questions, Clarification)
 * - ViewModel controlled workflow (Disclosure -> Confirm -> Validate -> Record)
 * - Dossier JSON persistence, Markdown export provenance, encrypted backup preservation & legacy compatibility
 * - Client secret & permission boundary audit (zero API keys, zero INTERNET permission)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiAssistedDeepLensPhase14Test {

    private lateinit var context: Context
    private lateinit var handoffService: InvestigationHandoffService
    private lateinit var gameRepository: TruthLensRepository
    private lateinit var notebookRepository: BereanNotebookRepository
    private lateinit var exportService: ResearchDocumentExportService
    private lateinit var backupService: NotebookBackupService
    private lateinit var validator: AiResponseValidator

    private val sampleClaim = "Colossians 1:15 calls Christ the firstborn of creation, which proves He was the first created being."

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "berean_notebook").deleteRecursively()
        File(context.filesDir, "berean_notebook_staging").deleteRecursively()
        File(context.filesDir, "berean_notebook_rollback").deleteRecursively()
        context.getSharedPreferences("truth_lens_prefs", Context.MODE_PRIVATE).edit().clear().commit()

        handoffService = InvestigationHandoffServiceImpl()
        gameRepository = TruthLensRepository(context)
        notebookRepository = BereanNotebookRepository(context, handoffService, gameRepository)
        exportService = ResearchDocumentExportService(handoffService)
        backupService = NotebookBackupService(handoffService)
        validator = AiResponseValidator()
    }

    private fun buildValidClaimDecompositionJson(
        echo: String = sampleClaim,
        schemaVersion: String = CURRENT_AI_SCHEMA_VERSION,
        subclaimProvenance: String = DossierProvenanceType.UNVERIFIED_CLAIM.name,
        subclaimExplicit: Boolean = true,
        citationProvenance: String = DossierProvenanceType.UNVERIFIED_CLAIM.name,
        citationDistinction: String = AiSourceDistinctionStatus.AI_PROPOSED_CITATION.name,
        duplicateSubclaims: Boolean = false
    ): String {
        val subclaimsArr = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("id", "sc-1")
                    put("wording", "Colossians 1:15 applies the Greek word prototokos ('firstborn') to Christ.")
                    put("classification", SubclaimClassification.FACTUAL.name)
                    put("isExplicitlyStated", subclaimExplicit)
                    put("whyItMatters", "Establishes the actual lexical datum present in the passage.")
                    put("evidenceNeeded", "Examine Greek text of Col 1:15 and immediate context (vv. 15-20).")
                    put("provenance", subclaimProvenance)
                    put("verificationStatus", AiVerificationStatus.UNVERIFIED_AI_PROPOSAL.name)
                }
            )
            put(
                JSONObject().apply {
                    put(
                        "wording",
                        if (duplicateSubclaims) {
                            "Colossians 1:15 applies the Greek word prototokos ('firstborn') to Christ."
                        } else {
                            "Because prototokos can mean 'first created', Christ is a created being."
                        }
                    )
                    put("classification", SubclaimClassification.INFERENTIAL.name)
                    put("isExplicitlyStated", false)
                    put("whyItMatters", "Separates lexical range from a contested inferential leap.")
                    put("evidenceNeeded", "Check lexical usage of prototokos in LXX (Ps 89:27) and Col 1:16-17.")
                    put("provenance", DossierProvenanceType.INFERENCE.name)
                    put("verificationStatus", AiVerificationStatus.NEEDS_PRIMARY_SOURCE_CHECK.name)
                }
            )
        }

        val assumptionsArr = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("id", "as-1")
                    put("statement", "Assumes 'firstborn' in Col 1:15 denotes temporal origination rather than preeminent rank.")
                    put("isImplicitBridge", true)
                    put("whyItMatters", "If prototokos conveys rank/status, the inference does not follow.")
                    put("provenance", DossierProvenanceType.INFERENCE.name)
                }
            )
        }

        val termsArr = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("id", "tm-1")
                    put("term", "prototokos (firstborn)")
                    put("ordinaryMeaning", "First child born in chronological order.")
                    put("contextualMeaning", "Heir of preeminent status or sovereign supremacy (cf. Ps 89:27).")
                    put("possibleTheologicalMeanings", JSONArray().apply {
                        put("First created creature (Arian reading)")
                        put("Preeminent sovereign heir over creation (Nicene reading)")
                    })
                    put("ambiguities", "Lexical range spans chronological priority and royal preeminence.")
                    put("definitionsRequiringVerification", "Compare Col 1:16-18 ('all things were created through him').")
                    put("provenance", DossierProvenanceType.INTERPRETATION.name)
                }
            )
        }

        val impliedArr = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("id", "ic-1")
                    put("statement", "Christ is excluded from the category of uncreated Creator.")
                    put("reasoningSummary", "Inferred from reading 'of creation' as a partitive genitive.")
                    put("provenance", DossierProvenanceType.INFERENCE.name)
                }
            )
        }

        val questionsArr = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("id", "q-1")
                    put("question", "How does Col 1:16 ('in him all things were created') constrain the meaning of v. 15?")
                    put("whyItMatters", "Tests internal coherence within the immediate paragraph.")
                    put("provenance", DossierProvenanceType.OPEN_QUESTION.name)
                }
            )
        }

        val citationsArr = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("id", "cit-1")
                    put("sourceTitle", "Epistle to the Colossians")
                    put("passageOrLocation", "Colossians 1:15-18")
                    put("proposedRelevance", "Immediate literary context governing 'firstborn' usage.")
                    put("sourceDistinction", citationDistinction)
                    put("provenance", citationProvenance)
                    put("verificationStatus", AiVerificationStatus.UNVERIFIED_AI_PROPOSAL.name)
                }
            )
        }

        val assessmentObj = JSONObject().apply {
            put("category", EvidentialAssessmentCategory.CONTESTED.name)
            put("whatAssessmentMeans", "Lexical and grammatical evidence requires evaluating immediate context.")
            put("supportingEvidence", "Temporal sense attested in birth narratives.")
            put("challengingEvidence", "Col 1:16-17 asserts agency in creating all things; Ps 89:27 uses royal rank sense.")
            put("importantAssumptions", "Partitive vs comparative/rank genitive framing.")
            put("limitations", "AI output has not verified Greek manuscripts or primary lexicons directly.")
            put("unresolvedQuestions", "Syntactical force of 'pases ktiseos'.")
            put("whatCouldChangeAssessment", "Direct examination of standard Greek lexicons and patristic exegesis.")
        }

        return JSONObject().apply {
            put("proposalId", "prop-100")
            put("schemaVersion", schemaVersion)
            put("capability", AiInvestigationCapability.CLAIM_DECOMPOSITION.name)
            put("generatedAtEpochMs", 1_700_000_123_000L)
            put("providerModelIdentifier", "gemini-2.5-pro-via-backend")
            put("originalStatementEcho", echo)
            put("mainClaim", JSONObject().apply {
                put("statement", "Christ is a created being because Colossians 1:15 calls Him 'firstborn of creation'.")
                put("explicitVsImplied", ExplicitVsImpliedKind.EXPLICITLY_STATED.name)
                put("provenance", DossierProvenanceType.UNVERIFIED_CLAIM.name)
                put("verificationStatus", AiVerificationStatus.UNVERIFIED_AI_PROPOSAL.name)
                put("rationaleSummary", "Summarizes the composite conclusion asserted by the user input.")
            })
            put("supportingClaims", subclaimsArr)
            put("embeddedAssumptions", assumptionsArr)
            put("importantTerms", termsArr)
            put("impliedConclusions", impliedArr)
            put("questionsRequiringClarification", questionsArr)
            put("proposedCitations", citationsArr)
            put("calibratedAssessmentTemplate", assessmentObj)
            put("reasoningSummary", "Decomposed the statement into explicit textual assertion, lexical assumption, and inferential conclusion.")
            put("knownLimitations", JSONArray().apply {
                put("AI has not retrieved or verified primary Greek manuscripts or lexical entries.")
                put("Theological traditions disagree on the genitive syntax in Col 1:15.")
            })
            put("unresolvedQuestions", JSONArray().apply {
                put("Verify whether 'prototokos' in Col 1:15 carries a comparative genitive sense.")
            })
            put("epistemicBoundaryNotice", "AI proposal is unverified; user must inspect Colossians 1:15-20 directly.")
        }.toString()
    }

    private class FakeTransport(
        private val handler: (String, String?, String, Int) -> AiTransportResponse
    ) : AiBackendTransport {
        var callCount: Int = 0
        var lastPayloadJson: String? = null
        var lastEndpointUrl: String? = null
        var lastAuthToken: String? = null

        override suspend fun postJson(
            endpointUrl: String,
            authToken: String?,
            requestJson: String,
            timeoutMs: Int
        ): AiTransportResponse {
            callCount++
            lastEndpointUrl = endpointUrl
            lastAuthToken = authToken
            lastPayloadJson = requestJson
            return handler(endpointUrl, authToken, requestJson, timeoutMs)
        }
    }

    // ========================================================================
    // 1. REQUEST CONSTRUCTION & PRIVACY SCOPING
    // ========================================================================

    @Test
    fun test01_requestBuilderRejectsBlankDossierIdBlankClaimAndOverlongClaim() {
        val blankDossier = AiInvestigationRequestBuilder.buildClaimDecompositionRequest("", sampleClaim)
        assertTrue(blankDossier is AiValidationResult.Invalid)

        val blankClaim = AiInvestigationRequestBuilder.buildClaimDecompositionRequest("d-1", "   ")
        assertTrue(blankClaim is AiValidationResult.Invalid)

        val tooLong = "x".repeat(AiInvestigationRequestBuilder.MAX_STATEMENT_LENGTH + 1)
        val overlong = AiInvestigationRequestBuilder.buildClaimDecompositionRequest("d-1", tooLong)
        assertTrue(overlong is AiValidationResult.Invalid)

        val valid = AiInvestigationRequestBuilder.buildClaimDecompositionRequest(
            dossierId = "d-1",
            submittedStatement = "  $sampleClaim  ",
            optionalWorkingClaim = "Working claim wording",
            optionalUserFocusQuestion = "Check prototokos assumptions"
        )
        assertTrue(valid is AiValidationResult.Valid)
        val req = (valid as AiValidationResult.Valid).value
        assertEquals(sampleClaim, req.submittedStatement)
        assertEquals("Working claim wording", req.optionalWorkingClaim)
    }

    @Test
    fun test02_privacyScopingGuaranteeExcludesNotesEvidenceHistoryAndOtherDossiers() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Secret Private Dossier",
            claimText = sampleClaim
        ).let { created ->
            notebookRepository.saveDossier(
                created.copy(
                    userNotes = "PRIVATE_SENSITIVE_JOURNAL_NOTE_DO_NOT_SEND",
                    evidenceLedger = listOf(
                        EvidenceLedgerItem(description = "PRIVATE_EVIDENCE_ENTRY_DO_NOT_SEND")
                    )
                )
            )
        }

        val service = RemoteAiInvestigationService(
            configuration = AiBackendConfiguration(endpointUrl = "https://api.example.invalid")
        )
        val disclosureResult = service.prepareClaimDecompositionDisclosure(
            dossierId = dossier.id,
            submittedStatement = dossier.effectiveWorkingClaim,
            optionalWorkingClaim = dossier.workingClaimText,
            optionalUserFocusQuestion = "Clarify bridge assumptions"
        )
        assertTrue(disclosureResult is AiValidationResult.Valid)
        val disclosure = (disclosureResult as AiValidationResult.Valid).value
        val serialized = AiInvestigationRequestBuilder.serializeRequest(disclosure.request)

        assertFalse(serialized.contains("PRIVATE_SENSITIVE_JOURNAL_NOTE_DO_NOT_SEND"))
        assertFalse(serialized.contains("PRIVATE_EVIDENCE_ENTRY_DO_NOT_SEND"))
        assertFalse(serialized.contains("revisionHistory"))
        assertFalse(serialized.contains("userNotes"))
        assertFalse(serialized.contains("evidenceLedger"))
        assertFalse(serialized.contains("password"))
        assertTrue(disclosure.excludedDataGuarantees.any { it.contains("userNotes") })
        assertTrue(disclosure.payloadBytesUtf8 > 0)
        assertTrue(disclosure.isBackendConfigured)
    }

    // ========================================================================
    // 2. STRICT RESPONSE SCHEMA & EPISTEMIC VALIDATION
    // ========================================================================

    @Test
    fun test03_validatorAcceptsWellFormedClaimDecompositionResponse() {
        val raw = buildValidClaimDecompositionJson()
        val result = validator.parseAndValidateClaimDecomposition(raw, sampleClaim)
        assertTrue(result is AiValidationResult.Valid)
        val proposal = (result as AiValidationResult.Valid).value
        assertEquals(CURRENT_AI_SCHEMA_VERSION, proposal.schemaVersion)
        assertEquals(2, proposal.supportingClaims.size)
        assertEquals(1, proposal.embeddedAssumptions.size)
        assertEquals(1, proposal.importantTerms.size)
        assertEquals(1, proposal.proposedCitations.size)
        assertEquals(AiSourceDistinctionStatus.AI_PROPOSED_CITATION, proposal.proposedCitations.first().sourceDistinction)
    }

    @Test
    fun test04_validatorRejectsEmptyMalformedUnsupportedVersionAndMissingFields() {
        assertTrue(validator.parseAndValidateClaimDecomposition("   ") is AiValidationResult.Invalid)
        assertTrue(validator.parseAndValidateClaimDecomposition("{not-json") is AiValidationResult.Invalid)
        assertTrue(
            validator.parseAndValidateClaimDecomposition(
                buildValidClaimDecompositionJson(schemaVersion = "9.9.9"),
                sampleClaim
            ) is AiValidationResult.Invalid
        )
        assertTrue(
            validator.parseAndValidateClaimDecomposition(
                buildValidClaimDecompositionJson(echo = "Completely different claim"),
                sampleClaim
            ) is AiValidationResult.Invalid
        )

        val missingLimitations = JSONObject(buildValidClaimDecompositionJson()).apply {
            put("knownLimitations", JSONArray())
        }.toString()
        assertTrue(validator.parseAndValidateClaimDecomposition(missingLimitations, sampleClaim) is AiValidationResult.Invalid)
    }

    @Test
    fun test05_validatorRejectsForbiddenProvenanceInferenceAsExplicitAndCitationSelfAuth() {
        // Forbidden VERIFIED_SOURCE on subclaim
        val verifiedSubclaim = buildValidClaimDecompositionJson(
            subclaimProvenance = DossierProvenanceType.VERIFIED_SOURCE.name
        )
        val res1 = validator.parseAndValidateClaimDecomposition(verifiedSubclaim, sampleClaim)
        assertTrue(res1 is AiValidationResult.Invalid)

        // Inference marked explicitly stated
        val inferenceAsExplicit = buildValidClaimDecompositionJson(
            subclaimProvenance = DossierProvenanceType.INFERENCE.name,
            subclaimExplicit = true
        )
        val res2 = validator.parseAndValidateClaimDecomposition(inferenceAsExplicit, sampleClaim)
        assertTrue(res2 is AiValidationResult.Invalid)

        // Citation claiming RETRIEVED_AND_EXAMINED_SOURCE
        val citationSelfAuth = buildValidClaimDecompositionJson(
            citationDistinction = AiSourceDistinctionStatus.RETRIEVED_AND_EXAMINED_SOURCE.name
        )
        val res3 = validator.parseAndValidateClaimDecomposition(citationSelfAuth, sampleClaim)
        assertTrue(res3 is AiValidationResult.Invalid)

        // Citation claiming VERIFIED_SOURCE provenance
        val citationVerifiedProv = buildValidClaimDecompositionJson(
            citationProvenance = DossierProvenanceType.VERIFIED_SOURCE.name
        )
        val res4 = validator.parseAndValidateClaimDecomposition(citationVerifiedProv, sampleClaim)
        assertTrue(res4 is AiValidationResult.Invalid)

        // Duplicate subclaims
        val dupSubclaims = buildValidClaimDecompositionJson(duplicateSubclaims = true)
        val res5 = validator.parseAndValidateClaimDecomposition(dupSubclaims, sampleClaim)
        assertTrue(res5 is AiValidationResult.Invalid)
    }

    // ========================================================================
    // 3. TRANSPORT, HTTPS & HTTP FAILURE MODES
    // ========================================================================

    @Test
    fun test06_unconfiguredBackendReturnsHonestUnavailableWithoutMutatingDossier() = runBlocking {
        val service = RemoteAiInvestigationService(configuration = AiBackendConfiguration(endpointUrl = null))
        assertFalse(service.isBackendConfigured())

        val req = AiClaimDecompositionRequest(dossierId = "d-1", submittedStatement = sampleClaim)
        val result = service.requestClaimDecomposition(req)
        assertTrue(result is AiServiceResult.Unavailable)
        val unavail = result as AiServiceResult.Unavailable
        assertEquals(AiServiceFailureReason.BACKEND_NOT_CONFIGURED, unavail.reason)
        assertTrue(unavail.userMessage.contains("does not embed a Gemini API key"))
    }

    @Test
    fun test07_transportFailureModesHandledCleanly() = runBlocking {
        val req = AiClaimDecompositionRequest(dossierId = "d-1", submittedStatement = sampleClaim)
        val config = AiBackendConfiguration(
            endpointUrl = "https://backend.truthlens.example",
            authTokenProvider = { "test-session-jwt" }
        )

        val networkErr = RemoteAiInvestigationService(
            config,
            FakeTransport { _, _, _, _ -> throw IOException("No network") }
        ).requestClaimDecomposition(req)
        assertEquals(AiServiceFailureReason.OFFLINE_OR_NETWORK_ERROR, (networkErr as AiServiceResult.Unavailable).reason)

        val timeoutErr = RemoteAiInvestigationService(
            config,
            FakeTransport { _, _, _, _ -> throw SocketTimeoutException("Timed out") }
        ).requestClaimDecomposition(req)
        assertEquals(AiServiceFailureReason.TIMEOUT, (timeoutErr as AiServiceResult.Unavailable).reason)

        val authErr = RemoteAiInvestigationService(
            config,
            FakeTransport { _, _, _, _ -> AiTransportResponse(401, "Unauthorized") }
        ).requestClaimDecomposition(req)
        assertEquals(AiServiceFailureReason.AUTHENTICATION_FAILED, (authErr as AiServiceResult.Unavailable).reason)

        val rateErr = RemoteAiInvestigationService(
            config,
            FakeTransport { _, _, _, _ -> AiTransportResponse(429, "Too Many Requests") }
        ).requestClaimDecomposition(req)
        assertEquals(AiServiceFailureReason.RATE_LIMITED, (rateErr as AiServiceResult.Unavailable).reason)

        val serverErr = RemoteAiInvestigationService(
            config,
            FakeTransport { _, _, _, _ -> AiTransportResponse(503, "Service Unavailable") }
        ).requestClaimDecomposition(req)
        assertEquals(AiServiceFailureReason.SERVER_ERROR, (serverErr as AiServiceResult.Unavailable).reason)

        val emptyBody = RemoteAiInvestigationService(
            config,
            FakeTransport { _, _, _, _ -> AiTransportResponse(200, "   ") }
        ).requestClaimDecomposition(req)
        assertEquals(AiServiceFailureReason.EMPTY_RESPONSE, (emptyBody as AiServiceResult.Unavailable).reason)
    }

    @Test
    fun test08_httpTransportEnforcesHttpsExceptLocalhost() = runBlocking {
        val insecureConfig = AiBackendConfiguration(endpointUrl = "http://remote-insecure.example.com")
        val service = RemoteAiInvestigationService(insecureConfig, HttpAiBackendTransport())
        val req = AiClaimDecompositionRequest(dossierId = "d-1", submittedStatement = sampleClaim)
        val result = service.requestClaimDecomposition(req)
        assertTrue(result is AiServiceResult.Unavailable)
        assertEquals(AiServiceFailureReason.INVALID_REQUEST, (result as AiServiceResult.Unavailable).reason)
        assertTrue(result.userMessage.contains("HTTPS"))
    }

    // ========================================================================
    // 4. HUMAN-REVIEW WORKFLOW & PROVENANCE INTEGRITY IN REPOSITORY
    // ========================================================================

    @Test
    fun test09_humanReviewWorkflowRequiresExplicitApprovalAndPreservesProvenance() {
        val dossier = notebookRepository.createNewInvestigation(
            title = "Colossians 1:15 Investigation",
            claimText = sampleClaim
        ).let { created ->
            notebookRepository.updateDossierProvisionalConclusion(created.id, "Provisional: User holds judgment pending lexical check.")!!
        }

        val parsed = (validator.parseAndValidateClaimDecomposition(buildValidClaimDecompositionJson(), sampleClaim)
            as AiValidationResult.Valid).value
        val envelope = AiAssistedProposalEnvelope(
            dossierId = dossier.id,
            providerModelIdentifier = parsed.providerModelIdentifier,
            submittedInput = sampleClaim,
            proposal = parsed
        )

        // Step A: Recording proposal must NOT auto-modify subclaims, terms, ledger, or conclusion
        val afterRecord = notebookRepository.recordAiProposal(dossier.id, envelope)!!
        assertEquals(1, afterRecord.aiProposals.size)
        assertEquals(AiProposalReviewState.PENDING_REVIEW, afterRecord.aiProposals.first().reviewState)
        assertTrue(afterRecord.richSubclaims.isEmpty())
        assertTrue(afterRecord.richDefinedTerms.isEmpty())
        assertTrue(afterRecord.evidenceLedger.isEmpty())
        assertEquals(sampleClaim, afterRecord.originalClaimText)
        assertEquals("Provisional: User holds judgment pending lexical check.", afterRecord.provisionalConclusion?.verdictText)

        // Step B: User edits wording and accepts selected items (including a proposed citation)
        val editedSubclaim = parsed.supportingClaims.first().copy(
            wording = "User-refined: Col 1:15 uses 'prototokos' (firstborn) in relation to all creation."
        )
        val afterAccept = notebookRepository.acceptAiClaimDecompositionItems(
            dossierId = dossier.id,
            envelopeId = envelope.id,
            selectedSubclaims = listOf(editedSubclaim),
            selectedTerms = parsed.importantTerms,
            selectedAssumptions = parsed.embeddedAssumptions,
            selectedQuestions = parsed.questionsRequiringClarification,
            selectedCitations = parsed.proposedCitations,
            editedNotes = "Refined lexical scope before adding",
            wasEdited = true
        )!!

        assertEquals(AiProposalReviewState.ACCEPTED_WITH_EDITS, afterAccept.aiProposals.first().reviewState)
        assertEquals(1, afterAccept.richSubclaims.size)
        val committedSubclaim = afterAccept.richSubclaims.first()
        assertTrue(committedSubclaim.isAiAssistedOrigin)
        assertTrue(committedSubclaim.isUserReviewed)
        assertTrue(committedSubclaim.wording.startsWith("User-refined:"))
        assertEquals(DossierProvenanceType.UNVERIFIED_CLAIM, committedSubclaim.provenance)

        // Terms added as unresolved requiring verification
        assertEquals(1, afterAccept.richDefinedTerms.size)
        assertTrue(afterAccept.richDefinedTerms.first().isAiAssistedOrigin)
        assertTrue(afterAccept.richDefinedTerms.first().isUnresolved)

        // Assumptions added to both identifiedAssumptions and argumentMap.premises
        assertEquals(1, afterAccept.identifiedAssumptions.size)
        assertEquals(1, afterAccept.argumentMap.premises.size)
        assertTrue(afterAccept.argumentMap.premises.first().isBridgeAssumption)

        // Citation committed STRICTLY as UNVERIFIED and UNVERIFIED_CLAIM
        assertEquals(1, afterAccept.evidenceLedger.size)
        val committedCitation = afterAccept.evidenceLedger.first()
        assertEquals(EvidenceVerificationStatus.UNVERIFIED, committedCitation.verificationStatus)
        assertEquals(DossierProvenanceType.UNVERIFIED_CLAIM, committedCitation.provenance)
        assertEquals(SourceAccessMethod.DETAILS_ENTERED_CONTENT_NOT_EXAMINED, committedCitation.sourceAccessMethod)
        assertFalse(committedCitation.isUserReportedCheck)

        // Original claim & provisional conclusion NEVER overwritten
        assertEquals(sampleClaim, afterAccept.originalClaimText)
        assertEquals("Provisional: User holds judgment pending lexical check.", afterAccept.provisionalConclusion?.verdictText)
        assertTrue(afterAccept.revisionHistory.any { it.changeOrigin == "AI_PROPOSAL_EDITED" })
    }

    @Test
    fun test10_rejectAndSaveOpenQuestionsAndMarkUnverifiedPreserveDossierIntegrity() {
        val dossier = notebookRepository.createNewInvestigation("Test Reject", sampleClaim)
        val parsed = (validator.parseAndValidateClaimDecomposition(buildValidClaimDecompositionJson(), sampleClaim)
            as AiValidationResult.Valid).value
        val env = AiAssistedProposalEnvelope(
            dossierId = dossier.id,
            submittedInput = sampleClaim,
            proposal = parsed
        )
        notebookRepository.recordAiProposal(dossier.id, env)

        val afterReject = notebookRepository.rejectAiProposal(dossier.id, env.id, "Not helpful")!!
        assertEquals(AiProposalReviewState.REJECTED, afterReject.aiProposals.first().reviewState)
        assertTrue(afterReject.richSubclaims.isEmpty())
        assertTrue(afterReject.evidenceLedger.isEmpty())

        val afterQuestions = notebookRepository.saveAiQuestionsAsOpenQuestions(
            dossier.id,
            env.id,
            listOf("What does Col 1:16-17 imply about 'prototokos'?")
        )!!
        assertEquals(AiProposalReviewState.SAVED_AS_OPEN_QUESTION, afterQuestions.aiProposals.first().reviewState)
        assertEquals(1, afterQuestions.unresolvedQuestions.size)
        assertEquals(DossierProvenanceType.OPEN_QUESTION, afterQuestions.unresolvedQuestions.first().provenance)

        val afterUnverified = notebookRepository.markAiProposalUnverified(dossier.id, env.id)!!
        assertEquals(AiProposalReviewState.MARKED_UNVERIFIED, afterUnverified.aiProposals.first().reviewState)
    }

    // ========================================================================
    // 5. VIEWMODEL CONTROLLED WORKFLOW
    // ========================================================================

    @Test
    fun test11_viewModelControlledWorkflowDisclosureToProposalAndErrorHandling() = runBlocking {
        val vm = TruthLensViewModel(ApplicationProvider.getApplicationContext())
        vm.createNewInvestigation("VM Phase 14 Test", sampleClaim)
        val dossierId = vm.uiState.value.currentDossier!!.id

        val transport = FakeTransport { _, _, _, _ ->
            AiTransportResponse(200, buildValidClaimDecompositionJson())
        }
        val configuredService = RemoteAiInvestigationService(
            configuration = AiBackendConfiguration(
                endpointUrl = "https://backend.truthlens.example",
                authTokenProvider = { "token-abc" }
            ),
            transport = transport
        )
        vm.setAiInvestigationServiceForTesting(configuredService)
        assertTrue(vm.uiState.value.isAiBackendConfigured)

        // Step 1: Prepare opens Privacy Disclosure without calling transport
        vm.prepareAiClaimDecomposition(focusQuestion = "Analyze bridge assumption")
        assertNotNull(vm.uiState.value.pendingAiDisclosure)
        assertEquals(0, transport.callCount)

        // Step 2: Confirm submits via backend and records PENDING_REVIEW proposal
        vm.confirmAndSubmitAiClaimDecomposition()
        val mainLooperShadow = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
        val deadline = System.currentTimeMillis() + 5_000
        while ((vm.uiState.value.isAiRequestInProgress || vm.uiState.value.currentDossier!!.aiProposals.isEmpty()) &&
            System.currentTimeMillis() < deadline
        ) {
            mainLooperShadow.idle()
            kotlinx.coroutines.delay(25)
        }
        mainLooperShadow.idle()

        assertEquals(1, transport.callCount)
        assertEquals("https://backend.truthlens.example/v1/investigations/claim-decomposition", transport.lastEndpointUrl)
        assertEquals("token-abc", transport.lastAuthToken)
        val updatedDossier = vm.uiState.value.currentDossier!!
        assertEquals(dossierId, updatedDossier.id)
        assertEquals(1, updatedDossier.aiProposals.size)
        val recordedEnv = updatedDossier.aiProposals.first()
        assertEquals(AiProposalReviewState.PENDING_REVIEW, recordedEnv.reviewState)

        // Step 2b: Clarification request updates state and prepares focused disclosure
        vm.requestAiProposalClarification(recordedEnv.id, "Check Col 1:16 syntax")
        assertEquals(AiProposalReviewState.CLARIFICATION_REQUESTED, vm.uiState.value.currentDossier!!.aiProposals.first().reviewState)
        assertEquals("Check Col 1:16 syntax", vm.uiState.value.pendingAiDisclosure?.request?.optionalUserFocusQuestion)
        vm.dismissAiDisclosure()

        // Step 3: Failed backend response preserves dossier and surfaces validation error
        val failingService = RemoteAiInvestigationService(
            configuration = AiBackendConfiguration(endpointUrl = "https://backend.truthlens.example"),
            transport = FakeTransport { _, _, _, _ ->
                AiTransportResponse(
                    200,
                    buildValidClaimDecompositionJson(citationDistinction = AiSourceDistinctionStatus.RETRIEVED_AND_EXAMINED_SOURCE.name)
                )
            }
        )
        vm.setAiInvestigationServiceForTesting(failingService)
        vm.prepareAiClaimDecomposition()
        vm.confirmAndSubmitAiClaimDecomposition()
        val deadline2 = System.currentTimeMillis() + 5_000
        while ((vm.uiState.value.isAiRequestInProgress || vm.uiState.value.aiErrorMessage == null) &&
            System.currentTimeMillis() < deadline2
        ) {
            mainLooperShadow.idle()
            kotlinx.coroutines.delay(25)
        }
        mainLooperShadow.idle()

        assertNotNull(vm.uiState.value.aiErrorMessage)
        assertTrue(vm.uiState.value.aiErrorIssues.isNotEmpty())
        assertEquals(1, vm.uiState.value.currentDossier!!.aiProposals.size)
    }

    // ========================================================================
    // 6. PERSISTENCE, EXPORT, BACKUP & LEGACY COMPATIBILITY
    // ========================================================================

    @Test
    fun test12_jsonExportImportMarkdownAndEncryptedBackupPreserveAiProvenance() {
        val dossier = notebookRepository.createNewInvestigation("Portability AI Test", sampleClaim)
        val parsed = (validator.parseAndValidateClaimDecomposition(buildValidClaimDecompositionJson(), sampleClaim)
            as AiValidationResult.Valid).value
        val env = AiAssistedProposalEnvelope(
            dossierId = dossier.id,
            submittedInput = sampleClaim,
            proposal = parsed
        )
        notebookRepository.recordAiProposal(dossier.id, env)
        val committed = notebookRepository.acceptAiClaimDecompositionItems(
            dossierId = dossier.id,
            envelopeId = env.id,
            selectedSubclaims = parsed.supportingClaims,
            selectedTerms = parsed.importantTerms
        )!!

        // Reload from disk JSON
        val exportedJson = handoffService.exportToJson(committed)
        val reimported = handoffService.importFromJson(exportedJson)
        assertNotNull(reimported)
        assertEquals(1, reimported!!.aiProposals.size)
        assertEquals(AiProposalReviewState.ACCEPTED, reimported.aiProposals.first().reviewState)
        assertTrue(reimported.richSubclaims.all { it.isAiAssistedOrigin && it.isUserReviewed })
        assertTrue(reimported.richDefinedTerms.all { it.isAiAssistedOrigin })

        // Human-readable & Markdown exports tag AI provenance
        val textExport = handoffService.formatHumanReadableExport(reimported)
        assertTrue(textExport.contains("23. AI-ASSISTED PROPOSALS & REVIEW AUDIT"))
        val markdown = exportService.generateInvestigationMarkdown(reimported)
        assertTrue(markdown.contains("AI PROPOSAL — USER REVIEWED"))
        assertTrue(markdown.contains("12. AI-ASSISTED PROPOSAL AUDIT LOG"))

        // Encrypted .truthlensbackup archive preserves AI proposals cleanly
        val backupFile = File(context.cacheDir, "phase14_test.truthlensbackup")
        backupService.createBackup(listOf(reimported), backupFile, password = "StrongPassphrase!14")
        val inspection = backupService.inspectBackupFile(backupFile, emptySet(), password = "StrongPassphrase!14")
        assertTrue(inspection is BackupInspectionResult.Valid)
        val restored = (inspection as BackupInspectionResult.Valid).dossiers.first()
        assertEquals(1, restored.aiProposals.size)
        assertEquals(env.id, restored.aiProposals.first().id)
        backupFile.delete()

        // Legacy Phase 6-13 JSON without aiProposals imports seamlessly
        val legacyObj = JSONObject(exportedJson).apply { remove("aiProposals") }
        val legacyDossier = handoffService.importFromJson(legacyObj.toString())
        assertNotNull(legacyDossier)
        assertTrue(legacyDossier!!.aiProposals.isEmpty())
    }

    // ========================================================================
    // 7. CLIENT SECRET & PERMISSION BOUNDARY AUDIT
    // ========================================================================

    @Test
    fun test13_noClientApiKeyAndNoInternetPermissionInManifest() {
        // Default configuration must be unconfigured and contain no embedded secret
        val defaultService = RemoteAiInvestigationService()
        assertFalse(defaultService.isBackendConfigured())
        assertTrue(defaultService.getBackendContractSpec().securityRequirements.any {
            it.contains("Backend owns Gemini API key exclusively")
        })

        // Verify AndroidManifest does not declare INTERNET or storage permissions
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val permissions = (pkgInfo.requestedPermissions ?: emptyArray()).toSet()
        assertFalse("Client must not hold INTERNET permission while no backend is deployed", permissions.contains("android.permission.INTERNET"))
        assertFalse(permissions.contains("android.permission.READ_EXTERNAL_STORAGE"))
        assertFalse(permissions.contains("android.permission.WRITE_EXTERNAL_STORAGE"))
    }
}
