package com.intolerance.tracker.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.AnalysisWindowDefaults
import com.intolerance.tracker.domain.analysis.TimeBand

@Composable
fun AnalysisBandSettingsSection(
    gasMinHours: Int,
    gasMaxHours: Int,
    bristolBands: Array<TimeBand>,
    onGasMinChange: (Int) -> Unit,
    onGasMaxChange: (Int) -> Unit,
    onBristolMinChange: (Int, Int) -> Unit,
    onBristolMaxChange: (Int, Int) -> Unit,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.analysis_reset_confirm_title)) },
            text = { Text(stringResource(R.string.analysis_reset_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetClick()
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = { showResetDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.analysis_reset_settings))
        }

        Text(
            stringResource(R.string.analysis_gas_window_title),
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            stringResource(R.string.analysis_gas_window_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(stringResource(R.string.analysis_gas_min_hours, gasMinHours))
        Slider(
            value = gasMinHours.toFloat(),
            onValueChange = { onGasMinChange(it.toInt()) },
            valueRange = AnalysisWindowDefaults.GAS_MIN_HOURS_RANGE.first.toFloat()..
                AnalysisWindowDefaults.GAS_MIN_HOURS_RANGE.last.toFloat(),
            steps = AnalysisWindowDefaults.GAS_MIN_HOURS_RANGE.last -
                AnalysisWindowDefaults.GAS_MIN_HOURS_RANGE.first - 1
        )
        Text(stringResource(R.string.analysis_gas_max_hours, gasMaxHours))
        Slider(
            value = gasMaxHours.toFloat(),
            onValueChange = { onGasMaxChange(it.toInt()) },
            valueRange = AnalysisWindowDefaults.GAS_MAX_HOURS_RANGE.first.toFloat()..
                AnalysisWindowDefaults.GAS_MAX_HOURS_RANGE.last.toFloat(),
            steps = AnalysisWindowDefaults.GAS_MAX_HOURS_RANGE.last -
                AnalysisWindowDefaults.GAS_MAX_HOURS_RANGE.first - 1
        )
        Text(
            stringResource(R.string.analysis_window_band, gasMinHours, gasMaxHours),
            style = MaterialTheme.typography.labelMedium
        )

        Text(
            stringResource(R.string.analysis_bristol_windows_title),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 8.dp)
        )
        for (type in AnalysisWindowDefaults.BRISTOL_TYPE_MIN..AnalysisWindowDefaults.BRISTOL_TYPE_MAX) {
            val band = bristolBands.getOrElse(type) { AnalysisWindowDefaults.defaultBristolBands()[type] }
            BristolTypeBandRow(
                type = type,
                minHours = band.minHours,
                maxHours = band.maxHours,
                onMinChange = { onBristolMinChange(type, it) },
                onMaxChange = { onBristolMaxChange(type, it) }
            )
        }
    }
}

@Composable
private fun BristolTypeBandRow(
    type: Int,
    minHours: Int,
    maxHours: Int,
    onMinChange: (Int) -> Unit,
    onMaxChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            stringResource(R.string.analysis_bristol_type_window, type, minHours, maxHours),
            style = MaterialTheme.typography.labelLarge
        )
        Text(stringResource(R.string.analysis_gas_min_hours, minHours))
        Slider(
            value = minHours.toFloat(),
            onValueChange = { onMinChange(it.toInt()) },
            valueRange = AnalysisWindowDefaults.BRISTOL_MIN_HOURS_RANGE.first.toFloat()..
                AnalysisWindowDefaults.BRISTOL_MIN_HOURS_RANGE.last.toFloat(),
            steps = 10
        )
        Text(stringResource(R.string.analysis_gas_max_hours, maxHours))
        Slider(
            value = maxHours.toFloat(),
            onValueChange = { onMaxChange(it.toInt()) },
            valueRange = AnalysisWindowDefaults.BRISTOL_MAX_HOURS_RANGE.first.toFloat()..
                AnalysisWindowDefaults.BRISTOL_MAX_HOURS_RANGE.last.toFloat(),
            steps = 20
        )
    }
}
