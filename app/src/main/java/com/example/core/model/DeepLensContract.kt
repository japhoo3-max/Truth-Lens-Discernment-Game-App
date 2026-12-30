package com.example.core.model

/**
 * DEEP LENS™ INVESTIGATION ENGINE — INTEGRATION CONTRACT SPECIFICATION
 * Schema Version: 1.0.0
 *
 * This file defines the integration boundary, data constraints, and demonstration
 * dataset for transferring claim investigations from Truth Lens (Discernment Game)
 * to a future Deep Lens Investigation Engine.
 *
 * DESIGN PRINCIPLES:
 * 1. Offline-First: Game functions completely without any investigation engine.
 * 2. Asymmetric Responsibility: Game trains discernment heuristics; Engine performs deeper inquiry.
 * 3. Epistemic Humility: High game scores do NOT prove theological truth.
 * 4. Preserved Uncertainty: Provisional conclusions are never converted into dogmatic truth.
 * 5. Strict Provenance: Player input, game scoring, and verified sources remain distinct.
 */
object DeepLensContract {

    const val CURRENT_SCHEMA_VERSION = "1.0.0"
    const val DEFAULT_CAMPAIGN_ID = "learn_to_see"

    /**
     * Specification of required and optional fields for Deep Lens receivers.
     */
    val SPECIFICATION = """
        DEEP LENS INVESTIGATION ENGINE HANDOFF CONTRACT v1.0.0
        
        REQUIRED FIELDS:
        - id: String (UUID v4)
        - schemaVersion: String (Semver, e.g. "1.0.0")
        - createdAtEpochMs: Long
        - lastModifiedEpochMs: Long
        - sourceCampaignId: String
        - sourceLevelNumber: Int
        - originalClaimText: String (Exact unaltered claim string)
        - isFromUnfinishedDraft: Boolean
        
        OPTIONAL FIELDS (Omit or set null when not authored; NEVER fabricate):
        - decomposedSubclaims: List<String>
        - keyTermsToDefine: List<{ term: String, definition: String?, provenance: String }>
        - evidenceToExamine: List<{ content: String, provenance: String, isVerified: Boolean }>
        - contextualQuestions: List<{ content: String, provenance: String }>
        - identifiedAssumptions: List<{ content: String, provenance: String }>
        - strongestSupportingArgument: { content: String, provenance: String }
        - strongestCounterargument: { content: String, provenance: String }
        - provisionalConclusion: { verdictText: String, isProvisional: Boolean, confidenceRating: String?, uncertaintyReason: String?, provenance: String }
        - nextInvestigativeSteps: List<{ content: String, provenance: String }>
        - unresolvedQuestions: List<{ content: String, provenance: String }>
        - gameGeneratedFeedback: { structuralCompleteness: String, observableIndicators: List<String>, limitationsNotice: String }
        - gameScoreMetadata: { scoreEarned: Int, isMastered: Boolean, maxScore: Int }
        
        PROVENANCE CONTRACT:
        - PLAYER_INPUT: User authored; uncorroborated by definition.
        - GAME_FEEDBACK: Algorithmic educational indicators; non-authoritative.
        - VERIFIED_SOURCE: Documented canonical/manuscript record.
        - UNVERIFIED_CLAIM: Empirical/historical assertions requiring testing.
        
        UNCERTAINTY PRESERVATION:
        - isProvisional MUST remain true for player-derived conclusions.
        - Receivers MUST NOT convert lack of evidence into proof of falsehood.
    """.trimIndent()

    /**
     * Demonstration dataset using the prescribed hypothetical claim.
     * Clearly labeled as demonstration data for testing and contract verification.
     */
    val DEMONSTRATION_DOSSIER_JSON = """
    {
      "id": "demo-transfer-test-0001",
      "schemaVersion": "1.0.0",
      "createdAtEpochMs": 1730372400000,
      "lastModifiedEpochMs": 1730372400000,
      "sourceCampaignId": "learn_to_see",
      "sourceLevelNumber": 12,
      "sourceLevelTitle": "The Transfer Test",
      "isFromUnfinishedDraft": false,
      "originalClaimText": "Because Christians have the Holy Spirit, every spiritual impression a Christian receives should be treated as God's direct revelation.",
      "decomposedSubclaims": [
        "Subclaim 1: Believers possess the indwelling presence of the Holy Spirit.",
        "Subclaim 2: Subjective internal impressions during prayer are identical in authority to inerrant divine revelation."
      ],
      "keyTermsToDefine": [
        {
          "term": "Spiritual impression",
          "definition": "Subjective feeling, thought, or intuitive sense experienced in prayer or contemplation.",
          "provenance": "PLAYER_INPUT"
        },
        {
          "term": "Direct revelation",
          "definition": "Authoritative, inerrant divine communication equivalent in binding authority to Scripture.",
          "provenance": "PLAYER_INPUT"
        },
        {
          "term": "Biblical testing",
          "definition": "Evaluating impressions against written apostolic doctrine and communal discernment.",
          "provenance": "PLAYER_INPUT"
        }
      ],
      "evidenceToExamine": [
        {
          "content": "Apostolic instructions regarding testing: 1 Thessalonians 5:19-22 ('Test all things; hold fast what is good') and 1 John 4:1 ('Test the spirits, whether they are of God').",
          "provenance": "PLAYER_INPUT",
          "isVerified": false
        },
        {
          "content": "Berean practice in Acts 17:11: Examining the Scriptures daily to verify apostolic teaching.",
          "provenance": "PLAYER_INPUT",
          "isVerified": false
        }
      ],
      "contextualQuestions": [
        {
          "content": "Does 1 Corinthians 14 imply prophetic impressions in the church were subject to peer evaluation and weighing rather than accepted unconditionally?",
          "provenance": "PLAYER_INPUT"
        }
      ],
      "identifiedAssumptions": [
        {
          "content": "Hidden bridge assumption: That the human receiver's mind, emotions, and subconscious channel the Spirit's guidance with zero human distortion, emotional projection, or fallibility.",
          "provenance": "PLAYER_INPUT"
        }
      ],
      "strongestSupportingArgument": {
        "content": "Believers rightly cherish the active, living presence of the Holy Spirit who comforts, illuminates Scripture, and prompts believers in personal prayer (Romans 8:14-16).",
        "provenance": "PLAYER_INPUT"
      },
      "strongestCounterargument": {
        "content": "Scripture explicitly commands testing spiritual experiences against God's written word, acknowledges human heart deceit (Jeremiah 17:9), and maintains a qualitative distinction between inerrant Scripture and fallible human impressions.",
        "provenance": "PLAYER_INPUT"
      },
      "provisionalConclusion": {
        "verdictText": "Requires testing against Scripture: The Spirit guides, but subjective impressions are fallible human experiences, not direct inerrant revelation.",
        "isProvisional": true,
        "confidenceRating": "VERY_CONFIDENT",
        "uncertaintyReason": null,
        "provenance": "PLAYER_INPUT"
      },
      "nextInvestigativeSteps": [
        {
          "content": "Examine historical church responses to the Montanist crisis in the late 2nd century regarding claims of direct extra-biblical revelation.",
          "provenance": "PLAYER_INPUT"
        }
      ],
      "unresolvedQuestions": [
        {
          "content": "How should a local church community practically evaluate and test impressions reported by members during prayer?",
          "provenance": "OPEN_QUESTION"
        }
      ],
      "gameScoreMetadata": {
        "scoreEarned": 95,
        "isMastered": true,
        "maxScore": 100
      },
      "gameGeneratedFeedback": {
        "structuralCompleteness": "8 of 8 investigation sections completed.",
        "observableIndicators": [
          "Scriptural Anchoring: Grounded evaluation in biblical texts (e.g. 1 Thess 5:21, 1 John 4:1)",
          "Human Fallibility Recognized: Distinguished fallible human impressions from inerrant revelation",
          "Apostolic Testing Duty: Affirmed the biblical mandate to test all claims rather than accepting impressions uncritically",
          "Charitable Steelman: Honored the legitimate work, comfort, and presence of the Holy Spirit in prayer",
          "Calibrated Synthesis: Selected nuanced, non-binary verdict balancing divine guidance with scriptural testing"
        ],
        "calibrationMessage": "Well Calibrated: Your confidence was grounded in sound identification of the proposition and premises.",
        "limitationsNotice": "Transparent Evaluation Notice: This assessment is conducted locally offline using structural completeness criteria and observable discernment indicators. It cannot evaluate subjective spiritual intent or doctrinal authority."
      },
      "educationalNotice": "Truth Lens game scoring and feedback evaluate reasoning method and structural completeness. They do not constitute an authoritative theological or historical verdict."
    }
    """.trimIndent()
}
