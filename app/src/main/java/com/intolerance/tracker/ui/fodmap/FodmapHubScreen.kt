package com.intolerance.tracker.ui.fodmap

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.domain.fodmap.FodmapPhaseManager
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.DisclaimerBanner
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.theme.appSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FodmapHubScreen(
    isTopLevel: Boolean = false,
    onOnboarding: () -> Unit,
    onEducation: () -> Unit,
    onStep1: () -> Unit,
    onStep2: () -> Unit,
    onStep3: () -> Unit,
    onFoodChart: () -> Unit,
    onBack: () -> Unit = {},
    viewModel: FodmapViewModel = hiltViewModel()
) {
    val state by viewModel.hubState.collectAsStateWithLifecycle()
    var showResetProgramConfirm by remember { mutableStateOf(false) }

    if (showResetProgramConfirm) {
        AlertDialog(
            onDismissRequest = { showResetProgramConfirm = false },
            title = { Text(stringResource(R.string.reset_fodmap_program_confirm_title)) },
            text = { Text(stringResource(R.string.reset_fodmap_program_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showResetProgramConfirm = false
                    viewModel.resetFodmapProgram()
                }) { Text(stringResource(R.string.reset_fodmap_program_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetProgramConfirm = false }) {
                    Text(stringResource(R.string.clear_dismiss))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.fodmap_advisor_title),
                primaryStyle = isTopLevel,
                navigationIcon = if (!isTopLevel) {
                    { AppTopBarBackButton(onClick = onBack, primaryStyle = isTopLevel) }
                } else {
                    null
                }
            )
        }
    ) { padding ->
        val screenGap = (LocalConfiguration.current.screenHeightDp * 0.2f).dp
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DisclaimerBanner(stringResource(R.string.fodmap_disclaimer))
            InfoCard(title = stringResource(R.string.current_phase_title)) {
                Text(stringResource(R.string.step_label, LocalizedLabels.fodmapStep(state.currentStep)))
                if (state.stepStartedAt != null) {
                    Text(stringResource(R.string.days_in_phase, state.daysInStep))
                }
                state.daysRemainingInPhase?.let { remaining ->
                    Text(stringResource(R.string.days_remaining_in_phase, remaining))
                }
            }
            FodmapStepProgressStrip(currentStep = state.currentStep)
            if (!state.onboardingCompleted) {
                Button(
                    onClick = onOnboarding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp),
                    contentPadding = PaddingValues(vertical = 20.dp)
                ) {
                    Text(
                        stringResource(R.string.start_eligibility),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            if (state.currentStep == FodmapStep.FIRST_LINE) {
                Button(
                    onClick = {
                        viewModel.completeFirstLine()
                        onStep1()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.begin_step1))
                }
            }
            hubContextualCta(state, onStep1, onStep2, onStep3)?.let { cta ->
                Button(onClick = cta.onClick, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (cta.formatArg != null) {
                            stringResource(cta.labelRes, cta.formatArg)
                        } else {
                            stringResource(cta.labelRes)
                        }
                    )
                }
            }
            if (state.currentStep == FodmapStep.STEP1_RESTRICTION && state.stepStartedAt != null) {
                OutlinedButton(onClick = onStep2, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.view_step2))
                }
                OutlinedButton(onClick = onStep3, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.view_step3))
                }
            }
            Spacer(modifier = Modifier.height(screenGap))
            Button(onClick = onFoodChart, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.food_chart_button))
            }
            Button(onClick = onEducation, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.education_hub))
            }
            when (state.currentStep) {
                FodmapStep.NOT_STARTED, FodmapStep.FIRST_LINE, FodmapStep.STEP1_RESTRICTION -> {}
                FodmapStep.STEP2_REINTRODUCTION -> OutlinedButton(onClick = onStep2, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.open_step2))
                }
                FodmapStep.STEP3_PERSONALIZATION -> OutlinedButton(onClick = onStep3, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.open_step3))
                }
                FodmapStep.EXITED -> Text(stringResource(R.string.exited_fodmap_path))
            }
            if (state.hasFodmapProgress()) {
                Spacer(modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = { showResetProgramConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.reset_fodmap_program))
                }
            }
        }
    }
}

private fun FodmapHubState.hasFodmapProgress(): Boolean =
    currentStep != FodmapStep.NOT_STARTED || onboardingCompleted || firstLineCompleted

private data class HubCta(
    val labelRes: Int,
    val onClick: () -> Unit,
    val formatArg: Any? = null
)

@Composable
private fun hubContextualCta(
    state: FodmapHubState,
    onStep1: () -> Unit,
    onStep2: () -> Unit,
    onStep3: () -> Unit
): HubCta? = when (state.currentStep) {
    FodmapStep.STEP1_RESTRICTION -> when {
        state.stepStartedAt == null -> HubCta(R.string.hub_cta_start_elimination, onStep1)
        else -> HubCta(R.string.hub_cta_continue_step1, onStep1)
    }
    FodmapStep.STEP2_REINTRODUCTION -> {
        val day = state.nextPendingSequenceDay
        if (day != null) {
            HubCta(R.string.hub_cta_continue_challenge_day, onStep2, day)
        } else {
            HubCta(R.string.hub_cta_open_step2, onStep2)
        }
    }
    FodmapStep.STEP3_PERSONALIZATION -> HubCta(R.string.hub_cta_review_plan, onStep3)
    else -> null
}

@Composable
private fun FodmapStepProgressStrip(currentStep: FodmapStep) {
    val semantic = appSemanticColors()
    val steps = listOf(
        FodmapStep.STEP1_RESTRICTION to R.string.fodmap_step1_short,
        FodmapStep.STEP2_REINTRODUCTION to R.string.fodmap_step2_short,
        FodmapStep.STEP3_PERSONALIZATION to R.string.fodmap_step3_short
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        steps.forEach { (step, labelRes) ->
            val status = FodmapPhaseManager.stepProgressStatus(currentStep, step)
            AssistChip(
                onClick = {},
                enabled = false,
                label = { Text(stringResource(labelRes)) },
                colors = AssistChipDefaults.assistChipColors(
                    disabledContainerColor = when (status) {
                        FodmapPhaseManager.StepChipStatus.ACTIVE -> MaterialTheme.colorScheme.primaryContainer
                        FodmapPhaseManager.StepChipStatus.DONE -> semantic.successContainer
                        FodmapPhaseManager.StepChipStatus.UPCOMING -> MaterialTheme.colorScheme.surfaceVariant
                    }
                )
            )
        }
    }
}

