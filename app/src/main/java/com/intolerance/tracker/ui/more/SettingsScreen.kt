package com.intolerance.tracker.ui.more

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.TimeBand
import com.intolerance.tracker.domain.model.GasSeverity
import com.intolerance.tracker.ui.common.AppTimePickerDialog
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.BRISTOL_SLIDER_STEPS
import com.intolerance.tracker.ui.common.BRISTOL_TYPE_MAX
import com.intolerance.tracker.ui.common.BRISTOL_TYPE_MIN
import com.intolerance.tracker.ui.common.BristolStoolChart
import com.intolerance.tracker.ui.common.GasSeveritySelector
import com.intolerance.tracker.ui.common.snapBristolSliderValue
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var gas by rememberSaveable { mutableIntStateOf(GasSeverity.DEFAULT_THRESHOLD) }
    var bristol by rememberSaveable { mutableIntStateOf(5) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var permissionDeniedMessage by rememberSaveable { mutableStateOf(false) }

    val dailyRemindersEnabled by viewModel.dailyRemindersEnabled.collectAsStateWithLifecycle()
    val dailyReminderHour by viewModel.dailyReminderHour.collectAsStateWithLifecycle()
    val dailyReminderMinute by viewModel.dailyReminderMinute.collectAsStateWithLifecycle()
    val gasBand by viewModel.gasBand.collectAsStateWithLifecycle()
    val bristolBands by viewModel.bristolBands.collectAsStateWithLifecycle()

    val timeFormat = remember(context) { android.text.format.DateFormat.getTimeFormat(context) }
    val formattedReminderTime = remember(dailyReminderHour, dailyReminderMinute) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, dailyReminderHour)
            set(Calendar.MINUTE, dailyReminderMinute)
        }
        timeFormat.format(cal.time)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setDailyRemindersEnabled(true)
            permissionDeniedMessage = false
        } else {
            permissionDeniedMessage = true
        }
    }

    fun enableDailyReminders() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    viewModel.setDailyRemindersEnabled(true)
                    permissionDeniedMessage = false
                }
                else -> permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            viewModel.setDailyRemindersEnabled(true)
            permissionDeniedMessage = false
        }
    }

    LaunchedEffect(Unit) {
        gas = viewModel.loadGasThreshold()
        bristol = viewModel.loadBristolThreshold()
    }

    if (showTimePicker) {
        AppTimePickerDialog(
            title = stringResource(R.string.daily_reminder_time_label),
            initialHour = dailyReminderHour,
            initialMinute = dailyReminderMinute,
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                viewModel.setDailyReminderTime(hour, minute)
                showTimePicker = false
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.settings_title),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) }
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.daily_reminders_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        stringResource(R.string.daily_reminders_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = dailyRemindersEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            enableDailyReminders()
                        } else {
                            viewModel.setDailyRemindersEnabled(false)
                            permissionDeniedMessage = false
                        }
                    }
                )
            }
            if (dailyRemindersEnabled) {
                Text(
                    text = stringResource(
                        R.string.daily_reminder_time_line,
                        stringResource(R.string.daily_reminder_time_label),
                        formattedReminderTime
                    ),
                    modifier = Modifier.clickable { showTimePicker = true },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (permissionDeniedMessage) {
                Text(
                    stringResource(R.string.daily_reminder_permission_denied),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            AnalysisBandSettingsSection(
                gasMinHours = gasBand.minHours,
                gasMaxHours = gasBand.maxHours,
                bristolBands = bristolBands,
                onGasMinChange = { min ->
                    scope.launch {
                        viewModel.saveGasBand(TimeBand(min, gasBand.maxHours.coerceAtLeast(min + 1)))
                    }
                },
                onGasMaxChange = { max ->
                    scope.launch {
                        viewModel.saveGasBand(TimeBand(gasBand.minHours, max.coerceAtLeast(gasBand.minHours + 1)))
                    }
                },
                onBristolMinChange = { type, min ->
                    val band = bristolBands[type]
                    scope.launch {
                        viewModel.saveBristolBand(type, TimeBand(min, band.maxHours.coerceAtLeast(min + 1)))
                    }
                },
                onBristolMaxChange = { type, max ->
                    val band = bristolBands[type]
                    scope.launch {
                        viewModel.saveBristolBand(type, TimeBand(band.minHours, max.coerceAtLeast(band.minHours + 1)))
                    }
                },
                onResetClick = { viewModel.resetAnalysisSettings() }
            )
            Text(stringResource(R.string.symptom_threshold_label), style = MaterialTheme.typography.labelLarge)
            Text(
                stringResource(R.string.symptom_threshold_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            GasSeveritySelector(
                selectedLevel = gas,
                onLevelSelected = {
                    gas = it
                    scope.launch { viewModel.saveGas(gas) }
                },
                showIntro = false,
                title = stringResource(R.string.gas_threshold_title)
            )
            Text(stringResource(R.string.bristol_threshold, bristol))
            Slider(
                value = bristol.toFloat(),
                onValueChange = {
                    bristol = snapBristolSliderValue(it)
                    scope.launch { viewModel.saveBristol(bristol) }
                },
                valueRange = BRISTOL_TYPE_MIN.toFloat()..BRISTOL_TYPE_MAX.toFloat(),
                steps = BRISTOL_SLIDER_STEPS
            )
            BristolStoolChart(selectedType = bristol)
        }
    }
}
