package com.example.core.data

import com.example.core.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Strict schema, provenance, and epistemic validator for Phase 14 AI responses.
 *
 * Enforces:
 * - Versioned JSON schema checking
 * - Mandatory provenance tags on all AI outputs
 * - Prohibition against AI self-authenticating sources as VERIFIED_SOURCE
 * - Explicit vs implied claim separation (inferences cannot pose as explicit statements)
 * - Rejection of missing fields, malformed JSON, empty payloads, and duplicate subclaims
 */
class AiResponseValidator {

    companion object {
        const val MAX_RESPONSE_BYTES = 262_144
        private val FORBIDDEN_AI_PROVENANCES = setOf(
            DossierProvenanceType.VERIFIED_SOURCE,
            DossierProvenanceType.PLAYER_INPUT,
            DossierProvenanceType.GAME_FEEDBACK
        )
    }

    fun parseAndValidateClaimDecomposition(
        rawJson: String,
        expectedSubmittedStatement: String? = null,
        maxResponseBytes: Int = MAX_RESPONSE_BYTES
    ): AiValidationResult<AiClaimDecompositionProposal> {
        if (rawJson.isBlank()) {
            return AiValidationResult.Invalid(listOf("AI response body was empty."))
        }
        val payloadBytes = rawJson.toByteArray(Charsets.UTF_8).size
        if (payloadBytes > maxResponseBytes) {
            return AiValidationResult.Invalid(
                listOf("AI response exceeded maximum allowed payload size ($payloadBytes > $maxResponseBytes bytes).")
            )
        }
        val root = try {
            JSONObject(rawJson)
        } catch (_: Exception) {
            return AiValidationResult.Invalid(listOf("AI response is not valid JSON."))
        }

        val issues = mutableListOf<String>()

        val schemaVersion = root.optString("schemaVersion", "").trim()
        if (schemaVersion.isEmpty()) {
            issues.add("Missing required field: schemaVersion.")
        } else if (!SUPPORTED_AI_SCHEMA_VERSIONS.contains(schemaVersion)) {
            issues.add("Unsupported AI response schemaVersion '$schemaVersion'. Supported: $SUPPORTED_AI_SCHEMA_VERSIONS.")
        }

        val requestSchemaVersion = root.optString("requestSchemaVersion", schemaVersion).trim()
        val responseSchemaVersion = root.optString("responseSchemaVersion", schemaVersion).trim()
        if (responseSchemaVersion.isNotEmpty() && !SUPPORTED_AI_SCHEMA_VERSIONS.contains(responseSchemaVersion)) {
            issues.add("Unsupported responseSchemaVersion '$responseSchemaVersion'.")
        }

        val capabilityStr = root.optString("capability", "").trim()
        val capability = if (capabilityStr.isEmpty()) {
            issues.add("Missing required field: capability.")
            AiInvestigationCapability.CLAIM_DECOMPOSITION
        } else {
            val parsedCap = runCatching { AiInvestigationCapability.valueOf(capabilityStr) }.getOrNull()
            if (parsedCap == null) {
                issues.add("Unknown AI investigation capability '$capabilityStr'.")
                AiInvestigationCapability.CLAIM_DECOMPOSITION
            } else if (parsedCap != AiInvestigationCapability.CLAIM_DECOMPOSITION) {
                issues.add("Unexpected capability '$capabilityStr' for Claim Decomposition endpoint.")
                parsedCap
            } else {
                parsedCap
            }
        }

        val originalStatementEcho = root.optString("originalStatementEcho", "").trim()
        if (originalStatementEcho.isEmpty()) {
            issues.add("Missing required field: originalStatementEcho.")
        } else if (!expectedSubmittedStatement.isNullOrBlank() &&
            !originalStatementEcho.equals(expectedSubmittedStatement.trim(), ignoreCase = true)
        ) {
            issues.add("Response originalStatementEcho does not match the submitted statement.")
        }

        val reasoningSummary = root.optString("reasoningSummary", "").trim()
        if (reasoningSummary.isEmpty()) {
            issues.add("Missing required field: reasoningSummary.")
        }

        val epistemicBoundaryNotice = root.optString("epistemicBoundaryNotice", "").trim()
        if (epistemicBoundaryNotice.isEmpty()) {
            issues.add("Missing required field: epistemicBoundaryNotice.")
        }

        val knownLimitations = parseNonBlankStringList(root.optJSONArray("knownLimitations"))
        if (knownLimitations.isEmpty()) {
            issues.add("Response must include at least one entry in knownLimitations.")
        }

        val unresolvedQuestions = parseNonBlankStringList(root.optJSONArray("unresolvedQuestions"))

        // Validate mainClaim
        val mainClaimObj = root.optJSONObject("mainClaim")
        val mainClaim = if (mainClaimObj == null) {
            issues.add("Missing required object: mainClaim.")
            AiProposedMainClaim(statement = "")
        } else {
            val stmt = mainClaimObj.optString("statement", "").trim()
            if (stmt.isEmpty()) issues.add("mainClaim.statement cannot be blank.")

            val expKindStr = mainClaimObj.optString("explicitVsImplied", "").trim()
            val expKind = runCatching { ExplicitVsImpliedKind.valueOf(expKindStr) }.getOrNull()
            if (expKind == null) {
                issues.add("mainClaim.explicitVsImplied is missing or invalid ('$expKindStr').")
            }

            val prov = parseStrictAiProvenance(
                obj = mainClaimObj,
                contextLabel = "mainClaim",
                issues = issues
            )
            val verStatus = parseStrictAiVerificationStatus(
                obj = mainClaimObj,
                contextLabel = "mainClaim",
                issues = issues
            )
            if (expKind == ExplicitVsImpliedKind.EXPLICITLY_STATED && prov == DossierProvenanceType.INFERENCE) {
                issues.add("mainClaim cannot be marked EXPLICITLY_STATED while carrying INFERENCE provenance.")
            }

            AiProposedMainClaim(
                statement = stmt,
                explicitVsImplied = expKind ?: ExplicitVsImpliedKind.EXPLICITLY_STATED,
                provenance = prov ?: DossierProvenanceType.UNVERIFIED_CLAIM,
                verificationStatus = verStatus ?: AiVerificationStatus.UNVERIFIED_AI_PROPOSAL,
                rationaleSummary = mainClaimObj.optString("rationaleSummary", "").trim()
            )
        }

        // Validate supportingClaims
        val supportingClaims = mutableListOf<AiProposedSubclaim>()
        val seenSubclaimsNormalized = mutableSetOf<String>()
        val scArr = root.optJSONArray("supportingClaims")
        if (scArr != null) {
            for (i in 0 until scArr.length()) {
                val obj = scArr.optJSONObject(i)
                if (obj == null) {
                    issues.add("supportingClaims[$i] is not a JSON object.")
                    continue
                }
                val wording = obj.optString("wording", "").trim()
                if (wording.isEmpty()) {
                    issues.add("supportingClaims[$i].wording cannot be blank.")
                } else {
                    val norm = wording.lowercase().replace(Regex("\\s+"), " ")
                    if (!seenSubclaimsNormalized.add(norm)) {
                        issues.add("Duplicate subclaim wording detected at supportingClaims[$i]: '$wording'.")
                    }
                }
                val clsStr = obj.optString("classification", SubclaimClassification.FACTUAL.name)
                val cls = runCatching { SubclaimClassification.valueOf(clsStr) }.getOrNull()
                if (cls == null) {
                    issues.add("Invalid classification '$clsStr' in supportingClaims[$i].")
                }
                if (!obj.has("isExplicitlyStated")) {
                    issues.add("supportingClaims[$i] is missing required boolean field 'isExplicitlyStated'.")
                }
                val isExplicit = obj.optBoolean("isExplicitlyStated", false)
                val prov = parseStrictAiProvenance(obj, "supportingClaims[$i]", issues)
                val verStatus = parseStrictAiVerificationStatus(obj, "supportingClaims[$i]", issues)
                if (isExplicit && prov == DossierProvenanceType.INFERENCE) {
                    issues.add("supportingClaims[$i] cannot mark an INFERENCE as explicitly stated.")
                }
                supportingClaims.add(
                    AiProposedSubclaim(
                        id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() },
                        wording = wording,
                        classification = cls ?: SubclaimClassification.FACTUAL,
                        isExplicitlyStated = isExplicit,
                        whyItMatters = obj.optString("whyItMatters", "").trim(),
                        evidenceNeeded = obj.optString("evidenceNeeded", "").trim(),
                        provenance = prov ?: DossierProvenanceType.UNVERIFIED_CLAIM,
                        verificationStatus = verStatus ?: AiVerificationStatus.UNVERIFIED_AI_PROPOSAL
                    )
                )
            }
        }

        // Validate embeddedAssumptions
        val embeddedAssumptions = mutableListOf<AiProposedAssumption>()
        val assArr = root.optJSONArray("embeddedAssumptions")
        if (assArr != null) {
            for (i in 0 until assArr.length()) {
                val obj = assArr.optJSONObject(i)
                if (obj == null) {
                    issues.add("embeddedAssumptions[$i] is not a JSON object.")
                    continue
                }
                val stmt = obj.optString("statement", "").trim()
                if (stmt.isEmpty()) issues.add("embeddedAssumptions[$i].statement cannot be blank.")
                val prov = parseStrictAiProvenance(obj, "embeddedAssumptions[$i]", issues)
                embeddedAssumptions.add(
                    AiProposedAssumption(
                        id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() },
                        statement = stmt,
                        isImplicitBridge = obj.optBoolean("isImplicitBridge", true),
                        whyItMatters = obj.optString("whyItMatters", "").trim(),
                        provenance = prov ?: DossierProvenanceType.INFERENCE
                    )
                )
            }
        }

        // Validate importantTerms
        val importantTerms = mutableListOf<AiProposedTerm>()
        val termsArr = root.optJSONArray("importantTerms")
        if (termsArr != null) {
            for (i in 0 until termsArr.length()) {
                val obj = termsArr.optJSONObject(i)
                if (obj == null) {
                    issues.add("importantTerms[$i] is not a JSON object.")
                    continue
                }
                val term = obj.optString("term", "").trim()
                if (term.isEmpty()) issues.add("importantTerms[$i].term cannot be blank.")
                val prov = parseStrictAiProvenance(obj, "importantTerms[$i]", issues)
                importantTerms.add(
                    AiProposedTerm(
                        id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() },
                        term = term,
                        ordinaryMeaning = obj.optString("ordinaryMeaning", "").trim(),
                        contextualMeaning = obj.optString("contextualMeaning", "").trim(),
                        possibleTheologicalMeanings = parseNonBlankStringList(obj.optJSONArray("possibleTheologicalMeanings")),
                        ambiguities = obj.optString("ambiguities", "").trim(),
                        definitionsRequiringVerification = obj.optString("definitionsRequiringVerification", "").trim(),
                        provenance = prov ?: DossierProvenanceType.INTERPRETATION
                    )
                )
            }
        }

        // Validate impliedConclusions
        val impliedConclusions = mutableListOf<AiProposedImpliedConclusion>()
        val impArr = root.optJSONArray("impliedConclusions")
        if (impArr != null) {
            for (i in 0 until impArr.length()) {
                val obj = impArr.optJSONObject(i)
                if (obj == null) {
                    issues.add("impliedConclusions[$i] is not a JSON object.")
                    continue
                }
                val stmt = obj.optString("statement", "").trim()
                if (stmt.isEmpty()) issues.add("impliedConclusions[$i].statement cannot be blank.")
                val prov = parseStrictAiProvenance(obj, "impliedConclusions[$i]", issues)
                if (prov != null && prov != DossierProvenanceType.INFERENCE && prov != DossierProvenanceType.INTERPRETATION) {
                    issues.add("impliedConclusions[$i] must carry INFERENCE or INTERPRETATION provenance, found '${prov.name}'.")
                }
                impliedConclusions.add(
                    AiProposedImpliedConclusion(
                        id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() },
                        statement = stmt,
                        reasoningSummary = obj.optString("reasoningSummary", "").trim(),
                        provenance = prov ?: DossierProvenanceType.INFERENCE
                    )
                )
            }
        }

        // Validate questionsRequiringClarification
        val questions = mutableListOf<AiProposedClarificationQuestion>()
        val qArr = root.optJSONArray("questionsRequiringClarification")
        if (qArr != null) {
            for (i in 0 until qArr.length()) {
                val obj = qArr.optJSONObject(i)
                if (obj == null) {
                    issues.add("questionsRequiringClarification[$i] is not a JSON object.")
                    continue
                }
                val qText = obj.optString("question", "").trim()
                if (qText.isEmpty()) issues.add("questionsRequiringClarification[$i].question cannot be blank.")
                val prov = parseStrictAiProvenance(obj, "questionsRequiringClarification[$i]", issues)
                questions.add(
                    AiProposedClarificationQuestion(
                        id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() },
                        question = qText,
                        whyItMatters = obj.optString("whyItMatters", "").trim(),
                        provenance = prov ?: DossierProvenanceType.OPEN_QUESTION
                    )
                )
            }
        }

        // Validate proposedCitations (NEVER allow AI to mark citations VERIFIED_SOURCE or RETRIEVED_AND_EXAMINED)
        val citations = mutableListOf<AiProposedCitation>()
        val citArr = root.optJSONArray("proposedCitations")
        if (citArr != null) {
            for (i in 0 until citArr.length()) {
                val obj = citArr.optJSONObject(i)
                if (obj == null) {
                    issues.add("proposedCitations[$i] is not a JSON object.")
                    continue
                }
                val sourceTitle = obj.optString("sourceTitle", "").trim()
                if (sourceTitle.isEmpty()) issues.add("proposedCitations[$i].sourceTitle cannot be blank.")

                val prov = parseStrictAiProvenance(obj, "proposedCitations[$i]", issues)
                if (prov != null && prov != DossierProvenanceType.UNVERIFIED_CLAIM) {
                    issues.add("proposedCitations[$i] must carry UNVERIFIED_CLAIM provenance; AI cannot authenticate citations as '$prov'.")
                }
                val verStatus = parseStrictAiVerificationStatus(obj, "proposedCitations[$i]", issues)
                val distStr = obj.optString("sourceDistinction", "").trim()
                val dist = runCatching { AiSourceDistinctionStatus.valueOf(distStr) }.getOrNull()
                if (dist == null) {
                    issues.add("proposedCitations[$i].sourceDistinction is missing or invalid ('$distStr').")
                } else if (dist == AiSourceDistinctionStatus.RETRIEVED_AND_EXAMINED_SOURCE) {
                    issues.add("proposedCitations[$i] illegally claims RETRIEVED_AND_EXAMINED_SOURCE without human verification.")
                }

                citations.add(
                    AiProposedCitation(
                        id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() },
                        sourceTitle = sourceTitle,
                        passageOrLocation = obj.optString("passageOrLocation", "").trim(),
                        proposedRelevance = obj.optString("proposedRelevance", "").trim(),
                        sourceDistinction = dist ?: AiSourceDistinctionStatus.AI_PROPOSED_CITATION,
                        provenance = prov ?: DossierProvenanceType.UNVERIFIED_CLAIM,
                        verificationStatus = verStatus ?: AiVerificationStatus.UNVERIFIED_AI_PROPOSAL
                    )
                )
            }
        }

        // Validate optional calibratedAssessmentTemplate
        val assessmentTemplate = root.optJSONObject("calibratedAssessmentTemplate")?.let { aObj ->
            val catStr = aObj.optString("category", "").trim()
            val cat = runCatching { EvidentialAssessmentCategory.valueOf(catStr) }.getOrNull()
            if (cat == null) {
                issues.add("calibratedAssessmentTemplate.category is missing or invalid ('$catStr').")
            }
            val meaning = aObj.optString("whatAssessmentMeans", "").trim()
            val sup = aObj.optString("supportingEvidence", "").trim()
            val chal = aObj.optString("challengingEvidence", "").trim()
            val assump = aObj.optString("importantAssumptions", "").trim()
            val lim = aObj.optString("limitations", "").trim()
            val unres = aObj.optString("unresolvedQuestions", "").trim()
            val change = aObj.optString("whatCouldChangeAssessment", "").trim()
            if (meaning.isEmpty() || sup.isEmpty() || chal.isEmpty() || assump.isEmpty() ||
                lim.isEmpty() || unres.isEmpty() || change.isEmpty()
            ) {
                issues.add("calibratedAssessmentTemplate must populate all 7 required calibration fields.")
            }
            if (cat == EvidentialAssessmentCategory.WELL_SUPPORTED &&
                (sup.equals("none", ignoreCase = true) || sup.contains("no supporting evidence", ignoreCase = true))
            ) {
                issues.add("calibratedAssessmentTemplate cannot claim WELL_SUPPORTED when supportingEvidence is absent.")
            }
            AiCalibratedAssessmentProposal(
                category = cat ?: EvidentialAssessmentCategory.UNVERIFIED,
                whatAssessmentMeans = meaning,
                supportingEvidence = sup,
                challengingEvidence = chal,
                importantAssumptions = assump,
                limitations = lim,
                unresolvedQuestions = unres,
                whatCouldChangeAssessment = change
            )
        }

        return if (issues.isEmpty()) {
            AiValidationResult.Valid(
                AiClaimDecompositionProposal(
                    proposalId = root.optString("proposalId", "").ifBlank { UUID.randomUUID().toString() },
                    schemaVersion = schemaVersion,
                    requestSchemaVersion = requestSchemaVersion.ifBlank { schemaVersion },
                    responseSchemaVersion = responseSchemaVersion.ifBlank { schemaVersion },
                    capability = capability,
                    generatedAtEpochMs = root.optLong("generatedAtEpochMs", System.currentTimeMillis()),
                    modelProvider = root.optString("modelProvider", "unspecified").ifBlank { "unspecified" },
                    providerModelIdentifier = root.optString("providerModelIdentifier", "backend-mediated").ifBlank { "backend-mediated" },
                    modelVersion = root.optString("modelVersion", "").trim().takeIf { it.isNotEmpty() },
                    backendVersion = root.optString("backendVersion", "unspecified").ifBlank { "unspecified" },
                    promptVersion = root.optString("promptVersion", "unspecified").ifBlank { "unspecified" },
                    originalStatementEcho = originalStatementEcho,
                    mainClaim = mainClaim,
                    supportingClaims = supportingClaims,
                    embeddedAssumptions = embeddedAssumptions,
                    importantTerms = importantTerms,
                    impliedConclusions = impliedConclusions,
                    questionsRequiringClarification = questions,
                    proposedCitations = citations,
                    calibratedAssessmentTemplate = assessmentTemplate,
                    reasoningSummary = reasoningSummary,
                    knownLimitations = knownLimitations,
                    unresolvedQuestions = unresolvedQuestions,
                    epistemicBoundaryNotice = epistemicBoundaryNotice
                )
            )
        } else {
            AiValidationResult.Invalid(issues)
        }
    }

    private fun parseStrictAiProvenance(
        obj: JSONObject,
        contextLabel: String,
        issues: MutableList<String>
    ): DossierProvenanceType? {
        val raw = obj.optString("provenance", "").trim()
        if (raw.isEmpty()) {
            issues.add("$contextLabel is missing required field 'provenance'.")
            return null
        }
        val parsed = runCatching { DossierProvenanceType.valueOf(raw) }.getOrNull()
        if (parsed == null) {
            issues.add("$contextLabel has invalid provenance '$raw'.")
            return null
        }
        if (FORBIDDEN_AI_PROVENANCES.contains(parsed)) {
            issues.add("$contextLabel cannot self-assign provenance '$raw'.")
            return null
        }
        return parsed
    }

    private fun parseStrictAiVerificationStatus(
        obj: JSONObject,
        contextLabel: String,
        issues: MutableList<String>
    ): AiVerificationStatus? {
        val raw = obj.optString("verificationStatus", "").trim()
        if (raw.isEmpty()) {
            issues.add("$contextLabel is missing required field 'verificationStatus'.")
            return null
        }
        val parsed = runCatching { AiVerificationStatus.valueOf(raw) }.getOrNull()
        if (parsed == null) {
            issues.add("$contextLabel has invalid verificationStatus '$raw'.")
            return null
        }
        if (parsed == AiVerificationStatus.USER_VERIFIED_EXTERNALLY) {
            issues.add("$contextLabel cannot self-assign USER_VERIFIED_EXTERNALLY.")
            return null
        }
        return parsed
    }

    private fun parseNonBlankStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "").trim()
            if (s.isNotEmpty()) out.add(s)
        }
        return out
    }
}

/**
 * Deterministic JSON serializer/deserializer for persisting [AiAssistedProposalEnvelope] records
 * inside `InvestigationDossier` JSON files and `.truthlensbackup` archives.
 */
object AiProposalJsonSerializer {

    fun proposalToJson(proposal: AiClaimDecompositionProposal): JSONObject = JSONObject().apply {
        put("proposalId", proposal.proposalId)
        put("schemaVersion", proposal.schemaVersion)
        put("requestSchemaVersion", proposal.requestSchemaVersion)
        put("responseSchemaVersion", proposal.responseSchemaVersion)
        put("capability", proposal.capability.name)
        put("generatedAtEpochMs", proposal.generatedAtEpochMs)
        put("modelProvider", proposal.modelProvider)
        put("providerModelIdentifier", proposal.providerModelIdentifier)
        if (!proposal.modelVersion.isNullOrBlank()) put("modelVersion", proposal.modelVersion)
        put("backendVersion", proposal.backendVersion)
        put("promptVersion", proposal.promptVersion)
        put("originalStatementEcho", proposal.originalStatementEcho)
        put("reasoningSummary", proposal.reasoningSummary)
        put("epistemicBoundaryNotice", proposal.epistemicBoundaryNotice)

        put("knownLimitations", JSONArray().apply { proposal.knownLimitations.forEach { put(it) } })
        put("unresolvedQuestions", JSONArray().apply { proposal.unresolvedQuestions.forEach { put(it) } })

        put("mainClaim", JSONObject().apply {
            put("statement", proposal.mainClaim.statement)
            put("explicitVsImplied", proposal.mainClaim.explicitVsImplied.name)
            put("provenance", proposal.mainClaim.provenance.name)
            put("verificationStatus", proposal.mainClaim.verificationStatus.name)
            put("rationaleSummary", proposal.mainClaim.rationaleSummary)
        })

        put("supportingClaims", JSONArray().apply {
            proposal.supportingClaims.forEach { sc ->
                put(JSONObject().apply {
                    put("id", sc.id)
                    put("wording", sc.wording)
                    put("classification", sc.classification.name)
                    put("isExplicitlyStated", sc.isExplicitlyStated)
                    put("whyItMatters", sc.whyItMatters)
                    put("evidenceNeeded", sc.evidenceNeeded)
                    put("provenance", sc.provenance.name)
                    put("verificationStatus", sc.verificationStatus.name)
                })
            }
        })

        put("embeddedAssumptions", JSONArray().apply {
            proposal.embeddedAssumptions.forEach { ass ->
                put(JSONObject().apply {
                    put("id", ass.id)
                    put("statement", ass.statement)
                    put("isImplicitBridge", ass.isImplicitBridge)
                    put("whyItMatters", ass.whyItMatters)
                    put("provenance", ass.provenance.name)
                })
            }
        })

        put("importantTerms", JSONArray().apply {
            proposal.importantTerms.forEach { term ->
                put(JSONObject().apply {
                    put("id", term.id)
                    put("term", term.term)
                    put("ordinaryMeaning", term.ordinaryMeaning)
                    put("contextualMeaning", term.contextualMeaning)
                    put("possibleTheologicalMeanings", JSONArray().apply { term.possibleTheologicalMeanings.forEach { put(it) } })
                    put("ambiguities", term.ambiguities)
                    put("definitionsRequiringVerification", term.definitionsRequiringVerification)
                    put("provenance", term.provenance.name)
                })
            }
        })

        put("impliedConclusions", JSONArray().apply {
            proposal.impliedConclusions.forEach { ic ->
                put(JSONObject().apply {
                    put("id", ic.id)
                    put("statement", ic.statement)
                    put("reasoningSummary", ic.reasoningSummary)
                    put("provenance", ic.provenance.name)
                })
            }
        })

        put("questionsRequiringClarification", JSONArray().apply {
            proposal.questionsRequiringClarification.forEach { q ->
                put(JSONObject().apply {
                    put("id", q.id)
                    put("question", q.question)
                    put("whyItMatters", q.whyItMatters)
                    put("provenance", q.provenance.name)
                })
            }
        })

        put("proposedCitations", JSONArray().apply {
            proposal.proposedCitations.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("sourceTitle", c.sourceTitle)
                    put("passageOrLocation", c.passageOrLocation)
                    put("proposedRelevance", c.proposedRelevance)
                    put("sourceDistinction", c.sourceDistinction.name)
                    put("provenance", c.provenance.name)
                    put("verificationStatus", c.verificationStatus.name)
                })
            }
        })

        proposal.calibratedAssessmentTemplate?.let { cat ->
            put("calibratedAssessmentTemplate", JSONObject().apply {
                put("category", cat.category.name)
                put("whatAssessmentMeans", cat.whatAssessmentMeans)
                put("supportingEvidence", cat.supportingEvidence)
                put("challengingEvidence", cat.challengingEvidence)
                put("importantAssumptions", cat.importantAssumptions)
                put("limitations", cat.limitations)
                put("unresolvedQuestions", cat.unresolvedQuestions)
                put("whatCouldChangeAssessment", cat.whatCouldChangeAssessment)
            })
        }
    }

    fun envelopeToJson(env: AiAssistedProposalEnvelope): JSONObject = JSONObject().apply {
        put("id", env.id)
        put("dossierId", env.dossierId)
        put("capability", env.capability.name)
        put("schemaVersion", env.schemaVersion)
        put("requestSchemaVersion", env.requestSchemaVersion)
        put("responseSchemaVersion", env.responseSchemaVersion)
        put("timestampEpochMs", env.timestampEpochMs)
        put("modelProvider", env.modelProvider)
        put("providerModelIdentifier", env.providerModelIdentifier)
        if (!env.modelVersion.isNullOrBlank()) put("modelVersion", env.modelVersion)
        put("backendVersion", env.backendVersion)
        put("promptVersion", env.promptVersion)
        put("submittedInput", env.submittedInput)
        put("reviewState", env.reviewState.name)
        put("userReviewNotes", env.userReviewNotes)
        if (env.reviewedAtEpochMs != null) put("reviewedAtEpochMs", env.reviewedAtEpochMs)
        put("appliedItemIds", JSONArray().apply { env.appliedItemIds.forEach { put(it) } })
        put("proposal", proposalToJson(env.proposal))
    }

    fun envelopeFromJson(obj: JSONObject): AiAssistedProposalEnvelope? {
        return try {
            val proposalObj = obj.optJSONObject("proposal") ?: return null
            val proposal = proposalFromJson(proposalObj) ?: return null
            val cap = runCatching {
                AiInvestigationCapability.valueOf(obj.optString("capability", AiInvestigationCapability.CLAIM_DECOMPOSITION.name))
            }.getOrDefault(AiInvestigationCapability.CLAIM_DECOMPOSITION)
            val state = runCatching {
                AiProposalReviewState.valueOf(obj.optString("reviewState", AiProposalReviewState.PENDING_REVIEW.name))
            }.getOrDefault(AiProposalReviewState.PENDING_REVIEW)
            val applied = mutableListOf<String>()
            obj.optJSONArray("appliedItemIds")?.let { arr ->
                for (i in 0 until arr.length()) applied.add(arr.getString(i))
            }
            val schemaVer = obj.optString("schemaVersion", CURRENT_AI_SCHEMA_VERSION)
            AiAssistedProposalEnvelope(
                id = obj.optString("id", UUID.randomUUID().toString()),
                dossierId = obj.getString("dossierId"),
                capability = cap,
                schemaVersion = schemaVer,
                requestSchemaVersion = obj.optString("requestSchemaVersion", schemaVer),
                responseSchemaVersion = obj.optString("responseSchemaVersion", schemaVer),
                timestampEpochMs = obj.optLong("timestampEpochMs", 0L),
                modelProvider = obj.optString("modelProvider", proposal.modelProvider),
                providerModelIdentifier = obj.optString("providerModelIdentifier", "unspecified"),
                modelVersion = obj.optString("modelVersion", "").trim().takeIf { it.isNotEmpty() } ?: proposal.modelVersion,
                backendVersion = obj.optString("backendVersion", proposal.backendVersion),
                promptVersion = obj.optString("promptVersion", proposal.promptVersion),
                submittedInput = obj.optString("submittedInput", ""),
                proposal = proposal,
                reviewState = state,
                userReviewNotes = obj.optString("userReviewNotes", ""),
                reviewedAtEpochMs = if (obj.has("reviewedAtEpochMs") && !obj.isNull("reviewedAtEpochMs")) obj.getLong("reviewedAtEpochMs") else null,
                appliedItemIds = applied
            )
        } catch (_: Exception) {
            null
        }
    }

    fun proposalFromJson(root: JSONObject): AiClaimDecompositionProposal? {
        return try {
            val mcObj = root.optJSONObject("mainClaim") ?: return null
            val mainClaim = AiProposedMainClaim(
                statement = mcObj.getString("statement"),
                explicitVsImplied = runCatching {
                    ExplicitVsImpliedKind.valueOf(mcObj.optString("explicitVsImplied", ExplicitVsImpliedKind.EXPLICITLY_STATED.name))
                }.getOrDefault(ExplicitVsImpliedKind.EXPLICITLY_STATED),
                provenance = runCatching {
                    DossierProvenanceType.valueOf(mcObj.optString("provenance", DossierProvenanceType.UNVERIFIED_CLAIM.name))
                }.getOrDefault(DossierProvenanceType.UNVERIFIED_CLAIM),
                verificationStatus = runCatching {
                    AiVerificationStatus.valueOf(mcObj.optString("verificationStatus", AiVerificationStatus.UNVERIFIED_AI_PROPOSAL.name))
                }.getOrDefault(AiVerificationStatus.UNVERIFIED_AI_PROPOSAL),
                rationaleSummary = mcObj.optString("rationaleSummary", "")
            )

            val supporting = mutableListOf<AiProposedSubclaim>()
            root.optJSONArray("supportingClaims")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    supporting.add(
                        AiProposedSubclaim(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            wording = o.getString("wording"),
                            classification = runCatching {
                                SubclaimClassification.valueOf(o.optString("classification", SubclaimClassification.FACTUAL.name))
                            }.getOrDefault(SubclaimClassification.FACTUAL),
                            isExplicitlyStated = o.optBoolean("isExplicitlyStated", true),
                            whyItMatters = o.optString("whyItMatters", ""),
                            evidenceNeeded = o.optString("evidenceNeeded", ""),
                            provenance = runCatching {
                                DossierProvenanceType.valueOf(o.optString("provenance", DossierProvenanceType.UNVERIFIED_CLAIM.name))
                            }.getOrDefault(DossierProvenanceType.UNVERIFIED_CLAIM),
                            verificationStatus = runCatching {
                                AiVerificationStatus.valueOf(o.optString("verificationStatus", AiVerificationStatus.UNVERIFIED_AI_PROPOSAL.name))
                            }.getOrDefault(AiVerificationStatus.UNVERIFIED_AI_PROPOSAL)
                        )
                    )
                }
            }

            val assumptions = mutableListOf<AiProposedAssumption>()
            root.optJSONArray("embeddedAssumptions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    assumptions.add(
                        AiProposedAssumption(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            statement = o.getString("statement"),
                            isImplicitBridge = o.optBoolean("isImplicitBridge", true),
                            whyItMatters = o.optString("whyItMatters", ""),
                            provenance = runCatching {
                                DossierProvenanceType.valueOf(o.optString("provenance", DossierProvenanceType.INFERENCE.name))
                            }.getOrDefault(DossierProvenanceType.INFERENCE)
                        )
                    )
                }
            }

            val terms = mutableListOf<AiProposedTerm>()
            root.optJSONArray("importantTerms")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val pt = mutableListOf<String>()
                    o.optJSONArray("possibleTheologicalMeanings")?.let { pArr ->
                        for (j in 0 until pArr.length()) pt.add(pArr.getString(j))
                    }
                    terms.add(
                        AiProposedTerm(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            term = o.getString("term"),
                            ordinaryMeaning = o.optString("ordinaryMeaning", ""),
                            contextualMeaning = o.optString("contextualMeaning", ""),
                            possibleTheologicalMeanings = pt,
                            ambiguities = o.optString("ambiguities", ""),
                            definitionsRequiringVerification = o.optString("definitionsRequiringVerification", ""),
                            provenance = runCatching {
                                DossierProvenanceType.valueOf(o.optString("provenance", DossierProvenanceType.INTERPRETATION.name))
                            }.getOrDefault(DossierProvenanceType.INTERPRETATION)
                        )
                    )
                }
            }

            val implied = mutableListOf<AiProposedImpliedConclusion>()
            root.optJSONArray("impliedConclusions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    implied.add(
                        AiProposedImpliedConclusion(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            statement = o.getString("statement"),
                            reasoningSummary = o.optString("reasoningSummary", ""),
                            provenance = runCatching {
                                DossierProvenanceType.valueOf(o.optString("provenance", DossierProvenanceType.INFERENCE.name))
                            }.getOrDefault(DossierProvenanceType.INFERENCE)
                        )
                    )
                }
            }

            val questions = mutableListOf<AiProposedClarificationQuestion>()
            root.optJSONArray("questionsRequiringClarification")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    questions.add(
                        AiProposedClarificationQuestion(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            question = o.getString("question"),
                            whyItMatters = o.optString("whyItMatters", ""),
                            provenance = DossierProvenanceType.OPEN_QUESTION
                        )
                    )
                }
            }

            val citations = mutableListOf<AiProposedCitation>()
            root.optJSONArray("proposedCitations")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    citations.add(
                        AiProposedCitation(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            sourceTitle = o.getString("sourceTitle"),
                            passageOrLocation = o.optString("passageOrLocation", ""),
                            proposedRelevance = o.optString("proposedRelevance", ""),
                            sourceDistinction = runCatching {
                                AiSourceDistinctionStatus.valueOf(o.optString("sourceDistinction", AiSourceDistinctionStatus.AI_PROPOSED_CITATION.name))
                            }.getOrDefault(AiSourceDistinctionStatus.AI_PROPOSED_CITATION),
                            provenance = DossierProvenanceType.UNVERIFIED_CLAIM,
                            verificationStatus = AiVerificationStatus.UNVERIFIED_AI_PROPOSAL
                        )
                    )
                }
            }

            val assessment = root.optJSONObject("calibratedAssessmentTemplate")?.let { a ->
                AiCalibratedAssessmentProposal(
                    category = runCatching {
                        EvidentialAssessmentCategory.valueOf(a.optString("category", EvidentialAssessmentCategory.UNVERIFIED.name))
                    }.getOrDefault(EvidentialAssessmentCategory.UNVERIFIED),
                    whatAssessmentMeans = a.optString("whatAssessmentMeans", ""),
                    supportingEvidence = a.optString("supportingEvidence", ""),
                    challengingEvidence = a.optString("challengingEvidence", ""),
                    importantAssumptions = a.optString("importantAssumptions", ""),
                    limitations = a.optString("limitations", ""),
                    unresolvedQuestions = a.optString("unresolvedQuestions", ""),
                    whatCouldChangeAssessment = a.optString("whatCouldChangeAssessment", "")
                )
            }

            val lims = mutableListOf<String>()
            root.optJSONArray("knownLimitations")?.let { arr ->
                for (i in 0 until arr.length()) lims.add(arr.getString(i))
            }
            val unres = mutableListOf<String>()
            root.optJSONArray("unresolvedQuestions")?.let { arr ->
                for (i in 0 until arr.length()) unres.add(arr.getString(i))
            }

            val schemaVer = root.optString("schemaVersion", CURRENT_AI_SCHEMA_VERSION)
            AiClaimDecompositionProposal(
                proposalId = root.optString("proposalId", UUID.randomUUID().toString()),
                schemaVersion = schemaVer,
                requestSchemaVersion = root.optString("requestSchemaVersion", schemaVer),
                responseSchemaVersion = root.optString("responseSchemaVersion", schemaVer),
                capability = runCatching {
                    AiInvestigationCapability.valueOf(root.optString("capability", AiInvestigationCapability.CLAIM_DECOMPOSITION.name))
                }.getOrDefault(AiInvestigationCapability.CLAIM_DECOMPOSITION),
                generatedAtEpochMs = root.optLong("generatedAtEpochMs", 0L),
                modelProvider = root.optString("modelProvider", "unspecified"),
                providerModelIdentifier = root.optString("providerModelIdentifier", "unspecified"),
                modelVersion = root.optString("modelVersion", "").trim().takeIf { it.isNotEmpty() },
                backendVersion = root.optString("backendVersion", "unspecified"),
                promptVersion = root.optString("promptVersion", "unspecified"),
                originalStatementEcho = root.optString("originalStatementEcho", ""),
                mainClaim = mainClaim,
                supportingClaims = supporting,
                embeddedAssumptions = assumptions,
                importantTerms = terms,
                impliedConclusions = implied,
                questionsRequiringClarification = questions,
                proposedCitations = citations,
                calibratedAssessmentTemplate = assessment,
                reasoningSummary = root.optString("reasoningSummary", ""),
                knownLimitations = lims,
                unresolvedQuestions = unres,
                epistemicBoundaryNotice = root.optString("epistemicBoundaryNotice", "")
            )
        } catch (_: Exception) {
            null
        }
    }
}
