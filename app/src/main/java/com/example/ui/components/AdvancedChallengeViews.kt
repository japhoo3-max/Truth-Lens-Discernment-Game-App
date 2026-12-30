package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.*
import com.example.ui.theme.*

// ---------------------------------------------------------
// Level 7: Find the Assumption Challenge View
// ---------------------------------------------------------
@Composable
fun FindAssumptionChallengeView(
    data: FindAssumptionData,
    selectedOptionId: String?,
    selectedAssumptionIds: Set<String>,
    selectedBridgeOutcomeId: String?,
    onSelectOption: (String) -> Unit,
    onToggleAssumption: (String) -> Unit,
    onSelectBridgeOutcome: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Step 1: Primary Argument & Hidden Assumption
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardElevated),
            border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Find Assumption",
                        tint = AmberIllumination,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "STEP 1: DETECT THE HIDDEN BRIDGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Premises Box
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MidnightNavy,
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        data.primaryPremises.forEach { premise ->
                            Text(
                                text = premise,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 6.dp),
                            color = LensBorder,
                            thickness = 0.8.dp
                        )
                        Text(
                            text = data.primaryConclusion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ApertureCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = data.primaryQuestion,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                data.primaryOptions.forEach { opt ->
                    val isSelected = selectedOptionId == opt.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onSelectOption(opt.id) }
                            .testTag("assumption_primary_option_${opt.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) LensCardBackground else DeepSlate,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) AmberIllumination else LensBorder.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectOption(opt.id) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = AmberIllumination,
                                    unselectedColor = TextMuted
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "OPTION ${opt.id}: ${opt.text}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }

        // Step 2: Multiple-Assumption Challenge (Spiritual Experience)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "STEP 2: EXPERIENCE VS. INTERPRETATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = data.multipleAssumptionArgument,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif),
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = data.multipleAssumptionPrompt,
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberIllumination,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                data.multipleAssumptionOptions.forEach { assump ->
                    val isChecked = selectedAssumptionIds.contains(assump.id)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onToggleAssumption(assump.id) }
                            .testTag("assumption_item_${assump.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isChecked) DeepSlate else MidnightNavy,
                        border = BorderStroke(
                            1.dp,
                            if (isChecked) ApertureCyan else LensBorder.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { onToggleAssumption(assump.id) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = ApertureCyan,
                                    uncheckedColor = TextMuted
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = assump.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isChecked) TextPrimary else TextSecondary
                                )
                                if (isChecked) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = assump.explanation,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Step 3: CHECK THE BRIDGE Interactive Panel
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DeepSlate),
            border = BorderStroke(1.2.dp, AmberIllumination)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LinearScale,
                        contentDescription = "Check the Bridge",
                        tint = AmberIllumination
                    )
                    Text(
                        text = "CHECK THE BRIDGE — TESTING ASSUMPTIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberIllumination,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Bridge Visual Flow
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MidnightNavy,
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "PREMISES:",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        data.bridgePremises.forEach { p ->
                            Text(text = p, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "HIDDEN BRIDGE:",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberIllumination
                        )
                        Text(
                            text = data.bridgeHiddenAssumption,
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberGlow,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "CONCLUSION:",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureCyan
                        )
                        Text(
                            text = data.bridgeConclusion,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Select an evaluation of this argument structure:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))

                data.bridgeOutcomes.forEach { outcome ->
                    val isSelected = selectedBridgeOutcomeId == outcome.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onSelectBridgeOutcome(outcome.id) }
                            .testTag("bridge_outcome_${outcome.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) LensCardBackground else MidnightNavy,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) AmberIllumination else LensBorder.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onSelectBridgeOutcome(outcome.id) },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = AmberIllumination,
                                        unselectedColor = TextMuted
                                    )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = outcome.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) AmberIllumination else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = outcome.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(start = 32.dp)
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "When appropriate: ${outcome.whenAppropriate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApertureCyan,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(start = 32.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------
// Level 8: Build the Argument Challenge View
// ---------------------------------------------------------
@Composable
fun BuildArgumentChallengeView(
    data: BuildArgumentData,
    assignedRoles: Map<String, ArgumentRole>,
    structureAnswer1: String?,
    structureAnswer2: String?,
    secondChallengeAnswer: String?,
    selectedEvidenceIds: Set<String>,
    onAssignRole: (cardId: String, role: ArgumentRole) -> Unit,
    onSelectStructureAnswer1: (String) -> Unit,
    onSelectStructureAnswer2: (String) -> Unit,
    onSelectSecondChallengeAnswer: (String) -> Unit,
    onToggleAdditionalEvidence: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Step 1: Reconstruct the Argument Components
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardElevated),
            border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "STEP 1: ASSIGN EACH CARD ITS LOGICAL ROLE",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Assign each card whether it serves as a Premise, a Hidden Assumption, or the Conclusion:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                data.cards.forEach { card ->
                    val currentRole = assignedRoles[card.id]
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("argument_card_${card.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = DeepSlate,
                        border = BorderStroke(
                            1.dp,
                            if (currentRole != null) AmberIllumination else LensBorder.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = card.cardCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (currentRole != null) AmberIllumination else TextMuted,
                                    fontWeight = FontWeight.Bold
                                )
                                if (currentRole != null) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = when (currentRole) {
                                            ArgumentRole.PREMISE -> ApertureCyan.copy(alpha = 0.2f)
                                            ArgumentRole.ASSUMPTION -> AmberIllumination.copy(alpha = 0.2f)
                                            ArgumentRole.CONCLUSION -> DiscernmentEmerald.copy(alpha = 0.2f)
                                        }
                                    ) {
                                        Text(
                                            text = currentRole.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (currentRole) {
                                                ArgumentRole.PREMISE -> ApertureCyan
                                                ArgumentRole.ASSUMPTION -> AmberGlow
                                                ArgumentRole.CONCLUSION -> DiscernmentEmerald
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = card.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            // Accessible Role Selection Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ArgumentRole.entries.forEach { role ->
                                    val isRoleActive = currentRole == role
                                    OutlinedButton(
                                        onClick = { onAssignRole(card.id, role) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .testTag("assign_role_${card.id}_${role.name}"),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isRoleActive) AmberIllumination.copy(alpha = 0.15f) else Color.Transparent
                                        ),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isRoleActive) AmberIllumination else LensBorder.copy(alpha = 0.5f)
                                        ),
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text(
                                            text = role.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isRoleActive) AmberIllumination else TextSecondary,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Step 2: Argument Structure Questions
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "STEP 2: STRUCTURE EVALUATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Q1
                Text(
                    text = data.structureQuestion1,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                data.structureOptions1.forEach { opt ->
                    val isSelected = structureAnswer1 == opt.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { onSelectStructureAnswer1(opt.id) }
                            .testTag("struct_q1_${opt.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) DeepSlate else MidnightNavy,
                        border = BorderStroke(1.dp, if (isSelected) ApertureCyan else LensBorder.copy(alpha = 0.4f))
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectStructureAnswer1(opt.id) },
                                colors = RadioButtonDefaults.colors(selectedColor = ApertureCyan, unselectedColor = TextMuted)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = opt.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Q2
                Text(
                    text = data.structureQuestion2,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                data.structureOptions2.forEach { opt ->
                    val isSelected = structureAnswer2 == opt.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { onSelectStructureAnswer2(opt.id) }
                            .testTag("struct_q2_${opt.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) DeepSlate else MidnightNavy,
                        border = BorderStroke(1.dp, if (isSelected) AmberIllumination else LensBorder.copy(alpha = 0.4f))
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectStructureAnswer2(opt.id) },
                                colors = RadioButtonDefaults.colors(selectedColor = AmberIllumination, unselectedColor = TextMuted)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = opt.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }
            }
        }

        // Step 3: Teaching Panel: VALIDITY vs. SOUNDNESS
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DeepSlate),
            border = BorderStroke(1.dp, ApertureCyan)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "DISCERNMENT FOUNDATION: VALIDITY VS. SOUNDNESS",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MidnightNavy,
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "• VALIDITY:",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApertureCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "An argument is valid when the conclusion logically follows from the premises—even if a premise is factually mistaken.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "• SOUNDNESS:",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberIllumination,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "A deductive argument is sound ONLY when it is valid AND all its premises are factually true.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Step 4: Reconstruct the Christian Vocabulary Argument
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "STEP 3: RECONSTRUCT AN ARGUMENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = data.secondChallengeArgument,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Reconstructed breakdown
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MidnightNavy,
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(text = data.secondChallengePremise, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        Text(text = data.secondChallengeObservation, style = MaterialTheme.typography.bodySmall, color = AmberIllumination)
                        Text(text = data.secondChallengeConclusion, style = MaterialTheme.typography.bodySmall, color = ApertureCyan)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = data.secondChallengeQuestion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                data.secondChallengeOptions.forEach { opt ->
                    val isSelected = secondChallengeAnswer == opt.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { onSelectSecondChallengeAnswer(opt.id) }
                            .testTag("second_challenge_${opt.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) DeepSlate else MidnightNavy,
                        border = BorderStroke(1.dp, if (isSelected) AmberIllumination else LensBorder.copy(alpha = 0.4f))
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectSecondChallengeAnswer(opt.id) },
                                colors = RadioButtonDefaults.colors(selectedColor = AmberIllumination, unselectedColor = TextMuted)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = opt.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = data.additionalEvidencePrompt,
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                data.additionalEvidenceOptions.forEach { ev ->
                    val isChecked = selectedEvidenceIds.contains(ev.id)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clickable { onToggleAdditionalEvidence(ev.id) }
                            .testTag("additional_evidence_${ev.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isChecked) DeepSlate else MidnightNavy,
                        border = BorderStroke(1.dp, if (isChecked) ApertureCyan else LensBorder.copy(alpha = 0.3f))
                    ) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { onToggleAdditionalEvidence(ev.id) },
                                colors = CheckboxDefaults.colors(checkedColor = ApertureCyan, uncheckedColor = TextMuted)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = ev.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------
// Level 9: Steelman Challenge View
// ---------------------------------------------------------
@Composable
fun SteelmanChallengeView(
    data: SteelmanData,
    selectedRepresentationId: String?,
    selectedConsiderationIds: Set<String>,
    evaluatedCriteriaMap: Map<String, Set<String>>,
    selectedInvestigateId: String?,
    onSelectRepresentation: (String) -> Unit,
    onToggleConsideration: (String) -> Unit,
    onToggleCriterion: (repId: String, criterionId: String) -> Unit,
    onSelectInvestigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Step 1: Main Steelman Challenge
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardElevated),
            border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "STEP 1: SELECT THE STRONGEST FAIR REPRESENTATION",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MidnightNavy,
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Text(
                        text = data.targetPosition,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif),
                        color = TextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = data.mainQuestion,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                data.mainOptions.forEach { opt ->
                    val isSelected = selectedRepresentationId == opt.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onSelectRepresentation(opt.id) }
                            .testTag("steelman_main_opt_${opt.id}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) LensCardBackground else DeepSlate,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) AmberIllumination else LensBorder.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectRepresentation(opt.id) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = AmberIllumination,
                                    unselectedColor = TextMuted
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = opt.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) TextPrimary else TextSecondary,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Step 2: Teaching Panel: STRAW MAN vs. STEELMAN
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = DeepSlate),
            border = BorderStroke(1.dp, ApertureCyan)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "CORE PRINCIPLE: BE FAIR BEFORE YOU CHALLENGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MidnightNavy,
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "• STRAW MAN:",
                            style = MaterialTheme.typography.labelSmall,
                            color = DiscernmentCoral,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Representing a position in a weaker or distorted form, then attacking that caricature. Proves nothing and harms intellectual integrity.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "• STEELMAN:",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberIllumination,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Presenting the strongest reasonable version of a position, including its qualifications. Fairness strengthens discernment; it does not require agreement.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Step 3: Strongest-Case Construction
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, LensBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "STEP 2: STRONGEST-CASE CONSTRUCTION",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = data.constructionClaim,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Serif),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Select considerations that construct a strong, fair version while preserving appropriate qualifications (Select all that apply):",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))

                data.constructionConsiderations.forEach { cons ->
                    val isChecked = selectedConsiderationIds.contains(cons.id)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { onToggleConsideration(cons.id) }
                            .testTag("consideration_${cons.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isChecked) DeepSlate else MidnightNavy,
                        border = BorderStroke(1.dp, if (isChecked) ApertureCyan else LensBorder.copy(alpha = 0.3f))
                    ) {
                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { onToggleConsideration(cons.id) },
                                colors = CheckboxDefaults.colors(checkedColor = ApertureCyan, uncheckedColor = TextMuted)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(text = cons.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                Text(text = "[${cons.roleType}]", style = MaterialTheme.typography.labelSmall, color = AmberIllumination, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        // Step 4: Steelman Evaluation Matrix
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardElevated),
            border = BorderStroke(1.dp, AmberIllumination.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "STEP 3: EVALUATE REPRESENTATIONS AGAINST CRITERIA",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberIllumination,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Check which criteria each representation satisfies:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                data.evaluationRepresentations.forEach { rep ->
                    val checkedCriteria = evaluatedCriteriaMap[rep.id] ?: emptySet()
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = DeepSlate,
                        border = BorderStroke(1.dp, if (rep.isFairSteelman) AmberIllumination else LensBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = rep.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (rep.isFairSteelman) AmberIllumination else TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = rep.statement,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            data.evaluationCriteria.forEach { crit ->
                                val isCritChecked = checkedCriteria.contains(crit.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleCriterion(rep.id, crit.id) }
                                        .padding(vertical = 2.dp)
                                        .testTag("rep_crit_${rep.id}_${crit.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isCritChecked,
                                        onCheckedChange = { onToggleCriterion(rep.id, crit.id) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = AmberIllumination,
                                            uncheckedColor = TextMuted
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = crit.question,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isCritChecked) TextPrimary else TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Step 5: Steelman Before Countercase
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = LensCardBackground),
            border = BorderStroke(1.dp, ApertureCyan.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "STEP 4: STEELMAN BEFORE COUNTERCASE",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApertureCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = data.investigateQuestion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                data.investigateOptions.forEach { opt ->
                    val isSelected = selectedInvestigateId == opt.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { onSelectInvestigate(opt.id) }
                            .testTag("steelman_investigate_${opt.id}"),
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) DeepSlate else MidnightNavy,
                        border = BorderStroke(1.dp, if (isSelected) ApertureCyan else LensBorder.copy(alpha = 0.4f))
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelectInvestigate(opt.id) },
                                colors = RadioButtonDefaults.colors(selectedColor = ApertureCyan, unselectedColor = TextMuted)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = opt.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MidnightNavy,
                    border = BorderStroke(1.dp, LensBorder)
                ) {
                    Text(
                        text = "“Fair representation does not guarantee agreement. It makes disagreement more informed.”",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberIllumination,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
