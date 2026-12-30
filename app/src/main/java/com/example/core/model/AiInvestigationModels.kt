package com.example.core.model

import java.util.UUID

/**
 * Phase 14: AI-Assisted Deep Lens Investigation Engine Domain Models.
 *
 * Governing Principle:
 * "TRUTH LENS uses AI to teach users how to become less dependent on AI for discernment."
 *
 * All AI outputs are strictly structured, versioned, provenance-tagged as unverified proposals,
 * and require explicit human review before any integration into an InvestigationDossier.
 */

const val CURRENT_AI_SCHEMA_VERSION = "1.0.0"
val SUPPORTED_AI_SCHEMA_VERSIONS: Set<String> = setOf("1.0.0")

enum class AiInvestigationCapability(
    val label: String,
    val description: String,
    val isImplementedInClient: Boolean
) {
    CLAIM_DECOMPOSITION(
        label = "Claim Decomposition",
        description = "Separates a statement into main claim, explicit vs implied subclaims, embedded assumptions, key terms, and clarifying questions.",
        isImplementedInClient = true
    ),
    DEFINITION_AND_CONCEPT_ANALYSIS(
        label = "Definition & Concept Analysis",
        description = "Identifies ordinary, contextual, and theological meanings plus ambiguities requiring verification.",
        isImplementedInClient = false
    ),
    SCRIPTURE_AND_CONTEXT(
        label = "Scripture & Context Investigation",
        description = "Examines literary, historical, canonical, and cross-reference context while distinguishing quotation from inference.",
        isImplementedInClient = false
    ),
    ASSUMPTION_AND_ARGUMENT_ANALYSIS(
        label = "Assumption & Argument Analysis",
        description = "Surfaces implicit premises, bridge assumptions, logical gaps, and alternative explanations.",
        isImplementedInClient = false
    ),
    HERMENEUTICAL_FRAMEWORK_ANALYSIS(
        label = "Hermeneutical Framework Analysis",
        description = "Describes overlapping interpretive methods non-evaluatively with source-supported attributions.",
        isImplementedInClient = false
    ),
    COMPETING_INTERPRETATIONS(
        label = "Competing Interpretations",
        description = "Maps significant traditions and competing frameworks with explanatory strengths and limitations.",
        isImplementedInClient = false
    ),
    STEELMAN_AND_COUNTERCASE(
        label = "Steelman & Countercase",
        description = "Constructs the strongest reasonable argument for each interpretation before examining limitations.",
        isImplementedInClient = false
    ),
    EVIDENCE_AND_SOURCE_INVESTIGATION(
        label = "Evidence & Source Investigation",
        description = "Organizes proposed evidence and unverified citations with explicit source-access distinctions.",
        isImplementedInClient = false
    )
}

enum class ExplicitVsImpliedKind(val label: String) {
    EXPLICITLY_STATED("Explicitly Stated"),
    IMPLIED_OR_INFERRED("Implied / Inferred")
}

enum class AiVerificationStatus(val label: String) {
    UNVERIFIED_AI_PROPOSAL("Unverified AI Proposal"),
    NEEDS_PRIMARY_SOURCE_CHECK("Needs Primary Source Check"),
    USER_REVIEWED_STILL_UNVERIFIED("User Reviewed (Unverified)"),
    USER_VERIFIED_EXTERNALLY("Verified Externally by User"),
    REJECTED_BY_USER("Rejected by User")
}

enum class AiSourceDistinctionStatus(val label: String) {
    RETRIEVED_AND_EXAMINED_SOURCE("Retrieved & Examined Source"),
    IDENTIFIED_NOT_RETRIEVED("Identified, Not Retrieved"),
    AI_PROPOSED_CITATION("Citation Proposed by AI (Unverified)"),
    QUOTATION_WORDING_UNCHECKED("Quotation Wording Unchecked"),
    DERIVED_INTERPRETATION("Interpretation Derived from Source"),
    DERIVED_INFERENCE("Inference Derived from Evidence")
}

enum class AiProposalReviewState(val label: String) {
    PENDING_REVIEW("Pending User Review"),
    ACCEPTED("Accepted into Dossier"),
    ACCEPTED_WITH_EDITS("Edited & Accepted into Dossier"),
    REJECTED("Rejected by User"),
    MARKED_UNVERIFIED("Marked Unverified"),
    SAVED_AS_OPEN_QUESTION("Saved as Open Questions"),
    CLARIFICATION_REQUESTED("Clarification Requested")
}

data class AiProposedMainClaim(
    val statement: String,
    val explicitVsImplied: ExplicitVsImpliedKind = ExplicitVsImpliedKind.EXPLICITLY_STATED,
    val provenance: DossierProvenanceType = DossierProvenanceType.UNVERIFIED_CLAIM,
    val verificationStatus: AiVerificationStatus = AiVerificationStatus.UNVERIFIED_AI_PROPOSAL,
    val rationaleSummary: String = ""
)

data class AiProposedSubclaim(
    val id: String = UUID.randomUUID().toString(),
    val wording: String,
    val classification: SubclaimClassification = SubclaimClassification.FACTUAL,
    val isExplicitlyStated: Boolean = true,
    val whyItMatters: String = "",
    val evidenceNeeded: String = "",
    val provenance: DossierProvenanceType = DossierProvenanceType.UNVERIFIED_CLAIM,
    val verificationStatus: AiVerificationStatus = AiVerificationStatus.UNVERIFIED_AI_PROPOSAL
)

data class AiProposedAssumption(
    val id: String = UUID.randomUUID().toString(),
    val statement: String,
    val isImplicitBridge: Boolean = true,
    val whyItMatters: String = "",
    val provenance: DossierProvenanceType = DossierProvenanceType.INFERENCE
)

data class AiProposedTerm(
    val id: String = UUID.randomUUID().toString(),
    val term: String,
    val ordinaryMeaning: String = "",
    val contextualMeaning: String = "",
    val possibleTheologicalMeanings: List<String> = emptyList(),
    val ambiguities: String = "",
    val definitionsRequiringVerification: String = "",
    val provenance: DossierProvenanceType = DossierProvenanceType.INTERPRETATION
)

data class AiProposedImpliedConclusion(
    val id: String = UUID.randomUUID().toString(),
    val statement: String,
    val reasoningSummary: String = "",
    val provenance: DossierProvenanceType = DossierProvenanceType.INFERENCE
)

data class AiProposedClarificationQuestion(
    val id: String = UUID.randomUUID().toString(),
    val question: String,
    val whyItMatters: String = "",
    val provenance: DossierProvenanceType = DossierProvenanceType.OPEN_QUESTION
)

data class AiProposedCitation(
    val id: String = UUID.randomUUID().toString(),
    val sourceTitle: String,
    val passageOrLocation: String = "",
    val proposedRelevance: String = "",
    val sourceDistinction: AiSourceDistinctionStatus = AiSourceDistinctionStatus.AI_PROPOSED_CITATION,
    val provenance: DossierProvenanceType = DossierProvenanceType.UNVERIFIED_CLAIM,
    val verificationStatus: AiVerificationStatus = AiVerificationStatus.UNVERIFIED_AI_PROPOSAL
)

data class AiCalibratedAssessmentProposal(
    val category: EvidentialAssessmentCategory,
    val whatAssessmentMeans: String,
    val supportingEvidence: String,
    val challengingEvidence: String,
    val importantAssumptions: String,
    val limitations: String,
    val unresolvedQuestions: String,
    val whatCouldChangeAssessment: String
)

data class AiClaimDecompositionProposal(
    val proposalId: String = UUID.randomUUID().toString(),
    val schemaVersion: String = CURRENT_AI_SCHEMA_VERSION,
    val requestSchemaVersion: String = CURRENT_AI_SCHEMA_VERSION,
    val responseSchemaVersion: String = CURRENT_AI_SCHEMA_VERSION,
    val capability: AiInvestigationCapability = AiInvestigationCapability.CLAIM_DECOMPOSITION,
    val generatedAtEpochMs: Long = System.currentTimeMillis(),
    val modelProvider: String = "unspecified",
    val providerModelIdentifier: String = "unspecified",
    val modelVersion: String? = null,
    val backendVersion: String = "unspecified",
    val promptVersion: String = "unspecified",
    val originalStatementEcho: String,
    val mainClaim: AiProposedMainClaim,
    val supportingClaims: List<AiProposedSubclaim> = emptyList(),
    val embeddedAssumptions: List<AiProposedAssumption> = emptyList(),
    val importantTerms: List<AiProposedTerm> = emptyList(),
    val impliedConclusions: List<AiProposedImpliedConclusion> = emptyList(),
    val questionsRequiringClarification: List<AiProposedClarificationQuestion> = emptyList(),
    val proposedCitations: List<AiProposedCitation> = emptyList(),
    val calibratedAssessmentTemplate: AiCalibratedAssessmentProposal? = null,
    val reasoningSummary: String,
    val knownLimitations: List<String> = emptyList(),
    val unresolvedQuestions: List<String> = emptyList(),
    val epistemicBoundaryNotice: String =
        "AI-assisted decomposition is an unverified analytical proposal. It does not authenticate sources, establish doctrine, or replace personal investigation."
)

data class AiAssistedProposalEnvelope(
    val id: String = UUID.randomUUID().toString(),
    val dossierId: String,
    val capability: AiInvestigationCapability = AiInvestigationCapability.CLAIM_DECOMPOSITION,
    val schemaVersion: String = CURRENT_AI_SCHEMA_VERSION,
    val requestSchemaVersion: String = CURRENT_AI_SCHEMA_VERSION,
    val responseSchemaVersion: String = CURRENT_AI_SCHEMA_VERSION,
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val modelProvider: String = "unspecified",
    val providerModelIdentifier: String = "unspecified",
    val modelVersion: String? = null,
    val backendVersion: String = "unspecified",
    val promptVersion: String = "unspecified",
    val submittedInput: String,
    val proposal: AiClaimDecompositionProposal,
    val reviewState: AiProposalReviewState = AiProposalReviewState.PENDING_REVIEW,
    val userReviewNotes: String = "",
    val reviewedAtEpochMs: Long? = null,
    val appliedItemIds: List<String> = emptyList()
)

data class AiClaimDecompositionRequest(
    val requestId: String = UUID.randomUUID().toString(),
    val schemaVersion: String = CURRENT_AI_SCHEMA_VERSION,
    val capability: AiInvestigationCapability = AiInvestigationCapability.CLAIM_DECOMPOSITION,
    val dossierId: String,
    val submittedStatement: String,
    val optionalWorkingClaim: String? = null,
    val optionalUserFocusQuestion: String? = null,
    val requestedAtEpochMs: Long = System.currentTimeMillis()
)

data class AiTransmissionDisclosure(
    val request: AiClaimDecompositionRequest,
    val transmittedFieldSummary: List<String>,
    val excludedDataGuarantees: List<String>,
    val payloadBytesUtf8: Int,
    val destinationDescription: String,
    val isBackendConfigured: Boolean,
    val isSessionAuthenticated: Boolean = false
)

enum class AiServiceFailureReason {
    BACKEND_NOT_CONFIGURED,
    AUTHENTICATION_REQUIRED,
    AUTHENTICATION_EXPIRED,
    AUTHENTICATION_FAILED,
    RATE_LIMITED,
    OFFLINE_OR_NETWORK_ERROR,
    TIMEOUT,
    SERVER_ERROR,
    EMPTY_RESPONSE,
    RESPONSE_TOO_LARGE,
    MALFORMED_RESPONSE,
    SCHEMA_OR_EPISTEMIC_VALIDATION_FAILED,
    INVALID_REQUEST,
    REQUEST_IN_PROGRESS,
    REQUEST_CANCELLED
}

sealed class AiServiceResult<out T> {
    data class Success<T>(val data: T) : AiServiceResult<T>()
    data class Unavailable(
        val reason: AiServiceFailureReason,
        val userMessage: String,
        val validationIssues: List<String> = emptyList()
    ) : AiServiceResult<Nothing>()
}

sealed class AiValidationResult<out T> {
    data class Valid<T>(val value: T) : AiValidationResult<T>()
    data class Invalid(val issues: List<String>) : AiValidationResult<Nothing>()
}

/**
 * Ephemeral bearer session tokens for the TRUTH LENS backend.
 * Tokens are intentionally excluded from dossiers, exports, and encrypted notebook backups.
 */
data class AiSessionTokenPair(
    val accessToken: String,
    val refreshToken: String? = null,
    val expiresAtEpochMs: Long,
    val issuedAtEpochMs: Long = System.currentTimeMillis()
) {
    fun isExpired(nowEpochMs: Long = System.currentTimeMillis(), skewMs: Long = 10_000L): Boolean {
        return nowEpochMs + skewMs >= expiresAtEpochMs
    }
}

interface AiSessionTokenStore {
    fun getSession(): AiSessionTokenPair?
    fun saveSession(session: AiSessionTokenPair)
    fun clearSession()
}

class InMemoryAiSessionTokenStore : AiSessionTokenStore {
    @Volatile
    private var current: AiSessionTokenPair? = null

    override fun getSession(): AiSessionTokenPair? = current
    override fun saveSession(session: AiSessionTokenPair) {
        current = session
    }
    override fun clearSession() {
        current = null
    }
}

data class AiBackendConfiguration(
    val endpointUrl: String? = null,
    val authTokenProvider: (() -> String?)? = null,
    val authRefreshProvider: (suspend () -> String?)? = null,
    val timeoutMs: Int = 20_000,
    val maxResponseBytes: Int = 262_144,
    val clientAppVersion: String = "1.0"
) {
    val isConfigured: Boolean
        get() = !endpointUrl.isNullOrBlank()
}

data class AiBackendContractSpec(
    val schemaVersion: String = CURRENT_AI_SCHEMA_VERSION,
    val endpointPath: String = "/v1/investigations/claim-decomposition",
    val oidcEndpointPath: String = "/v1/auth/oidc",
    val refreshEndpointPath: String = "/v1/auth/refresh",
    val revokeEndpointPath: String = "/v1/auth/revoke",
    val method: String = "POST",
    val requiredHeaders: List<String> = listOf("Content-Type: application/json", "Authorization: Bearer <user-session-token>"),
    val securityRequirements: List<String> = listOf(
        "Backend owns Gemini API key exclusively; client never stores or embeds provider secrets or shared assertion secrets.",
        "Production client authentication uses Credential Manager Google Sign-In OIDC ID tokens verified against Google JWKS (POST /v1/auth/oidc).",
        "TLS 1.2+ HTTPS required in production; cross-origin browser CORS rejected.",
        "Short-lived signed HS256 JWT access tokens (900s) with atomic rotating refresh tokens and cross-instance revocation (Firestore shared state).",
        "Per-user and per-IP sliding-window rate limiting and 32 KB request / 256 KB response size caps.",
        "Untrusted user material isolated from system instructions inside randomized delimiter boundaries.",
        "Validate request schemaVersion and payload size limits before invoking Gemini; reject secret-leak patterns.",
        "Return strict JSON matching schemaVersion 1.0.0; backend must never mark citations as VERIFIED_SOURCE.",
        "Do not log or persist private claim text, bearer tokens, or API keys."
    )
)

