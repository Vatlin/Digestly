package com.intolerance.tracker.ui.fodmap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.InfoTooltipButton
import com.intolerance.tracker.ui.theme.Spacing
import kotlinx.coroutines.delay

private const val PROGRESS_BANNER_MILLIS = 10_000L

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
    var lastSeenStep by rememberSaveable { mutableStateOf<Int?>(null) }
    var showProgress by rememberSaveable { mutableStateOf(false) }
    if (state.isLoaded) {
        val ordinal = state.currentStep.ordinal
        val previous = lastSeenStep
        if (previous != ordinal) {
            showProgress = previous != null && ordinal > previous && state.currentStep != FodmapStep.EXITED
            lastSeenStep = ordinal
        }
    }
    // The banner only reappears when a new step is reached (showProgress is set above).
    LaunchedEffect(showProgress) {
        if (showProgress) {
            delay(PROGRESS_BANNER_MILLIS)
            showProgress = false
        }
    }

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
                },
                actions = {
                    val barTint = if (isTopLevel) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    InfoTooltipButton(text = stringResource(R.string.fodmap_disclaimer), tint = barTint)
                    if (state.isLoaded && state.hasFodmapProgress()) {
                        HubOverflowMenu(tint = barTint, onReset = { showResetProgramConfirm = true })
                    }
                }
            )
        }
    ) { padding ->
        if (!state.isLoaded) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val action = hubPrimaryAction(
                state = state,
                onOnboarding = onOnboarding,
                onBeginStep1 = {
                    viewModel.completeFirstLine()
                    onStep1()
                },
                onStep1 = onStep1,
                onStep2 = onStep2,
                // Finishing Step 2 from the hub also starts Step 3, the same as the Step 2 screen's button.
                onStep3 = {
                    viewModel.startStep3 { started -> if (started) onStep3() }
                }
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(Spacing.l),
                verticalArrangement = Arrangement.spacedBy(Spacing.m)
            ) {
                if (showProgress) FodmapProgressBanner()
                NextStepCard(state = state, action = action)
                FodmapStepper(
                    state = state,
                    onStep1 = onStep1,
                    onStep2 = onStep2,
                    onStep3 = onStep3,
                    modifier = Modifier.fillMaxWidth()
                )
                FodmapHubQuickAccessRow(
                    onFoodChart = onFoodChart,
                    onEducation = onEducation
                )
            }
        }
    }
}

private fun FodmapHubState.hasFodmapProgress(): Boolean =
    currentStep != FodmapStep.NOT_STARTED || onboardingCompleted || firstLineCompleted
