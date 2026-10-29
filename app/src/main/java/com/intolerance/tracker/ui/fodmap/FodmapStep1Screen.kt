package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.ui.common.AppButton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.fodmap.FodmapPhaseManager
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.InfoCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FodmapStep1Screen(
    onProceedStep2: () -> Unit,
    onBack: () -> Unit,
    viewModel: FodmapViewModel = hiltViewModel()
) {
    val state by viewModel.hubState.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle(initialValue = null)
    var symptomsImproved by remember { mutableStateOf(false) }
    var showProceedConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val locale = LocalConfiguration.current.locales[0]
    val dateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
    }
    val startedAt = progress?.stepStartedAt
    val shouldWarn = progress?.let { p ->
        FodmapPhaseManager.shouldWarnBeforeProceedToStep2(p, state.daysInStep, symptomsImproved)
    } ?: true

    if (showProceedConfirm) {
        AlertDialog(
            onDismissRequest = { showProceedConfirm = false },
            title = { Text(stringResource(R.string.step1_proceed_confirm_title)) },
            text = { Text(stringResource(R.string.step1_proceed_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showProceedConfirm = false
                    viewModel.startStep2()
                    onProceedStep2()
                }) { Text(stringResource(R.string.step1_proceed_anyway)) }
            },
            dismissButton = {
                TextButton(onClick = { showProceedConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(stringResource(R.string.step1_reset_confirm_title)) },
            text = { Text(stringResource(R.string.step1_reset_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    viewModel.resetStep1()
                }) { Text(stringResource(R.string.reset)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text(stringResource(R.string.step1_exit_confirm_title)) },
            text = { Text(stringResource(R.string.step1_exit_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showExitConfirm = false
                    viewModel.exitFodmap()
                    onBack()
                }) { Text(stringResource(R.string.step1_exit)) }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.step1_title),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (startedAt == null) {
                AppButton(
                    onClick = { viewModel.startStep1Elimination() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.step1_start_now))
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Card(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                R.string.step1_started_on,
                                dateFormatter.format(
                                    Instant.ofEpochMilli(startedAt).atZone(ZoneId.systemDefault()).toLocalDate()
                                )
                            ),
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    OutlinedButton(onClick = { showResetConfirm = true }) {
                        Text(stringResource(R.string.reset))
                    }
                }
            }
            InfoCard(title = stringResource(R.string.step1_card_title)) {
                if (startedAt != null) {
                    Text(stringResource(R.string.step1_day_hint, state.daysInStep))
                } else {
                    Text(stringResource(R.string.step1_not_started_hint))
                }
                Text(stringResource(R.string.step1_substitution))
            }
            if (shouldWarn && startedAt != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            stringResource(R.string.step1_gate_warning),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Checkbox(
                                checked = symptomsImproved,
                                onCheckedChange = { symptomsImproved = it }
                            )
                            Text(
                                stringResource(R.string.step1_symptoms_improved),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            Text(stringResource(R.string.step1_source))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppButton(
                    onClick = {
                        if (shouldWarn) showProceedConfirm = true
                        else {
                            viewModel.startStep2()
                            onProceedStep2()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = startedAt != null
                ) {
                    Text(stringResource(R.string.step1_proceed))
                }
                OutlinedButton(
                    onClick = { showExitConfirm = true },
                    modifier = Modifier.weight(1f),
                    enabled = startedAt != null
                ) {
                    Text(stringResource(R.string.step1_exit))
                }
            }
        }
    }
}

