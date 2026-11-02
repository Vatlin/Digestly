package com.intolerance.tracker.ui.analysis

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.EvidenceLevel
import com.intolerance.tracker.domain.analysis.OnsetHistogramBinner
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.domain.analysis.TrendRange
import com.intolerance.tracker.ui.common.AppFilterChip
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.ChartLegendItem
import com.intolerance.tracker.ui.common.CountBarChart
import com.intolerance.tracker.ui.common.EvidenceChip
import com.intolerance.tracker.ui.common.ExpandToggleButton
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.StackedCountBarChart
import com.intolerance.tracker.ui.common.UiStateContent
import com.intolerance.tracker.ui.theme.chartColors
import kotlin.math.roundToInt

@Composable
internal fun DetailsCard(content: AnalysisDetailContent) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    InfoCard(title = stringResource(R.string.details_settings_title)) {
        ExpandToggleButton(
            expanded = expanded,
            onToggle = { expanded = !expanded },
            showLabel = stringResource(R.string.details_show),
            hideLabel = stringResource(R.string.details_hide)
        )
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryRow(
                    stringResource(R.string.summary_outcome),
                    LocalizedLabels.outcomeAnalysisType(content.outcomeType)
                )
                SummaryRow(
                    stringResource(R.string.analysis_settings_window),
                    when (content.outcomeType) {
                        OutcomeAnalysisType.GAS -> content.gasBand?.let {
                            stringResource(R.string.analysis_window_band_summary, it.minHours, it.maxHours)
                        }.orEmpty()
                        OutcomeAnalysisType.BRISTOL ->
                            stringResource(R.string.analysis_bristol_window_summary)
                    }
                )
                SummaryRow(
                    stringResource(R.string.analysis_settings_threshold),
                    when (content.outcomeType) {
                        OutcomeAnalysisType.GAS -> stringResource(
                            R.string.gas_threshold_at,
                            LocalizedLabels.gasLevelLabel(content.gasThreshold)
                        )
                        OutcomeAnalysisType.BRISTOL -> stringResource(
                            R.string.bristol_symptom_rule,
                            content.bristolThreshold
                        )
                    }
                )
                SummaryRow(
                    stringResource(R.string.analysis_settings_total_meals),
                    content.totalMealsWithIngredient.toString()
                )
                SummaryRow(
                    stringResource(R.string.analysis_settings_excluded),
                    stringResource(R.string.analysis_settings_excluded_value, content.excludedCount)
                )
                content.suspect?.takeIf { it.averageOnsetHours != null }?.let { suspect ->
                    SummaryRow(
                        stringResource(R.string.summary_outcome_appears),
                        stringResource(R.string.outcome_appears_hours, suspect.averageOnsetHours ?: 0.0)
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
