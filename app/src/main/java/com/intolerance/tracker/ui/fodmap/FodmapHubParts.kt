package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.ui.common.AppButton

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.domain.fodmap.FodmapPhaseManager.StepChipStatus
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.theme.Spacing
import com.intolerance.tracker.ui.theme.appSemanticColors

internal data class HubCta(
    val labelRes: Int,
    val onClick: () -> Unit,
    val formatArg: Any? = null
)

/** The single most useful thing to do next, from onboarding through to the personalized plan. */
internal fun hubPrimaryAction(
    state: FodmapHubState,
    onOnboarding: () -> Unit,
    onBeginStep1: () -> Unit,
    onStep1: () -> Unit,
    onStep2: () -> Unit,
    onStep3: () -> Unit
): HubCta? = when {
    !state.onboardingCompleted -> HubCta(R.string.start_eligibility, onOnboarding)
    state.currentStep == FodmapStep.FIRST_LINE -> HubCta(R.string.begin_step1, onBeginStep1)
    state.currentStep == FodmapStep.STEP1_RESTRICTION -> if (state.stepStartedAt == null) {
        HubCta(R.string.hub_cta_start_elimination, onStep1)
    } else {
        HubCta(R.string.hub_cta_continue_step1, onStep1)
    }
    state.currentStep == FodmapStep.STEP2_REINTRODUCTION -> {
        val day = state.nextPendingSequenceDay
        when {
            day != null -> HubCta(R.string.hub_cta_continue_challenge_day, onStep2, day)
            state.step2Complete -> HubCta(R.string.hub_cta_go_step3, onStep3)
            else -> HubCta(R.string.hub_cta_open_step2, onStep2)
        }
    }
    state.currentStep == FodmapStep.STEP3_PERSONALIZATION -> HubCta(R.string.hub_cta_review_plan, onStep3)
    else -> null
}

@Composable
internal fun NextStepCard(state: FodmapHubState, action: HubCta?, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier.padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            Text(
                text = stringResource(R.string.hub_next_step_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            if (state.stepStartedAt != null) {
                Text(
                    text = stringResource(R.string.days_in_phase, state.daysInStep),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            state.daysRemainingInPhase?.let { remaining ->
                Text(
                    text = stringResource(R.string.days_remaining_in_phase, remaining),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (state.currentStep == FodmapStep.EXITED) {
                Text(
                    text = stringResource(R.string.exited_fodmap_path),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (action != null) {
                AppButton(onClick = action.onClick, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (action.formatArg != null) {
                            stringResource(action.labelRes, action.formatArg)
                        } else {
                            stringResource(action.labelRes)
                        }
                    )
                }
            }
        }
    }
}

/** Vertical Step 1 -> 2 -> 3 list; state is shown with an icon and text, never color alone. */
@Composable
internal fun FodmapStepper(
    state: FodmapHubState,
    onStep1: () -> Unit,
    onStep2: () -> Unit,
    onStep3: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = appSemanticColors()
    InfoCard(title = stringResource(R.string.current_phase_title), modifier = modifier) {
        Column {
            stepperItems(state.currentStep, state.stepStartedAt).forEach { item ->
                val onClick = when (item.step) {
                    FodmapStep.STEP1_RESTRICTION -> onStep1
                    FodmapStep.STEP2_REINTRODUCTION -> onStep2
                    else -> onStep3
                }
                val stateText = stringResource(
                    when (item.status) {
                        StepChipStatus.ACTIVE -> R.string.state_step_active
                        StepChipStatus.DONE -> R.string.state_step_done
                        StepChipStatus.UPCOMING -> R.string.state_step_upcoming
                    }
                )
                val icon = when (item.status) {
                    StepChipStatus.DONE -> Icons.Default.CheckCircle
                    StepChipStatus.ACTIVE -> Icons.Default.RadioButtonChecked
                    StepChipStatus.UPCOMING -> Icons.Default.RadioButtonUnchecked
                }
                val tint: Color = when (item.status) {
                    StepChipStatus.DONE -> semantic.success
                    StepChipStatus.ACTIVE -> MaterialTheme.colorScheme.primary
                    StepChipStatus.UPCOMING -> MaterialTheme.colorScheme.outline
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Spacing.minTouchTarget)
                        .semantics(mergeDescendants = true) { stateDescription = stateText }
                        .then(
                            if (item.isOpenable) Modifier.clickable(role = Role.Button, onClick = onClick)
                            else Modifier
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m)
                ) {
                    Icon(icon, contentDescription = null, tint = tint)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = LocalizedLabels.fodmapStep(item.step),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (item.status == StepChipStatus.ACTIVE) FontWeight.Bold else FontWeight.Normal
                        )
                        Text(
                            text = stateText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (item.isOpenable) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/** Top-bar ⋮ menu holding the rarely used, destructive "reset program" action. */
@Composable
internal fun HubOverflowMenu(tint: Color, onReset: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.cd_more_actions),
                tint = tint
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.reset_fodmap_program),
                        color = MaterialTheme.colorScheme.error
                    )
                },
                onClick = {
                    expanded = false
                    onReset()
                }
            )
        }
    }
}
