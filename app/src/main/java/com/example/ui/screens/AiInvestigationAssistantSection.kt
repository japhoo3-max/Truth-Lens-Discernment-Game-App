package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.model.*
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

/**
 * Phase 14: AI-Assisted Deep Lens Investigation Engine UI Components.
 *
 * Strictly enforces epistemic integrity:
 * - Always displays honest backend status (no fabricated/simulated AI responses).
 * - Always presents Privacy & Transmission Disclosure before sending any claim text.
 * - Tags all AI outputs as UNVERIFIED AI PROPOSALS requiring explicit human review.
 */

@Composable
fun AiOverviewStatusCard(
    dossier: InvestigationDossier,
    isBackendConfigured: Boolean,
    onOpenDecomposeTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pendingCount = dossier.aiProposals.count { it.reviewState == AiProposalReviewState.PENDING_REVIEW }
    val totalCount = dossier.aiProposals.size

    Card(
        colors = CardDefaults.cardColors(containerColor = DeepSlate),
        border = BorderStroke(1.dp, if (isBackendConfigured) ApertureCyan.copy(alpha = 0.6f) else LensBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_overview_status_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = "AI Investigation Assistant Status",
                        tint = if (isBackendConfigured) ApertureCyan else AmberIllumination,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "AI INVESTIGATION ASSISTANT",
                        style = MaterialTheme.typography.labelMedium,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isBackendConfigured) ApertureCyan.copy(alpha = 0.16f) else AmberIllumination.copy(alpha = 0.16f),
                    border = BorderStroke(
                        0.5.dp,
                        if (isBackendConfigured) ApertureCyan else AmberIllumination
                    )
                ) {
                    Text(
                        text = if (isBackendConfigured) "BACKEND READY" else "OFFLINE / NO BACKEND",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBackendConfigured) ApertureCyan else AmberIllumination,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = if (isBackendConfigured) {
                    "Claim Decomposition assistant is available via authenticated backend. All AI outputs remain unverified proposals until reviewed."
                } else {
                    "AI Backend: Not Configured (Offline Mode). TRUTH LENS™ does not embed Gemini API keys in the app; all offline investigation tools remain fully functional."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (totalCount > 0) {
                Text(
                    text = "Recorded AI Proposals: $totalCount (${pendingCount} pending review)",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onOpenDecomposeTab,
                border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("ai_overview_open_decompose_button")
            ) {
                Text("Open Claim Decomposition & AI Assistant", color = ApertureCyan)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiClaimDecompositionAssistantCard(
    dossier: InvestigationDossier,
    isBackendConfigured: Boolean,
    isRequestInProgress: Boolean,
    aiStatusMessage: String?,
    aiErrorMessage: String?,
    aiErrorIssues: List<String>,
    initialFocusPrompt: String?,
    onRequestDecomposition: (focusQuestion: String?) -> Unit,
    onCancelRequest: () -> Unit = {},
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focusQuestionInput by remember(dossier.id, initialFocusPrompt) {
        mutableStateOf(initialFocusPrompt ?: "")
    }
    var showCapabilitiesMatrix by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = DeepSlate),
        border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_claim_decomposition_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI Claim Decomposition",
                        tint = ApertureCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "AI-ASSISTED CLAIM DECOMPOSITION",
                        style = MaterialTheme.typography.labelMedium,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold
                    )
                }

                TextButton(
                    onClick = { showCapabilitiesMatrix = !showCapabilitiesMatrix },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = if (showCapabilitiesMatrix) "Hide Scope" else "8 Capabilities",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberIllumination
                    )
                }
            }

            Text(
                text = "“TRUTH LENS uses AI to teach users how to become less dependent on AI for discernment.” " +
                    "AI proposals separate explicit claims, implied conclusions, assumptions, and terms—and always require your review.",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Serif),
                color = TextSecondary
            )

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = LensCardBackground,
                border = BorderStroke(
                    0.5.dp,
                    if (isBackendConfigured) ApertureCyan.copy(alpha = 0.5f) else AmberIllumination.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isBackendConfigured) Icons.Default.VerifiedUser else Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = if (isBackendConfigured) ApertureCyan else AmberIllumination,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isBackendConfigured) {
                            "Authenticated backend connected. Privacy disclosure appears before each request."
                        } else {
                            "AI Backend Not Configured (Offline Mode). Clicking Request shows the privacy boundary and returns an honest offline status without altering your dossier."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            }

            if (showCapabilitiesMatrix) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = LensCardBackground,
                    border = BorderStroke(0.5.dp, LensBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "PHASE 14 ARCHITECTURE SCOPE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureCyan,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AiInvestigationCapability.values().forEach { cap ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (cap.isImplementedInClient) {
                                        ApertureCyan.copy(alpha = 0.16f)
                                    } else {
                                        MidnightNavy
                                    },
                                    border = BorderStroke(
                                        0.5.dp,
                                        if (cap.isImplementedInClient) ApertureCyan else LensBorder
                                    )
                                ) {
                                    Text(
                                        text = if (cap.isImplementedInClient) {
                                            "${cap.label}: Active"
                                        } else {
                                            "${cap.label}: Planned"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (cap.isImplementedInClient) ApertureCyan else TextMuted,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = focusQuestionInput,
                onValueChange = { focusQuestionInput = it },
                label = { Text("Optional focus question for decomposition") },
                placeholder = { Text("e.g., Which hidden assumptions connect the text to this doctrinal claim?") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ApertureCyan,
                    unfocusedBorderColor = LensBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = ApertureCyan,
                    unfocusedLabelColor = TextMuted
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_focus_question_input")
            )

            if (!aiStatusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ApertureCyan.copy(alpha = 0.14f),
                    border = BorderStroke(0.5.dp, ApertureCyan),
                    modifier = Modifier.testTag("ai_status_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = aiStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissMessages,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss status", tint = ApertureCyan)
                        }
                    }
                }
            }

            if (!aiErrorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFF6B6B).copy(alpha = 0.14f),
                    border = BorderStroke(0.5.dp, Color(0xFFFF6B6B)),
                    modifier = Modifier.testTag("ai_error_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = aiErrorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFB4AB),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissMessages,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Dismiss error", tint = Color(0xFFFFB4AB))
                            }
                        }
                        aiErrorIssues.forEach { issue ->
                            Text(
                                text = "• $issue",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFB4AB)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onRequestDecomposition(focusQuestionInput.trim().takeIf { it.isNotEmpty() })
                    },
                    enabled = !isRequestInProgress,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ApertureCyan,
                        contentColor = MidnightNavy
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("request_ai_decomposition_button")
                ) {
                    if (isRequestInProgress) {
                        CircularProgressIndicator(
                            color = MidnightNavy,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Validating & Requesting...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Psychology, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Request AI Claim Decomposition", fontWeight = FontWeight.Bold)
                    }
                }
                if (isRequestInProgress) {
                    OutlinedButton(
                        onClick = onCancelRequest,
                        border = BorderStroke(1.dp, Color(0xFFFF6B6B)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("cancel_ai_request_button")
                    ) {
                        Text("Cancel", color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiProposalReviewCard(
    envelope: AiAssistedProposalEnvelope,
    onAcceptSelected: (
        selectedSubclaims: List<AiProposedSubclaim>,
        selectedTerms: List<AiProposedTerm>,
        selectedAssumptions: List<AiProposedAssumption>,
        selectedQuestions: List<AiProposedClarificationQuestion>,
        selectedCitations: List<AiProposedCitation>,
        editedNotes: String,
        wasEdited: Boolean
    ) -> Unit,
    onReject: (reasonNote: String) -> Unit,
    onRequestClarification: (questionText: String) -> Unit,
    onCompareInterpretation: () -> Unit,
    onAskForEvidence: () -> Unit,
    onMarkUnverified: () -> Unit,
    onSaveQuestionsAsOpenQuestions: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val proposal = envelope.proposal
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }

    var selectedSubclaimIds by remember(envelope.id) {
        mutableStateOf(proposal.supportingClaims.map { it.id }.toSet())
    }
    var selectedTermIds by remember(envelope.id) {
        mutableStateOf(proposal.importantTerms.map { it.id }.toSet())
    }
    var selectedAssumptionIds by remember(envelope.id) {
        mutableStateOf(proposal.embeddedAssumptions.map { it.id }.toSet())
    }
    var selectedQuestionIds by remember(envelope.id) {
        mutableStateOf(proposal.questionsRequiringClarification.map { it.id }.toSet())
    }
    var selectedCitationIds by remember(envelope.id) {
        mutableStateOf(emptySet<String>()) // Citations require affirmative selection; unchecked by default
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var showClarifyDialog by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }

    val stateColor = when (envelope.reviewState) {
        AiProposalReviewState.PENDING_REVIEW -> AmberIllumination
        AiProposalReviewState.ACCEPTED, AiProposalReviewState.ACCEPTED_WITH_EDITS -> ApertureCyan
        AiProposalReviewState.REJECTED -> Color(0xFFFF6B6B)
        else -> TextSecondary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = LensCardBackground),
        border = BorderStroke(1.dp, stateColor.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_proposal_card_${envelope.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Epistemic Badges & Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AmberIllumination.copy(alpha = 0.16f),
                    border = BorderStroke(0.5.dp, AmberIllumination)
                ) {
                    Text(
                        text = "UNVERIFIED AI PROPOSAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = stateColor.copy(alpha = 0.16f),
                    border = BorderStroke(0.5.dp, stateColor)
                ) {
                    Text(
                        text = envelope.reviewState.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = stateColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            val versionSuffix = envelope.modelVersion?.let { " ($it)" } ?: ""
            Text(
                text = "Provider: ${envelope.modelProvider} · Model: ${envelope.providerModelIdentifier}$versionSuffix\n" +
                    "Backend: ${envelope.backendVersion} · Prompt: ${envelope.promptVersion} · " +
                    "Schema: req v${envelope.requestSchemaVersion} / resp v${envelope.responseSchemaVersion} · " +
                    dateFormat.format(Date(envelope.timestampEpochMs)),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )

            // Epistemic Boundary Notice
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = DeepSlate,
                border = BorderStroke(0.5.dp, LensBorder)
            ) {
                Text(
                    text = proposal.epistemicBoundaryNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberIllumination,
                    modifier = Modifier.padding(10.dp)
                )
            }

            // Main Claim
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "PROPOSED MAIN CLAIM (${proposal.mainClaim.explicitVsImplied.label.uppercase()} · ${proposal.mainClaim.provenance.label.uppercase()})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = proposal.mainClaim.statement,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                if (proposal.mainClaim.rationaleSummary.isNotBlank()) {
                    Text(
                        text = proposal.mainClaim.rationaleSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Reasoning Summary & Known Limitations
            Text(
                text = "Reasoning Summary: ${proposal.reasoningSummary}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (proposal.knownLimitations.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "KNOWN LIMITATIONS OF THIS AI PROPOSAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold
                    )
                    proposal.knownLimitations.forEach { lim ->
                        Text("• $lim", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
            }

            // Supporting Subclaims (Selectable)
            if (proposal.supportingClaims.isNotEmpty()) {
                Text(
                    text = "PROPOSED SUBCLAIMS (${proposal.supportingClaims.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                proposal.supportingClaims.forEach { sc ->
                    val checked = selectedSubclaimIds.contains(sc.id)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DeepSlate,
                        border = BorderStroke(0.5.dp, if (checked) ApertureCyan else LensBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedSubclaimIds = if (isChecked) {
                                        selectedSubclaimIds + sc.id
                                    } else {
                                        selectedSubclaimIds - sc.id
                                    }
                                }
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                val expLabel = if (sc.isExplicitlyStated) "EXPLICIT" else "IMPLIED / INFERRED"
                                Text(
                                    text = "[${sc.classification.name} · $expLabel · ${sc.provenance.label}]",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sc.isExplicitlyStated) ApertureCyan else AmberIllumination,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(sc.wording, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                if (sc.whyItMatters.isNotBlank()) {
                                    Text("Why it matters: ${sc.whyItMatters}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                                if (sc.evidenceNeeded.isNotBlank()) {
                                    Text("Evidence needed: ${sc.evidenceNeeded}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }

            // Important Terms (Selectable)
            if (proposal.importantTerms.isNotEmpty()) {
                Text(
                    text = "PROPOSED KEY TERMS (${proposal.importantTerms.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                proposal.importantTerms.forEach { term ->
                    val checked = selectedTermIds.contains(term.id)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                selectedTermIds = if (isChecked) selectedTermIds + term.id else selectedTermIds - term.id
                            }
                        )
                        Column(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
                            Text(
                                text = "${term.term} (${term.provenance.label})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (term.contextualMeaning.isNotBlank()) {
                                Text("Contextual: ${term.contextualMeaning}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            if (term.ambiguities.isNotBlank()) {
                                Text("Ambiguity: ${term.ambiguities}", style = MaterialTheme.typography.labelSmall, color = AmberIllumination)
                            }
                        }
                    }
                }
            }

            // Embedded Assumptions (Selectable)
            if (proposal.embeddedAssumptions.isNotEmpty()) {
                Text(
                    text = "EMBEDDED ASSUMPTIONS (${proposal.embeddedAssumptions.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                proposal.embeddedAssumptions.forEach { assumption ->
                    val checked = selectedAssumptionIds.contains(assumption.id)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                selectedAssumptionIds = if (isChecked) {
                                    selectedAssumptionIds + assumption.id
                                } else {
                                    selectedAssumptionIds - assumption.id
                                }
                            }
                        )
                        Column(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
                            Text(
                                text = assumption.statement,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            if (assumption.whyItMatters.isNotBlank()) {
                                Text(assumption.whyItMatters, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                        }
                    }
                }
            }

            // Implied Conclusions (Read-only analytical distinction)
            if (proposal.impliedConclusions.isNotEmpty()) {
                Text(
                    text = "IMPLIED CONCLUSIONS (${proposal.impliedConclusions.size} — INFERENCE ONLY)",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold
                )
                proposal.impliedConclusions.forEach { imp ->
                    Text(
                        text = "• ${imp.statement} (${imp.provenance.label})",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Questions Requiring Clarification (Selectable)
            if (proposal.questionsRequiringClarification.isNotEmpty()) {
                Text(
                    text = "QUESTIONS REQUIRING CLARIFICATION (${proposal.questionsRequiringClarification.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                proposal.questionsRequiringClarification.forEach { q ->
                    val checked = selectedQuestionIds.contains(q.id)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                selectedQuestionIds = if (isChecked) selectedQuestionIds + q.id else selectedQuestionIds - q.id
                            }
                        )
                        Text(
                            text = q.question,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f).padding(top = 10.dp)
                        )
                    }
                }
            }

            // Proposed Citations (Strictly Unverified)
            if (proposal.proposedCitations.isNotEmpty()) {
                Text(
                    text = "AI-SUGGESTED REFERENCES (UNVERIFIED · WORDING UNCHECKED)",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold
                )
                proposal.proposedCitations.forEach { cit ->
                    val checked = selectedCitationIds.contains(cit.id)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                selectedCitationIds = if (isChecked) selectedCitationIds + cit.id else selectedCitationIds - cit.id
                            }
                        )
                        Column(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
                            Text(
                                text = "${cit.sourceTitle} ${cit.passageOrLocation}".trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "[${cit.sourceDistinction.label}] — Requires manual verification before relying on it.",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberIllumination
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = LensBorder)

            // All 8 Human-Review Actions
            Text(
                text = "USER REVIEW ACTIONS (HUMAN JUDGMENT REQUIRED)",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                fontWeight = FontWeight.Bold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        onAcceptSelected(
                            proposal.supportingClaims.filter { selectedSubclaimIds.contains(it.id) },
                            proposal.importantTerms.filter { selectedTermIds.contains(it.id) },
                            proposal.embeddedAssumptions.filter { selectedAssumptionIds.contains(it.id) },
                            proposal.questionsRequiringClarification.filter { selectedQuestionIds.contains(it.id) },
                            proposal.proposedCitations.filter { selectedCitationIds.contains(it.id) },
                            "",
                            false
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ApertureCyan,
                        contentColor = MidnightNavy
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_accept_proposal_button_${envelope.id}")
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Accept into Dossier", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { showEditDialog = true },
                    border = BorderStroke(1.dp, AmberIllumination),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_edit_proposal_button_${envelope.id}")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = AmberIllumination, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit Before Accepting", color = AmberIllumination)
                }

                OutlinedButton(
                    onClick = { showRejectDialog = true },
                    border = BorderStroke(1.dp, Color(0xFFFF6B6B)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_reject_proposal_button_${envelope.id}")
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFFF6B6B), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reject", color = Color(0xFFFF6B6B))
                }

                OutlinedButton(
                    onClick = { showClarifyDialog = true },
                    border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_clarify_proposal_button_${envelope.id}")
                ) {
                    Text("Request Clarification", color = ApertureCyan)
                }

                OutlinedButton(
                    onClick = onCompareInterpretation,
                    border = BorderStroke(1.dp, LensBorder),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_compare_interpretation_button_${envelope.id}")
                ) {
                    Text("Compare Interpretation", color = TextPrimary)
                }

                OutlinedButton(
                    onClick = onAskForEvidence,
                    border = BorderStroke(1.dp, LensBorder),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_ask_evidence_button_${envelope.id}")
                ) {
                    Text("Ask for Evidence", color = TextPrimary)
                }

                OutlinedButton(
                    onClick = onMarkUnverified,
                    border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_mark_unverified_button_${envelope.id}")
                ) {
                    Text("Mark Unverified", color = AmberIllumination)
                }

                OutlinedButton(
                    onClick = {
                        val qs = proposal.questionsRequiringClarification
                            .filter { selectedQuestionIds.contains(it.id) || selectedQuestionIds.isEmpty() }
                            .map { it.question }
                            .ifEmpty { proposal.unresolvedQuestions }
                        onSaveQuestionsAsOpenQuestions(qs)
                    },
                    border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_save_open_questions_button_${envelope.id}")
                ) {
                    Text("Save as Open Question", color = ApertureCyan)
                }
            }
        }
    }

    if (showEditDialog) {
        AiEditProposalBeforeAcceptDialog(
            proposal = proposal,
            selectedSubclaimIds = selectedSubclaimIds,
            selectedTermIds = selectedTermIds,
            selectedAssumptionIds = selectedAssumptionIds,
            selectedQuestionIds = selectedQuestionIds,
            selectedCitationIds = selectedCitationIds,
            onDismiss = { showEditDialog = false },
            onConfirmEditedAccept = { editedSubclaims, editedTerms, reviewNote ->
                showEditDialog = false
                onAcceptSelected(
                    editedSubclaims,
                    editedTerms,
                    proposal.embeddedAssumptions.filter { selectedAssumptionIds.contains(it.id) },
                    proposal.questionsRequiringClarification.filter { selectedQuestionIds.contains(it.id) },
                    proposal.proposedCitations.filter { selectedCitationIds.contains(it.id) },
                    reviewNote,
                    true
                )
            }
        )
    }

    if (showClarifyDialog) {
        var clarifyInput by remember {
            mutableStateOf(
                proposal.questionsRequiringClarification.firstOrNull()?.question
                    ?: "Clarify the boundary between explicit claims and inferred premises."
            )
        }
        Dialog(onDismissRequest = { showClarifyDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LensCardBackground,
                border = BorderStroke(1.dp, ApertureCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Request Focused Clarification",
                        style = MaterialTheme.typography.titleSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = clarifyInput,
                        onValueChange = { clarifyInput = it },
                        label = { Text("Clarification question") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { showClarifyDialog = false },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                showClarifyDialog = false
                                onRequestClarification(clarifyInput.trim())
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ApertureCyan, contentColor = MidnightNavy),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Prepare Request", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showRejectDialog) {
        var reasonInput by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showRejectDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LensCardBackground,
                border = BorderStroke(1.dp, Color(0xFFFF6B6B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Reject AI Proposal",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFFFF6B6B),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Rejecting leaves your dossier claims, evidence, and conclusions completely untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = reasonInput,
                        onValueChange = { reasonInput = it },
                        label = { Text("Optional rejection note") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { showRejectDialog = false },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                showRejectDialog = false
                                onReject(reasonInput)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFF6B6B),
                                contentColor = MidnightNavy
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Confirm Reject", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiEditProposalBeforeAcceptDialog(
    proposal: AiClaimDecompositionProposal,
    selectedSubclaimIds: Set<String>,
    selectedTermIds: Set<String>,
    selectedAssumptionIds: Set<String>,
    selectedQuestionIds: Set<String>,
    selectedCitationIds: Set<String>,
    onDismiss: () -> Unit,
    onConfirmEditedAccept: (
        editedSubclaims: List<AiProposedSubclaim>,
        editedTerms: List<AiProposedTerm>,
        reviewNote: String
    ) -> Unit
) {
    val editableSubclaims = remember(proposal.proposalId, selectedSubclaimIds) {
        mutableStateListOf<AiProposedSubclaim>().apply {
            addAll(proposal.supportingClaims.filter { selectedSubclaimIds.contains(it.id) })
        }
    }
    val editableTerms = remember(proposal.proposalId, selectedTermIds) {
        mutableStateListOf<AiProposedTerm>().apply {
            addAll(proposal.importantTerms.filter { selectedTermIds.contains(it.id) })
        }
    }
    var reviewNote by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = LensCardBackground,
            border = BorderStroke(1.dp, AmberIllumination),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_edit_before_accept_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Edit AI Proposal Before Integrating",
                    style = MaterialTheme.typography.titleSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Refine AI-suggested wording before adding items to your dossier. Items remain tagged with AI-assisted origin and your review.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                editableSubclaims.forEachIndexed { idx, sc ->
                    OutlinedTextField(
                        value = sc.wording,
                        onValueChange = { updatedText ->
                            editableSubclaims[idx] = sc.copy(wording = updatedText)
                        },
                        label = { Text("Subclaim #${idx + 1} wording") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                editableTerms.forEachIndexed { idx, t ->
                    OutlinedTextField(
                        value = t.contextualMeaning.ifBlank { t.ordinaryMeaning },
                        onValueChange = { updatedMeaning ->
                            editableTerms[idx] = t.copy(contextualMeaning = updatedMeaning)
                        },
                        label = { Text("Term '${t.term}' proposed meaning") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = "Additional selected items to commit: ${selectedAssumptionIds.size} assumption(s), " +
                        "${selectedQuestionIds.size} question(s), ${selectedCitationIds.size} unverified citation(s).",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                OutlinedTextField(
                    value = reviewNote,
                    onValueChange = { reviewNote = it },
                    label = { Text("User review notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Cancel", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirmEditedAccept(
                                editableSubclaims.toList(),
                                editableTerms.toList(),
                                reviewNote
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberIllumination,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ai_edit_confirm_accept_button")
                    ) {
                        Text("Commit Edited Items", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AiTransmissionDisclosureDialog(
    disclosure: AiTransmissionDisclosure,
    onConfirmSend: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = LensCardBackground,
            border = BorderStroke(1.dp, ApertureCyan),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_transmission_disclosure_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PrivacyTip,
                        contentDescription = "Privacy Disclosure",
                        tint = ApertureCyan
                    )
                    Text(
                        text = "PRIVACY & TRANSMISSION DISCLOSURE",
                        style = MaterialTheme.typography.titleSmall,
                        color = ApertureCyan,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Destination: ${disclosure.destinationDescription}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )

                Text(
                    text = "Session Auth: ${if (disclosure.isSessionAuthenticated) "Bearer token attached" else "No active session token"} · " +
                        "Payload size: ${disclosure.payloadBytesUtf8} bytes (UTF-8)",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DeepSlate,
                    border = BorderStroke(0.5.dp, LensBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "DATA INCLUDED IN THIS REQUEST:",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureCyan,
                            fontWeight = FontWeight.Bold
                        )
                        disclosure.transmittedFieldSummary.forEach { field ->
                            Text("• $field", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DeepSlate,
                    border = BorderStroke(0.5.dp, ApertureCyan.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "STRICTLY EXCLUDED FROM TRANSMISSION:",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberIllumination,
                            fontWeight = FontWeight.Bold
                        )
                        disclosure.excludedDataGuarantees.forEach { guarantee ->
                            Text("✓ $guarantee", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ai_disclosure_cancel_button")
                    ) {
                        Text("Cancel", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onConfirmSend,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ApertureCyan,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ai_disclosure_confirm_button")
                    ) {
                        Text(
                            text = if (disclosure.isBackendConfigured) "Confirm & Send" else "Proceed (Check Status)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
