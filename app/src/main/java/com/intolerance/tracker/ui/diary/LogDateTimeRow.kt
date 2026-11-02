package com.intolerance.tracker.ui.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.model.DatePatterns
import com.intolerance.tracker.ui.common.AppTimePickerDialog
import com.intolerance.tracker.ui.theme.Spacing
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/**
 * Date and time fields with their pickers, shared by the meal and symptom forms.
 * The time follows the device's 12/24h setting.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LogDateTimeRow(
    occurredAt: Long,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { SimpleDateFormat(DatePatterns.mediumDate(locale), locale) }
    val timeFormat = remember(context) { android.text.format.DateFormat.getTimeFormat(context) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = occurredAt)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedDate ->
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = occurredAt
                                val selected = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                    timeInMillis = selectedDate
                                }
                                set(Calendar.YEAR, selected.get(Calendar.YEAR))
                                set(Calendar.MONTH, selected.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, selected.get(Calendar.DAY_OF_MONTH))
                            }
                            onChange(cal.timeInMillis)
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
        val cal = Calendar.getInstance().apply { timeInMillis = occurredAt }
        AppTimePickerDialog(
            title = stringResource(R.string.select_time),
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = occurredAt
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onChange(updated.timeInMillis)
                showTimePicker = false
            }
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s)
    ) {
        CompactDateTimeField(
            value = dateFormat.format(Date(occurredAt)),
            onClick = { showDatePicker = true },
            icon = Icons.Default.CalendarToday,
            label = stringResource(R.string.date_label),
            modifier = Modifier.weight(1f)
        )
        CompactDateTimeField(
            value = timeFormat.format(Date(occurredAt)),
            onClick = { showTimePicker = true },
            icon = Icons.Default.Schedule,
            label = stringResource(R.string.time_label),
            modifier = Modifier.weight(1f)
        )
    }
}
