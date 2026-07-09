package com.intolerance.tracker.ui.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.OutcomeLogMode
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.BRISTOL_SLIDER_STEPS
import com.intolerance.tracker.ui.common.BRISTOL_TYPE_MAX
import com.intolerance.tracker.ui.common.BRISTOL_TYPE_MIN
import com.intolerance.tracker.ui.common.BristolSelectedPreview
import com.intolerance.tracker.ui.common.GasSeveritySelector
import com.intolerance.tracker.ui.common.LocalizedLabels
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogOutcomeScreen(
    onDone: () -> Unit,
    viewModel: LogOutcomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.occurredAt
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedDate ->
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = state.occurredAt
                                val selected = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                    timeInMillis = selectedDate
                                }
                                set(Calendar.YEAR, selected.get(Calendar.YEAR))
                                set(Calendar.MONTH, selected.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, selected.get(Calendar.DAY_OF_MONTH))
                            }
                            viewModel.setOccurredAt(cal.timeInMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = state.occurredAt }
        val timePickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = Calendar.getInstance().apply {
                            timeInMillis = state.occurredAt
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        viewModel.setOccurredAt(updated.timeInMillis)
                        showTimePicker = false
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
            title = { Text(stringResource(R.string.select_time)) },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(
                    if (state.isEditing) R.string.edit_symptoms_title else R.string.log_symptoms_title
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompactDateTimeField(
                    value = dateFormat.format(Date(state.occurredAt)),
                    onClick = { showDatePicker = true },
                    icon = Icons.Default.CalendarToday,
                    modifier = Modifier.weight(1f)
                )
                CompactDateTimeField(
                    value = timeFormat.format(Date(state.occurredAt)),
                    onClick = { showTimePicker = true },
                    icon = Icons.Default.Schedule,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(stringResource(R.string.log_mode_label), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutcomeLogMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.logMode == mode,
                        onClick = { viewModel.setMode(mode) },
                        label = { Text(LocalizedLabels.outcomeLogMode(mode)) }
                    )
                }
            }
            if (state.logMode != OutcomeLogMode.BRISTOL_ONLY) {
                GasSeveritySelector(
                    selectedLevel = state.gasLevel,
                    onLevelSelected = viewModel::setGas
                )
            }
            if (state.logMode != OutcomeLogMode.GAS_ONLY) {
                Text(stringResource(R.string.bristol_scale_label), style = MaterialTheme.typography.labelLarge)
                BristolSelectedPreview(selectedType = state.bristolType)
                Slider(
                    value = state.bristolType.toFloat(),
                    onValueChange = viewModel::setBristol,
                    valueRange = BRISTOL_TYPE_MIN.toFloat()..BRISTOL_TYPE_MAX.toFloat(),
                    steps = BRISTOL_SLIDER_STEPS
                )
            }
            Button(onClick = { viewModel.save(onDone) }, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(
                        if (state.isEditing) R.string.save_changes else R.string.save_symptoms
                    )
                )
            }
        }
    }
}
