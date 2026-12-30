package com.example

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.*
import com.example.core.model.*
import com.example.viewmodel.TruthLensViewModel
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Phase 14.1: Controlled Backend Integration, Authentication Lifecycle, Versioning & Failure Recovery Tests.
 *
 * Uses a real JVM loopback `com.sun.net.httpserver.HttpServer` on `127.0.0.1` paired with
 * the production `HttpAiBackendTransport`, `RemoteAiInvestigationService`, `TruthLensViewModel`,
 * `BereanNotebookRepository`, and export/backup services.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiBackendIntegrationPhase14_1Test {

    private lateinit var context: Context
    private lateinit var handoffService: InvestigationHandoffService
    private lateinit var gameRepository: TruthLensRepository
    private lateinit var notebookRepository: BereanNotebookRepository
    private lateinit var exportService: ResearchDocumentExportService
    private lateinit var backupService: NotebookBackupService
    private lateinit var validator: AiResponseValidator

    private val sampleClaim =
        "Romans 3:28 teaches that justification is by faith apart from works of the law."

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

    private fun buildVersionedBackendPayloadJson(
        echo: String = sampleClaim,
        includePhase14_1Metadata: Boolean = true,
        sourceDistinction: String = AiSourceDistinctionStatus.AI_PROPOSED_CITATION.name,
        mainProvenance: String = DossierProvenanceType.UNVERIFIED_CLAIM.name
    ): String {
        val obj = JSONObject().apply {
            put("proposalId", "prop-141-test")
            put("schemaVersion", CURRENT_AI_SCHEMA_VERSION)
            if (includePhase14_1Metadata) {
                put("requestSchemaVersion", CURRENT_AI_SCHEMA_VERSION)
                put("responseSchemaVersion", CURRENT_AI_SCHEMA_VERSION)
                put("modelProvider", "google-gemini")
                put("providerModelIdentifier", "gemini-2.5-flash")
                put("modelVersion", "gemini-2.5-flash-001")
                put("backendVersion", "14.1.0")
                put("promptVersion", "claim-decomp-v1.0.0")
            } else {
                put("providerModelIdentifier", "legacy-phase14-model")
            }
            put("capability", AiInvestigationCapability.CLAIM_DECOMPOSITION.name)
            put("generatedAtEpochMs", 1_700_100_000_000L)
            put("originalStatementEcho", echo)
            put("mainClaim", JSONObject().apply {
                put("statement", "Justification is received through faith apart from works of the law (Rom 3:28).")
                put("explicitVsImplied", ExplicitVsImpliedKind.EXPLICITLY_STATED.name)
                put("provenance", mainProvenance)
                put("verificationStatus", AiVerificationStatus.UNVERIFIED_AI_PROPOSAL.name)
                put("rationaleSummary", "Reflects the primary assertion in the submitted statement.")
            })
            put("supportingClaims", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "sc-1")
                    put("wording", "Romans 3:28 explicitly contrasts 'faith' and 'works of the law'.")
                    put("classification", SubclaimClassification.FACTUAL.name)
                    put("isExplicitlyStated", true)
                    put("whyItMatters", "Identifies core lexical terms in the text.")
                    put("evidenceNeeded", "Check Greek text and context of Romans 3:21-31.")
                    put("provenance", DossierProvenanceType.UNVERIFIED_CLAIM.name)
                    put("verificationStatus", AiVerificationStatus.UNVERIFIED_AI_PROPOSAL.name)
                })
            })
            put("embeddedAssumptions", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "as-1")
                    put("statement", "Assumes a specific definition of 'works of the law' across Paul's letters.")
                    put("isImplicitBridge", true)
                    put("whyItMatters", "Different Second Temple Judaism hypotheses interpret this phrase differently.")
                    put("provenance", DossierProvenanceType.INFERENCE.name)
                })
            })
            put("importantTerms", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "tm-1")
                    put("term", "dikaiousthai (justified)")
                    put("ordinaryMeaning", "Declared righteous / acquitted.")
                    put("contextualMeaning", "Pauline forensic and covenantal usage in Romans 3.")
                    put("possibleTheologicalMeanings", JSONArray().apply {
                        put("Forensic imputation")
                        put("Covenantal status declaration")
                    })
                    put("ambiguities", "Forensic vs transformative nuances debated across traditions.")
                    put("definitionsRequiringVerification", "Examine Romans 3-4 alongside James 2.")
                    put("provenance", DossierProvenanceType.INTERPRETATION.name)
                })
            })
            put("impliedConclusions", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "ic-1")
                    put("statement", "No human moral achievement merits justification.")
                    put("reasoningSummary", "Inferred from 'apart from works of the law'.")
                    put("provenance", DossierProvenanceType.INFERENCE.name)
                })
            })
            put("questionsRequiringClarification", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "q-1")
                    put("question", "How does Romans 3:28 harmonize with James 2:24?")
                    put("whyItMatters", "Clarifies semantic scope of 'faith' and 'works'.")
                    put("provenance", DossierProvenanceType.OPEN_QUESTION.name)
                })
            })
            put("proposedCitations", JSONArray().apply {
                put(JSONObject().apply {
                    put("id", "cit-1")
                    put("sourceTitle", "Epistle to the Romans")
                    put("passageOrLocation", "Romans 3:21-31")
                    put("proposedRelevance", "Immediate argument context for v. 28.")
                    put("sourceDistinction", sourceDistinction)
                    put("provenance", DossierProvenanceType.UNVERIFIED_CLAIM.name)
                    put("verificationStatus", AiVerificationStatus.UNVERIFIED_AI_PROPOSAL.name)
                })
            })
            put("reasoningSummary", "Separates explicit Pauline wording from contested theological inferences.")
            put("knownLimitations", JSONArray().apply {
                put("AI proposal has not verified external Greek texts or commentaries.")
            })
            put("unresolvedQuestions", JSONArray().apply {
                put("Does 'works of the law' denote boundary markers or all moral obedience?")
            })
            put(
                "epistemicBoundaryNotice",
                "Unverified AI proposal. Independent personal verification is required."
            )
        }
        return obj.toString()
    }

    private fun startLoopbackServer(
        handler: (method: String, path: String, authHeader: String?, body: String) -> Pair<Int, String>
    ): Pair<HttpServer, String> {
        val server = HttpServer.create(InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0)
        server.executor = Executors.newCachedThreadPool()
        server.createContext("/") { exchange ->
            val reqBody = exchange.requestBody.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val authHeader = exchange.requestHeaders.getFirst("Authorization")
            val (status, respBody) = handler(exchange.requestMethod, exchange.requestURI.path, authHeader, reqBody)
            val bytes = respBody.toByteArray(Charsets.UTF_8)
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(status, if (bytes.isEmpty()) -1 else bytes.size.toLong())
            if (bytes.isNotEmpty()) {
                exchange.responseBody.use { it.write(bytes) }
            } else {
                exchange.responseBody.close()
            }
        }
        server.start()
        val url = "http://127.0.0.1:${server.address.port}"
        return server to url
    }

    @Test
    fun test01_loopbackHttpEndToEndPersistsPartIXVersioningAndExportsWithoutSecrets(): Unit = runBlocking {
        val capturedAuth = AtomicReference<String?>()
        val capturedBody = AtomicReference<String?>()
        val (server, baseUrl) = startLoopbackServer { _, path, authHeader, body ->
            assertEquals("/v1/investigations/claim-decomposition", path)
            capturedAuth.set(authHeader)
            capturedBody.set(body)
            200 to buildVersionedBackendPayloadJson()
        }

        try {
            val secretToken = "ephemeral-jwt-token-must-never-leak-into-exports"
            val vm = TruthLensViewModel(ApplicationProvider.getApplicationContext())
            vm.createNewInvestigation("Romans 3:28 Loopback Test", sampleClaim)
            val createdId = vm.uiState.value.currentDossier!!.id
            vm.updateDossierUserNotes("PRIVATE_USER_NOTES_DO_NOT_SEND")
            vm.updateDossierProvisionalConclusion("Provisional user verdict stays intact.")

            val service = RemoteAiInvestigationService(
                configuration = AiBackendConfiguration(
                    endpointUrl = baseUrl,
                    authTokenProvider = { secretToken }
                ),
                transport = HttpAiBackendTransport()
            )
            vm.setAiInvestigationServiceForTesting(service)

            vm.prepareAiClaimDecomposition(focusQuestion = "Analyze 'works of the law'")
            val disclosure = vm.uiState.value.pendingAiDisclosure
            assertNotNull(disclosure)
            assertTrue(disclosure!!.isBackendConfigured)
            assertTrue(disclosure.isSessionAuthenticated)

            vm.confirmAndSubmitAiClaimDecomposition()
            val mainLooperShadow = Shadows.shadowOf(Looper.getMainLooper())
            val deadline = System.currentTimeMillis() + 5_000
            while ((vm.uiState.value.isAiRequestInProgress || vm.uiState.value.currentDossier!!.aiProposals.isEmpty()) &&
                System.currentTimeMillis() < deadline
            ) {
                mainLooperShadow.idle()
                delay(25)
            }
            mainLooperShadow.idle()

            // Verify HTTP wire payload strictly excluded userNotes and sent Bearer header
            assertEquals("Bearer $secretToken", capturedAuth.get())
            val sentJson = JSONObject(capturedBody.get()!!)
            assertFalse(sentJson.has("userNotes"))
            assertFalse(capturedBody.get()!!.contains("PRIVATE_USER_NOTES_DO_NOT_SEND"))
            assertEquals(CURRENT_AI_SCHEMA_VERSION, sentJson.getString("schemaVersion"))

            // Verify Part IX versioning fields persisted on envelope and proposal
            val dossier = vm.uiState.value.currentDossier!!
            assertEquals(createdId, dossier.id)
            assertEquals(1, dossier.aiProposals.size)
            val env = dossier.aiProposals.first()
            assertEquals("google-gemini", env.modelProvider)
            assertEquals("gemini-2.5-flash", env.providerModelIdentifier)
            assertEquals("gemini-2.5-flash-001", env.modelVersion)
            assertEquals("14.1.0", env.backendVersion)
            assertEquals("claim-decomp-v1.0.0", env.promptVersion)
            assertEquals(CURRENT_AI_SCHEMA_VERSION, env.requestSchemaVersion)
            assertEquals(CURRENT_AI_SCHEMA_VERSION, env.responseSchemaVersion)
            assertEquals(AiProposalReviewState.PENDING_REVIEW, env.reviewState)
            assertEquals("Provisional user verdict stays intact.", dossier.provisionalConclusion?.verdictText)

            // Verify JSON export/import roundtrip preserves Part IX fields and NEVER contains auth token
            val exportedJson = handoffService.exportToJson(dossier)
            assertFalse(exportedJson.contains(secretToken))
            val reimported = handoffService.importFromJson(exportedJson)!!
            assertEquals("google-gemini", reimported.aiProposals.first().modelProvider)
            assertEquals("14.1.0", reimported.aiProposals.first().backendVersion)
            assertEquals("claim-decomp-v1.0.0", reimported.aiProposals.first().promptVersion)
            assertEquals("gemini-2.5-flash-001", reimported.aiProposals.first().modelVersion)

            // Verify Human-Readable Section 23 & Markdown Section 12 include versioning provenance
            val textExport = handoffService.formatHumanReadableExport(reimported)
            assertTrue(textExport.contains("Provider: google-gemini"))
            assertTrue(textExport.contains("Backend: 14.1.0"))
            assertTrue(textExport.contains("Prompt: claim-decomp-v1.0.0"))
            assertFalse(textExport.contains(secretToken))

            val markdown = exportService.generateInvestigationMarkdown(reimported)
            assertTrue(markdown.contains("google-gemini"))
            assertTrue(markdown.contains("Backend: 14.1.0"))
            assertTrue(markdown.contains("Prompt: claim-decomp-v1.0.0"))
            assertFalse(markdown.contains(secretToken))

            // Verify encrypted .truthlensbackup preserves Part IX metadata cleanly
            val backupFile = File(context.cacheDir, "phase14_1_test.truthlensbackup")
            backupService.createBackup(listOf(reimported), backupFile, password = "BackupPassword!141")
            val inspected = backupService.inspectBackupFile(backupFile, emptySet(), "BackupPassword!141")
            assertTrue(inspected is BackupInspectionResult.Valid)
            val restored = (inspected as BackupInspectionResult.Valid).dossiers.first()
            assertEquals("14.1.0", restored.aiProposals.first().backendVersion)
            assertEquals("claim-decomp-v1.0.0", restored.aiProposals.first().promptVersion)
            backupFile.delete()

            // Verify legacy Phase 14 payload without Part IX fields still parses gracefully
            val legacyProposalResult = validator.parseAndValidateClaimDecomposition(
                buildVersionedBackendPayloadJson(includePhase14_1Metadata = false),
                sampleClaim
            )
            assertTrue(legacyProposalResult is AiValidationResult.Valid)
            val legacyProp = (legacyProposalResult as AiValidationResult.Valid).value
            assertEquals("unspecified", legacyProp.modelProvider)
            assertEquals("unspecified", legacyProp.backendVersion)
            assertEquals("unspecified", legacyProp.promptVersion)
            assertNull(legacyProp.modelVersion)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun test02_sessionTokenStoreAndAutomaticSingleRetryRefreshOn401(): Unit = runBlocking {
        val tokenStore = InMemoryAiSessionTokenStore()
        val expiredPair = AiSessionTokenPair(
            accessToken = "expired-access-jwt",
            refreshToken = "refresh-opaque-1",
            expiresAtEpochMs = 1_000L
        )
        tokenStore.saveSession(expiredPair)
        assertTrue(tokenStore.getSession()!!.isExpired(nowEpochMs = 2_000L))
        assertFalse(
            AiSessionTokenPair("valid", "r", expiresAtEpochMs = 100_000L).isExpired(nowEpochMs = 10_000L)
        )

        val attemptCount = AtomicInteger(0)
        val (server, baseUrl) = startLoopbackServer { _, _, authHeader, _ ->
            val attempt = attemptCount.incrementAndGet()
            if (attempt == 1) {
                assertEquals("Bearer expired-access-jwt", authHeader)
                401 to """{"errorCode":"TOKEN_EXPIRED","message":"Bearer token has expired."}"""
            } else {
                assertEquals("Bearer fresh-access-jwt", authHeader)
                200 to buildVersionedBackendPayloadJson()
            }
        }

        try {
            // Case A: Successful refresh + single retry succeeds
            val serviceWithRefresh = RemoteAiInvestigationService(
                configuration = AiBackendConfiguration(
                    endpointUrl = baseUrl,
                    authTokenProvider = { tokenStore.getSession()?.accessToken },
                    authRefreshProvider = {
                        tokenStore.saveSession(
                            AiSessionTokenPair(
                                accessToken = "fresh-access-jwt",
                                refreshToken = "refresh-opaque-2",
                                expiresAtEpochMs = System.currentTimeMillis() + 60_000L
                            )
                        )
                        tokenStore.getSession()?.accessToken
                    }
                ),
                transport = HttpAiBackendTransport()
            )
            val req = AiClaimDecompositionRequest(dossierId = "d-auth", submittedStatement = sampleClaim)
            val successResult = serviceWithRefresh.requestClaimDecomposition(req)
            assertTrue(successResult is AiServiceResult.Success)
            assertEquals(2, attemptCount.get())

            // Case B: Failed refresh produces AUTHENTICATION_EXPIRED cleanly
            val (always401Server, always401Url) = startLoopbackServer { _, _, _, _ ->
                401 to """{"errorCode":"TOKEN_EXPIRED","message":"Bearer token has expired."}"""
            }
            try {
                val failingRefreshService = RemoteAiInvestigationService(
                    configuration = AiBackendConfiguration(
                        endpointUrl = always401Url,
                        authTokenProvider = { "expired-jwt" },
                        authRefreshProvider = { null }
                    ),
                    transport = HttpAiBackendTransport()
                )
                val expiredResult = failingRefreshService.requestClaimDecomposition(req)
                assertTrue(expiredResult is AiServiceResult.Unavailable)
                assertEquals(
                    AiServiceFailureReason.AUTHENTICATION_EXPIRED,
                    (expiredResult as AiServiceResult.Unavailable).reason
                )

                // Case C: Non-expired 401 without refresh provider -> AUTHENTICATION_FAILED
                val (invalidAuthServer, invalidAuthUrl) = startLoopbackServer { _, _, _, _ ->
                    401 to """{"errorCode":"TOKEN_INVALID","message":"Signature mismatch."}"""
                }
                try {
                    val invalidAuthService = RemoteAiInvestigationService(
                        configuration = AiBackendConfiguration(
                            endpointUrl = invalidAuthUrl,
                            authTokenProvider = { "bad-jwt" }
                        ),
                        transport = HttpAiBackendTransport()
                    )
                    val failedResult = invalidAuthService.requestClaimDecomposition(req)
                    assertTrue(failedResult is AiServiceResult.Unavailable)
                    assertEquals(
                        AiServiceFailureReason.AUTHENTICATION_FAILED,
                        (failedResult as AiServiceResult.Unavailable).reason
                    )
                } finally {
                    invalidAuthServer.stop(0)
                }
            } finally {
                always401Server.stop(0)
            }

            tokenStore.clearSession()
            assertNull(tokenStore.getSession())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun test03_completePartXIFailureRecoveryAndDuplicateCancellationMatrix(): Unit = runBlocking {
        val req = AiClaimDecompositionRequest(dossierId = "d-fail", submittedStatement = sampleClaim)

        // 1. Backend unavailable / unconfigured
        val unconfigured = RemoteAiInvestigationService()
        val rUnconf = unconfigured.requestClaimDecomposition(req)
        assertEquals(AiServiceFailureReason.BACKEND_NOT_CONFIGURED, (rUnconf as AiServiceResult.Unavailable).reason)

        // 2. Non-HTTPS non-localhost URL blocked
        val insecure = RemoteAiInvestigationService(
            AiBackendConfiguration(endpointUrl = "http://unencrypted.remote.example"),
            HttpAiBackendTransport()
        )
        val rInsecure = insecure.requestClaimDecomposition(req)
        assertEquals(AiServiceFailureReason.INVALID_REQUEST, (rInsecure as AiServiceResult.Unavailable).reason)

        // 3. Rate limit (429), 4. Timeout (504 + SocketTimeoutException), 5. Server Error (502),
        // 6. Empty Response (200 ""), 7. Oversized Response, 8. Malformed JSON,
        // 9. Schema/epistemic rejection, 10. Network interruption (IOException)
        val cases: List<Pair<AiBackendTransport, AiServiceFailureReason>> = listOf(
            TestTransport { _, _, _, _ -> AiTransportResponse(429, """{"errorCode":"RATE_LIMITED"}""") } to AiServiceFailureReason.RATE_LIMITED,
            TestTransport { _, _, _, _ -> throw SocketTimeoutException("read timed out") } to AiServiceFailureReason.TIMEOUT,
            TestTransport { _, _, _, _ -> AiTransportResponse(504, """{"errorCode":"MODEL_TIMEOUT"}""") } to AiServiceFailureReason.TIMEOUT,
            TestTransport { _, _, _, _ -> AiTransportResponse(502, """{"errorCode":"PROVIDER_ERROR"}""") } to AiServiceFailureReason.SERVER_ERROR,
            TestTransport { _, _, _, _ -> AiTransportResponse(200, "   ") } to AiServiceFailureReason.EMPTY_RESPONSE,
            TestTransport { _, _, _, _ -> AiTransportResponse(200, "{not-valid-json") } to AiServiceFailureReason.MALFORMED_RESPONSE,
            TestTransport { _, _, _, _ ->
                AiTransportResponse(
                    200,
                    buildVersionedBackendPayloadJson(
                        sourceDistinction = AiSourceDistinctionStatus.RETRIEVED_AND_EXAMINED_SOURCE.name
                    )
                )
            } to AiServiceFailureReason.SCHEMA_OR_EPISTEMIC_VALIDATION_FAILED,
            TestTransport { _, _, _, _ -> throw IOException("connection reset") } to AiServiceFailureReason.OFFLINE_OR_NETWORK_ERROR
        )

        for ((transport, expectedReason) in cases) {
            val svc = RemoteAiInvestigationService(
                configuration = AiBackendConfiguration(endpointUrl = "https://backend.truthlens.example"),
                transport = transport
            )
            val result = svc.requestClaimDecomposition(req)
            assertTrue("Expected Unavailable for $expectedReason", result is AiServiceResult.Unavailable)
            assertEquals(expectedReason, (result as AiServiceResult.Unavailable).reason)
        }

        // Oversized response test via maxResponseBytes cap
        val smallCapService = RemoteAiInvestigationService(
            configuration = AiBackendConfiguration(
                endpointUrl = "https://backend.truthlens.example",
                maxResponseBytes = 256
            ),
            transport = TestTransport { _, _, _, _ ->
                AiTransportResponse(200, buildVersionedBackendPayloadJson())
            }
        )
        val rTooLarge = smallCapService.requestClaimDecomposition(req)
        assertEquals(AiServiceFailureReason.RESPONSE_TOO_LARGE, (rTooLarge as AiServiceResult.Unavailable).reason)

        // 11. Duplicate in-flight submission protection at service layer -> REQUEST_IN_PROGRESS
        val gate = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        val blockingService = RemoteAiInvestigationService(
            configuration = AiBackendConfiguration(endpointUrl = "https://backend.truthlens.example"),
            transport = TestTransport { _, _, _, _ ->
                started.complete(Unit)
                gate.await()
                AiTransportResponse(200, buildVersionedBackendPayloadJson())
            }
        )
        val firstJob = async(Dispatchers.Default) { blockingService.requestClaimDecomposition(req) }
        started.await()
        val duplicateResult = blockingService.requestClaimDecomposition(req)
        assertTrue(duplicateResult is AiServiceResult.Unavailable)
        assertEquals(
            AiServiceFailureReason.REQUEST_IN_PROGRESS,
            (duplicateResult as AiServiceResult.Unavailable).reason
        )
        gate.complete(Unit)
        assertTrue(firstJob.await() is AiServiceResult.Success)

        // 12. User cancellation via TruthLensViewModel resets loading state & leaves dossier untouched
        val vm = TruthLensViewModel(ApplicationProvider.getApplicationContext())
        vm.createNewInvestigation("Cancellation Safety Test", sampleClaim)
        val cancelGate = CompletableDeferred<Unit>()
        val cancelStarted = CompletableDeferred<Unit>()
        val slowTransport = TestTransport { _, _, _, _ ->
            cancelStarted.complete(Unit)
            cancelGate.await()
            AiTransportResponse(200, buildVersionedBackendPayloadJson())
        }
        vm.setAiInvestigationServiceForTesting(
            RemoteAiInvestigationService(
                configuration = AiBackendConfiguration(endpointUrl = "https://backend.truthlens.example"),
                transport = slowTransport
            )
        )
        vm.prepareAiClaimDecomposition()
        vm.confirmAndSubmitAiClaimDecomposition()

        // Duplicate confirm while in-flight is ignored
        val mainLooperShadow = Shadows.shadowOf(Looper.getMainLooper())
        mainLooperShadow.idle()
        cancelStarted.await()
        vm.confirmAndSubmitAiClaimDecomposition()
        assertEquals(1, slowTransport.callCount)
        assertTrue(vm.uiState.value.isAiRequestInProgress)

        // Cancel request
        vm.cancelAiClaimDecomposition()
        mainLooperShadow.idle()
        assertFalse(vm.uiState.value.isAiRequestInProgress)
        assertNotNull(vm.uiState.value.aiStatusMessage)
        assertTrue(vm.uiState.value.aiStatusMessage!!.contains("cancelled", ignoreCase = true))
        assertTrue(vm.uiState.value.currentDossier!!.aiProposals.isEmpty())
        cancelGate.complete(Unit)
    }

    @Test
    fun test04_remoteAiSessionManagerOidcExchangeRefreshAndRevokeLifecycle(): Unit = runBlocking {
        val revokedCalled = AtomicInteger(0)
        val oidcCalled = AtomicInteger(0)
        val refreshCalled = AtomicInteger(0)

        val (server, baseUrl) = startLoopbackServer { _, path, authHeader, body ->
            val reqJson = JSONObject(body)
            when (path) {
                "/v1/auth/oidc" -> {
                    oidcCalled.incrementAndGet()
                    assertEquals("mock-google-rs256-id-token", reqJson.getString("idToken"))
                    assertNull(authHeader)
                    200 to JSONObject().apply {
                        put("accessToken", "session-jwt-1")
                        put("refreshToken", "opaque-refresh-1")
                        put("expiresAtEpochMs", System.currentTimeMillis() + 900_000L)
                    }.toString()
                }
                "/v1/auth/refresh" -> {
                    refreshCalled.incrementAndGet()
                    assertEquals("opaque-refresh-1", reqJson.getString("refreshToken"))
                    200 to JSONObject().apply {
                        put("accessToken", "session-jwt-2")
                        put("refreshToken", "opaque-refresh-2")
                        put("expiresAtEpochMs", System.currentTimeMillis() + 900_000L)
                    }.toString()
                }
                "/v1/auth/revoke" -> {
                    revokedCalled.incrementAndGet()
                    assertEquals("Bearer session-jwt-2", authHeader)
                    assertEquals("opaque-refresh-2", reqJson.getString("refreshToken"))
                    200 to """{"ok":true,"revoked":true}"""
                }
                else -> 404 to """{"errorCode":"NOT_FOUND"}"""
            }
        }

        try {
            val tokenStore = InMemoryAiSessionTokenStore()
            val sessionManager = RemoteAiSessionManager(
                baseEndpointUrl = baseUrl,
                tokenStore = tokenStore,
                transport = HttpAiBackendTransport()
            )

            // 1. OIDC exchange stores ephemeral token pair in memory only
            val exchangeResult = sessionManager.exchangeOidcIdToken("mock-google-rs256-id-token")
            assertTrue(exchangeResult is AiServiceResult.Success)
            assertEquals("session-jwt-1", sessionManager.currentAccessToken())

            // 2. Refresh rotates tokens cleanly
            val refreshedAccess = sessionManager.refreshSession()
            assertEquals("session-jwt-2", refreshedAccess)
            assertEquals("session-jwt-2", sessionManager.currentAccessToken())

            // 3. Logout clears client token store and revokes backend session
            assertTrue(sessionManager.logoutAndRevoke())
            assertNull(sessionManager.currentAccessToken())
            assertNull(tokenStore.getSession())
            assertEquals(1, oidcCalled.get())
            assertEquals(1, refreshCalled.get())
            assertEquals(1, revokedCalled.get())

            // 4. Contract spec enforces OIDC + zero shared secret invariant
            val spec = RemoteAiInvestigationService().getBackendContractSpec()
            assertEquals("/v1/auth/oidc", spec.oidcEndpointPath)
            assertTrue(spec.securityRequirements.any { it.contains("shared assertion secrets") })
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun test05_oidcNonceExchangePreservesOfflineDossiersOnFailureAndManifestRemainsOffline(): Unit = runBlocking {
        // 1. Default build config remains safely unconfigured and offline-only (no INTERNET permission in manifest)
        assertFalse(RemoteAiInvestigationService().isBackendConfigured())
        @Suppress("DEPRECATION")
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        val requestedPermissions = pkgInfo.requestedPermissions?.toList().orEmpty()
        assertFalse(
            "INTERNET permission must remain absent until backend & auth provisioning are complete",
            requestedPermissions.contains(android.Manifest.permission.INTERNET)
        )

        // 2. Nonce is transmitted on /v1/auth/oidc and auth failures never corrupt existing offline dossiers
        val capturedBodies = mutableListOf<String>()
        val (server, baseUrl) = startLoopbackServer { _, path, _, body ->
            assertEquals("/v1/auth/oidc", path)
            capturedBodies.add(body)
            val json = JSONObject(body)
            if (json.optString("nonce") == "expected-raw-nonce") {
                200 to JSONObject().apply {
                    put("accessToken", "nonce-bound-jwt")
                    put("refreshToken", "nonce-bound-refresh")
                    put("expiresAtEpochMs", System.currentTimeMillis() + 900_000L)
                }.toString()
            } else {
                401 to """{"errorCode":"NONCE_INVALID","message":"OIDC nonce mismatch."}"""
            }
        }

        try {
            val existingDossier = notebookRepository.saveDossier(
                InvestigationDossier(
                    title = "Offline Protected Study",
                    originalClaimText = sampleClaim
                )
            )
            val tokenStore = InMemoryAiSessionTokenStore()
            val sessionManager = RemoteAiSessionManager(
                baseEndpointUrl = baseUrl,
                tokenStore = tokenStore,
                transport = HttpAiBackendTransport()
            )

            // Failed nonce exchange returns AUTHENTICATION_FAILED and stores no token
            val failed = sessionManager.exchangeOidcIdToken(
                idToken = "mock-id-token",
                rawNonce = "wrong-nonce"
            )
            assertTrue(failed is AiServiceResult.Unavailable)
            assertEquals(
                AiServiceFailureReason.AUTHENTICATION_FAILED,
                (failed as AiServiceResult.Unavailable).reason
            )
            assertNull(tokenStore.getSession())

            // Valid nonce exchange succeeds and sends nonce field
            val succeeded = sessionManager.exchangeOidcIdToken(
                idToken = "mock-id-token",
                rawNonce = "expected-raw-nonce"
            )
            assertTrue(succeeded is AiServiceResult.Success)
            assertEquals("nonce-bound-jwt", sessionManager.currentAccessToken())
            assertEquals("expected-raw-nonce", JSONObject(capturedBodies.last()).getString("nonce"))

            // Local dossier remains completely intact
            val reloaded = notebookRepository.getDossierById(existingDossier.id)
            assertNotNull(reloaded)
            assertEquals("Offline Protected Study", reloaded!!.title)
            assertEquals(sampleClaim, reloaded.originalClaimText)
        } finally {
            server.stop(0)
        }
    }

    private class TestTransport(
        private val handler: suspend (String, String?, String, Int) -> AiTransportResponse
    ) : AiBackendTransport {
        var callCount: Int = 0
            private set

        override suspend fun postJson(
            endpointUrl: String,
            authToken: String?,
            requestJson: String,
            timeoutMs: Int
        ): AiTransportResponse {
            callCount++
            return handler(endpointUrl, authToken, requestJson, timeoutMs)
        }
    }
}
