package com.example.core.data

import com.example.core.model.*
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

data class AiTransportResponse(
    val statusCode: Int,
    val body: String
)

interface AiBackendTransport {
    suspend fun postJson(
        endpointUrl: String,
        authToken: String?,
        requestJson: String,
        timeoutMs: Int
    ): AiTransportResponse
}

/**
 * Standard JDK HTTPS client for communicating with an authenticated TRUTH LENS backend proxy.
 * Never embeds provider API keys, never calls Gemini directly from the client,
 * and never logs request payloads, tokens, or private investigation text.
 */
class HttpAiBackendTransport : AiBackendTransport {
    override suspend fun postJson(
        endpointUrl: String,
        authToken: String?,
        requestJson: String,
        timeoutMs: Int
    ): AiTransportResponse {
        val url = URL(endpointUrl)
        val isLocalhost = url.host.equals("localhost", ignoreCase = true) || url.host == "127.0.0.1"
        if (!url.protocol.equals("https", ignoreCase = true) && !isLocalhost) {
            throw SecurityException("AI backend endpoint must use HTTPS.")
        }

        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            doInput = true
            doOutput = true
            useCaches = false
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            if (!authToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $authToken")
            }
        }

        return try {
            val bytes = requestJson.toByteArray(Charsets.UTF_8)
            connection.outputStream.use { os ->
                os.write(bytes)
                os.flush()
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            AiTransportResponse(statusCode = code, body = body)
        } finally {
            connection.disconnect()
        }
    }
}

/**
 * Builds privacy-scoped AI investigation requests containing ONLY the explicit claim/question
 * submitted by the user—never the Berean Notebook archive, private userNotes, or backup credentials.
 */
object AiInvestigationRequestBuilder {
    const val MAX_STATEMENT_LENGTH = 8_000

    fun buildClaimDecompositionRequest(
        dossierId: String,
        submittedStatement: String,
        optionalWorkingClaim: String? = null,
        optionalUserFocusQuestion: String? = null
    ): AiValidationResult<AiClaimDecompositionRequest> {
        val cleanDossierId = dossierId.trim()
        val cleanStatement = submittedStatement.trim()
        val issues = mutableListOf<String>()

        if (cleanDossierId.isEmpty()) {
            issues.add("Dossier identifier is required.")
        }
        if (cleanStatement.isEmpty()) {
            issues.add("Submitted claim or statement cannot be blank.")
        } else if (cleanStatement.length > MAX_STATEMENT_LENGTH) {
            issues.add("Submitted statement exceeds the $MAX_STATEMENT_LENGTH character limit.")
        }

        return if (issues.isEmpty()) {
            AiValidationResult.Valid(
                AiClaimDecompositionRequest(
                    dossierId = cleanDossierId,
                    submittedStatement = cleanStatement,
                    optionalWorkingClaim = optionalWorkingClaim?.trim()?.takeIf { it.isNotEmpty() },
                    optionalUserFocusQuestion = optionalUserFocusQuestion?.trim()?.takeIf { it.isNotEmpty() }
                )
            )
        } else {
            AiValidationResult.Invalid(issues)
        }
    }

    fun serializeRequest(request: AiClaimDecompositionRequest): String {
        return JSONObject().apply {
            put("requestId", request.requestId)
            put("schemaVersion", request.schemaVersion)
            put("capability", request.capability.name)
            put("dossierId", request.dossierId)
            put("submittedStatement", request.submittedStatement)
            if (request.optionalWorkingClaim != null) {
                put("optionalWorkingClaim", request.optionalWorkingClaim)
            }
            if (request.optionalUserFocusQuestion != null) {
                put("optionalUserFocusQuestion", request.optionalUserFocusQuestion)
            }
            put("requestedAtEpochMs", request.requestedAtEpochMs)
        }.toString()
    }

    fun buildTransmissionDisclosure(
        request: AiClaimDecompositionRequest,
        configuration: AiBackendConfiguration
    ): AiTransmissionDisclosure {
        val serialized = serializeRequest(request)
        val includedFields = buildList {
            add("Submitted claim/teaching text (${request.submittedStatement.length} chars)")
            if (request.optionalWorkingClaim != null) {
                add("Optional working claim wording (${request.optionalWorkingClaim.length} chars)")
            }
            if (request.optionalUserFocusQuestion != null) {
                add("Focused clarification question (${request.optionalUserFocusQuestion.length} chars)")
            }
            add("Requested capability: ${request.capability.label} (Schema v${request.schemaVersion})")
        }
        val excludedGuarantees = listOf(
            "Other investigations in your Berean Notebook are NOT transmitted.",
            "Personal research notes (userNotes), evidence ledger, and revision history are NOT transmitted.",
            "Backup passphrases, encryption keys, and device identifiers are NEVER transmitted.",
            "No analytics, ad tracking, or permanent Gemini API keys exist in this client."
        )
        val destination = if (configuration.isConfigured) {
            "Authenticated TRUTH LENS backend (${configuration.endpointUrl}) → Gemini API"
        } else {
            "External authenticated TRUTH LENS backend service (currently NOT configured on this build)"
        }
        return AiTransmissionDisclosure(
            request = request,
            transmittedFieldSummary = includedFields,
            excludedDataGuarantees = excludedGuarantees,
            payloadBytesUtf8 = serialized.toByteArray(Charsets.UTF_8).size,
            destinationDescription = destination,
            isBackendConfigured = configuration.isConfigured,
            isSessionAuthenticated = !configuration.authTokenProvider?.invoke().isNullOrBlank()
        )
    }
}

interface AiInvestigationService {
    fun isBackendConfigured(): Boolean
    fun getBackendContractSpec(): AiBackendContractSpec
    fun prepareClaimDecompositionDisclosure(
        dossierId: String,
        submittedStatement: String,
        optionalWorkingClaim: String? = null,
        optionalUserFocusQuestion: String? = null
    ): AiValidationResult<AiTransmissionDisclosure>

    suspend fun requestClaimDecomposition(
        request: AiClaimDecompositionRequest
    ): AiServiceResult<AiClaimDecompositionProposal>
}

class RemoteAiInvestigationService(
    private val configuration: AiBackendConfiguration = AiBackendConfiguration(),
    private val transport: AiBackendTransport = HttpAiBackendTransport(),
    private val validator: AiResponseValidator = AiResponseValidator()
) : AiInvestigationService {

    private val activeDossierRequests = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    override fun isBackendConfigured(): Boolean = configuration.isConfigured

    override fun getBackendContractSpec(): AiBackendContractSpec = AiBackendContractSpec()

    override fun prepareClaimDecompositionDisclosure(
        dossierId: String,
        submittedStatement: String,
        optionalWorkingClaim: String?,
        optionalUserFocusQuestion: String?
    ): AiValidationResult<AiTransmissionDisclosure> {
        return when (
            val reqResult = AiInvestigationRequestBuilder.buildClaimDecompositionRequest(
                dossierId = dossierId,
                submittedStatement = submittedStatement,
                optionalWorkingClaim = optionalWorkingClaim,
                optionalUserFocusQuestion = optionalUserFocusQuestion
            )
        ) {
            is AiValidationResult.Invalid -> reqResult
            is AiValidationResult.Valid -> AiValidationResult.Valid(
                AiInvestigationRequestBuilder.buildTransmissionDisclosure(reqResult.value, configuration)
            )
        }
    }

    override suspend fun requestClaimDecomposition(
        request: AiClaimDecompositionRequest
    ): AiServiceResult<AiClaimDecompositionProposal> {
        val baseUrl = configuration.endpointUrl?.trim()?.takeIf { it.isNotEmpty() }
            ?: return AiServiceResult.Unavailable(
                reason = AiServiceFailureReason.BACKEND_NOT_CONFIGURED,
                userMessage = "No authenticated AI backend service is configured in this build. " +
                    "TRUTH LENS™ does not embed a Gemini API key in the app. All offline Deep Lens investigation tools remain fully functional."
            )

        if (request.submittedStatement.isBlank()) {
            return AiServiceResult.Unavailable(
                reason = AiServiceFailureReason.INVALID_REQUEST,
                userMessage = "Submitted statement cannot be blank."
            )
        }

        val fullEndpoint = if (baseUrl.endsWith("/v1/investigations/claim-decomposition")) {
            baseUrl
        } else {
            "${baseUrl.trimEnd('/')}/v1/investigations/claim-decomposition"
        }

        if (!activeDossierRequests.add(request.dossierId)) {
            return AiServiceResult.Unavailable(
                reason = AiServiceFailureReason.REQUEST_IN_PROGRESS,
                userMessage = "A Claim Decomposition request is already in progress for this dossier. Please wait or cancel it first."
            )
        }

        return try {
            val payloadJson = AiInvestigationRequestBuilder.serializeRequest(request)
            var authToken = configuration.authTokenProvider?.invoke()

            var response = try {
                transport.postJson(
                    endpointUrl = fullEndpoint,
                    authToken = authToken,
                    requestJson = payloadJson,
                    timeoutMs = configuration.timeoutMs
                )
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (_: SocketTimeoutException) {
                return AiServiceResult.Unavailable(
                    reason = AiServiceFailureReason.TIMEOUT,
                    userMessage = "The AI investigation service timed out. Your dossier was not modified; you can continue investigating offline."
                )
            } catch (_: SecurityException) {
                return AiServiceResult.Unavailable(
                    reason = AiServiceFailureReason.INVALID_REQUEST,
                    userMessage = "AI backend connection blocked: HTTPS is required."
                )
            } catch (_: IOException) {
                return AiServiceResult.Unavailable(
                    reason = AiServiceFailureReason.OFFLINE_OR_NETWORK_ERROR,
                    userMessage = "Unable to reach the AI backend service (offline or network unavailable). All offline Deep Lens features remain available."
                )
            } catch (_: Exception) {
                return AiServiceResult.Unavailable(
                    reason = AiServiceFailureReason.OFFLINE_OR_NETWORK_ERROR,
                    userMessage = "An unexpected transport failure occurred while contacting the AI service."
                )
            }

            // Controlled single-retry token refresh on 401 when authRefreshProvider is configured
            if (response.statusCode == 401 && configuration.authRefreshProvider != null) {
                val refreshed = try {
                    configuration.authRefreshProvider.invoke()?.trim()?.takeIf { it.isNotEmpty() }
                } catch (ce: kotlinx.coroutines.CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    null
                }
                if (refreshed != null) {
                    authToken = refreshed
                    response = try {
                        transport.postJson(
                            endpointUrl = fullEndpoint,
                            authToken = authToken,
                            requestJson = payloadJson,
                            timeoutMs = configuration.timeoutMs
                        )
                    } catch (ce: kotlinx.coroutines.CancellationException) {
                        throw ce
                    } catch (_: SocketTimeoutException) {
                        return AiServiceResult.Unavailable(
                            reason = AiServiceFailureReason.TIMEOUT,
                            userMessage = "The AI investigation service timed out after session refresh. Original dossier preserved."
                        )
                    } catch (_: IOException) {
                        return AiServiceResult.Unavailable(
                            reason = AiServiceFailureReason.OFFLINE_OR_NETWORK_ERROR,
                            userMessage = "Network interruption after session refresh. Original dossier preserved."
                        )
                    }
                } else {
                    return AiServiceResult.Unavailable(
                        reason = AiServiceFailureReason.AUTHENTICATION_EXPIRED,
                        userMessage = "Your AI investigation session expired and could not be refreshed. Please sign in again."
                    )
                }
            }

            when (response.statusCode) {
                in 200..299 -> {
                    if (response.body.isBlank()) {
                        AiServiceResult.Unavailable(
                            reason = AiServiceFailureReason.EMPTY_RESPONSE,
                            userMessage = "The AI backend returned an empty response. Original dossier preserved."
                        )
                    } else if (response.body.toByteArray(Charsets.UTF_8).size > configuration.maxResponseBytes) {
                        AiServiceResult.Unavailable(
                            reason = AiServiceFailureReason.RESPONSE_TOO_LARGE,
                            userMessage = "AI backend response exceeded safety size limit (${configuration.maxResponseBytes} bytes) and was rejected."
                        )
                    } else {
                        when (
                            val validation = validator.parseAndValidateClaimDecomposition(
                                rawJson = response.body,
                                expectedSubmittedStatement = request.submittedStatement,
                                maxResponseBytes = configuration.maxResponseBytes
                            )
                        ) {
                            is AiValidationResult.Valid -> AiServiceResult.Success(validation.value)
                            is AiValidationResult.Invalid -> {
                                val isMalformed = validation.issues.any { it.contains("not valid JSON", ignoreCase = true) }
                                val isTooLarge = validation.issues.any { it.contains("maximum allowed payload size", ignoreCase = true) }
                                AiServiceResult.Unavailable(
                                    reason = when {
                                        isTooLarge -> AiServiceFailureReason.RESPONSE_TOO_LARGE
                                        isMalformed -> AiServiceFailureReason.MALFORMED_RESPONSE
                                        else -> AiServiceFailureReason.SCHEMA_OR_EPISTEMIC_VALIDATION_FAILED
                                    },
                                    userMessage = "AI response failed strict schema or epistemic validation and was rejected to protect your dossier.",
                                    validationIssues = validation.issues
                                )
                            }
                        }
                    }
                }
                401 -> {
                    val expiredHint = response.body.contains("TOKEN_EXPIRED", ignoreCase = true) ||
                        response.body.contains("expired", ignoreCase = true)
                    AiServiceResult.Unavailable(
                        reason = if (expiredHint) AiServiceFailureReason.AUTHENTICATION_EXPIRED else AiServiceFailureReason.AUTHENTICATION_FAILED,
                        userMessage = if (expiredHint) {
                            "Authentication session expired (HTTP 401). Sign in or refresh your session."
                        } else {
                            "Authentication with the AI backend failed (HTTP 401). Check your session credentials."
                        }
                    )
                }
                403 -> AiServiceResult.Unavailable(
                    reason = AiServiceFailureReason.AUTHENTICATION_FAILED,
                    userMessage = "Access to the AI backend was denied (HTTP 403)."
                )
                429 -> AiServiceResult.Unavailable(
                    reason = AiServiceFailureReason.RATE_LIMITED,
                    userMessage = "AI service rate limit reached (HTTP 429). Please wait before submitting another request."
                )
                504 -> AiServiceResult.Unavailable(
                    reason = AiServiceFailureReason.TIMEOUT,
                    userMessage = "The AI backend timed out waiting for the model provider (HTTP 504). Original dossier preserved."
                )
                else -> AiServiceResult.Unavailable(
                    reason = AiServiceFailureReason.SERVER_ERROR,
                    userMessage = "The AI backend returned an unexpected error (HTTP ${response.statusCode}). Original dossier preserved."
                )
            }
        } finally {
            activeDossierRequests.remove(request.dossierId)
        }
    }
}

/**
 * Manages ephemeral TRUTH LENS backend session tokens obtained by exchanging a Google OIDC ID token
 * (from Jetpack Credential Manager) with `/v1/auth/oidc`, rotating refresh tokens via `/v1/auth/refresh`,
 * and revoking sessions on logout via `/v1/auth/revoke`.
 *
 * Zero shared secrets are embedded in the APK. Tokens remain strictly in [tokenStore] and are
 * never written to dossiers, Markdown exports, or `.truthlensbackup` archives.
 */
class RemoteAiSessionManager(
    private val baseEndpointUrl: String?,
    private val tokenStore: AiSessionTokenStore = InMemoryAiSessionTokenStore(),
    private val transport: AiBackendTransport = HttpAiBackendTransport(),
    private val timeoutMs: Int = 15_000
) {
    fun currentAccessToken(): String? = tokenStore.getSession()?.accessToken

    suspend fun exchangeOidcIdToken(
        idToken: String,
        rawNonce: String? = null
    ): AiServiceResult<AiSessionTokenPair> {
        val base = baseEndpointUrl?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() }
            ?: return AiServiceResult.Unavailable(
                reason = AiServiceFailureReason.BACKEND_NOT_CONFIGURED,
                userMessage = "Backend URL is not configured."
            )
        if (idToken.isBlank()) {
            return AiServiceResult.Unavailable(
                reason = AiServiceFailureReason.INVALID_REQUEST,
                userMessage = "OIDC ID token cannot be blank."
            )
        }
        val body = JSONObject().apply {
            put("idToken", idToken.trim())
            val cleanNonce = rawNonce?.trim()
            if (!cleanNonce.isNullOrEmpty()) {
                put("nonce", cleanNonce)
            }
        }.toString()
        val response = try {
            transport.postJson(
                endpointUrl = "$base/v1/auth/oidc",
                authToken = null,
                requestJson = body,
                timeoutMs = timeoutMs
            )
        } catch (_: SecurityException) {
            return AiServiceResult.Unavailable(AiServiceFailureReason.INVALID_REQUEST, "HTTPS required for authentication.")
        } catch (_: SocketTimeoutException) {
            return AiServiceResult.Unavailable(AiServiceFailureReason.TIMEOUT, "Authentication request timed out.")
        } catch (_: IOException) {
            return AiServiceResult.Unavailable(AiServiceFailureReason.OFFLINE_OR_NETWORK_ERROR, "Network unavailable during sign-in.")
        }
        return parseSessionResponse(response, isRefresh = false)
    }

    suspend fun refreshSession(): String? {
        val base = baseEndpointUrl?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() } ?: return null
        val currentRefresh = tokenStore.getSession()?.refreshToken?.takeIf { it.isNotBlank() } ?: return null
        val body = JSONObject().apply { put("refreshToken", currentRefresh) }.toString()
        val response = try {
            transport.postJson(
                endpointUrl = "$base/v1/auth/refresh",
                authToken = null,
                requestJson = body,
                timeoutMs = timeoutMs
            )
        } catch (_: Exception) {
            return null
        }
        return when (val parsed = parseSessionResponse(response, isRefresh = true)) {
            is AiServiceResult.Success -> parsed.data.accessToken
            is AiServiceResult.Unavailable -> {
                if (response.statusCode == 401) {
                    tokenStore.clearSession()
                }
                null
            }
        }
    }

    suspend fun logoutAndRevoke(): Boolean {
        val session = tokenStore.getSession()
        tokenStore.clearSession()
        val base = baseEndpointUrl?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() } ?: return true
        val body = JSONObject().apply {
            if (!session?.refreshToken.isNullOrBlank()) {
                put("refreshToken", session?.refreshToken)
            }
        }.toString()
        return try {
            val res = transport.postJson(
                endpointUrl = "$base/v1/auth/revoke",
                authToken = session?.accessToken,
                requestJson = body,
                timeoutMs = timeoutMs
            )
            res.statusCode in 200..299
        } catch (_: Exception) {
            false
        }
    }

    private fun parseSessionResponse(response: AiTransportResponse, isRefresh: Boolean): AiServiceResult<AiSessionTokenPair> {
        if (response.statusCode !in 200..299) {
            val reason = when (response.statusCode) {
                401, 403 -> if (isRefresh) AiServiceFailureReason.AUTHENTICATION_EXPIRED else AiServiceFailureReason.AUTHENTICATION_FAILED
                429 -> AiServiceFailureReason.RATE_LIMITED
                504 -> AiServiceFailureReason.TIMEOUT
                else -> AiServiceFailureReason.SERVER_ERROR
            }
            return AiServiceResult.Unavailable(reason, "Authentication failed (HTTP ${response.statusCode}).")
        }
        return try {
            val json = JSONObject(response.body)
            val access = json.optString("accessToken", "").trim()
            val refresh = json.optString("refreshToken", "").trim().takeIf { it.isNotEmpty() }
            val expiresAt = json.optLong("expiresAtEpochMs", 0L)
            if (access.isEmpty() || expiresAt <= 0L) {
                AiServiceResult.Unavailable(AiServiceFailureReason.MALFORMED_RESPONSE, "Invalid session payload.")
            } else {
                val pair = AiSessionTokenPair(
                    accessToken = access,
                    refreshToken = refresh,
                    expiresAtEpochMs = expiresAt
                )
                tokenStore.saveSession(pair)
                AiServiceResult.Success(pair)
            }
        } catch (_: Exception) {
            AiServiceResult.Unavailable(AiServiceFailureReason.MALFORMED_RESPONSE, "Malformed authentication JSON.")
        }
    }
}

