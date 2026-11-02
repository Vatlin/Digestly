package com.intolerance.tracker.ui.diary

import com.intolerance.tracker.ui.common.AppFilterChip

import com.intolerance.tracker.ui.common.AppSaveButton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.OutcomeLogMode
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.BristolSliderPicker
import com.intolerance.tracker.ui.common.GasSliderPicker
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.SaveResultEffect
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.common.UiStateContent
import com.intolerance.tracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogOutcomeScreen(
    onDone: () -> Unit,
    viewModel: LogOutcomeViewModel = hiltViewModel()
) {
    val screenState by viewModel.state.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    SaveResultEffect(
        saved = screenState.saved,
        saveFailed = screenState.saveFailed,
        snackbarHostState = snackbarHostState,
        onSaved = onDone,
        onFailureShown = viewModel::saveFailureShown
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(
                    if (screenState.isEditing) R.string.edit_symptoms_title else R.string.log_symptoms_title
                )
            )
        },
        bottomBar = {
            val formState = (screenState.form as? UiState.Content)?.value
            if (formState != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .padding(horizontal = Spacing.m, vertical = Spacing.s),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    CollapsibleNotes(notes = formState.notes, onNotesChange = viewModel::setNotes)
                    AppSaveButton(
                        text = stringResource(R.string.save),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.save()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !screenState.isSaving
                    )
                }
            }
        }
    ) { padding ->
        UiStateContent(
            state = screenState.form,
            modifier = Modifier.fillMaxSize().padding(padding),
            onRetry = viewModel::retry
        ) { formState, contentModifier ->
            Column(
                modifier = contentModifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.l),
                verticalArrangement = Arrangement.spacedBy(Spacing.l)
            ) {
                LogDateTimeRow(occurredAt = formState.occurredAt, onChange = viewModel::setOccurredAt)
                Text(stringResource(R.string.log_mode_label), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    OutcomeLogMode.entries.forEach { mode ->
                        AppFilterChip(
                            selected = formState.logMode == mode,
                            onClick = { viewModel.setMode(mode) },
                            label = { Text(LocalizedLabels.outcomeLogMode(mode)) }
                        )
                    }
                }
                if (formState.logMode != OutcomeLogMode.BRISTOL_ONLY) {
                    GasSliderPicker(selectedLevel = formState.gasLevel, onLevelSelected = viewModel::setGas)
                }
                if (formState.logMode != OutcomeLogMode.GAS_ONLY) {
                    BristolSliderPicker(
                        selectedType = formState.bristolType,
                        onTypeSelected = { viewModel.setBristol(it.toFloat()) }
                    )
                }
            }
        }
    }
}
