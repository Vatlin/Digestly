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
internal fun VerdictCard(content: AnalysisDetailContent) {
    val name = content.ingredientName
    val stats = content.suspect?.stats
    InfoCard(title = stringResource(R.string.compare_title, name)) {
        if (stats == null) {
            Text(
                stringResource(R.string.verdict_insufficient, name),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
            return@InfoCard
        }
        EvidenceChip(stats.evidence, modifier = Modifier.padding(top = 6.dp))
        Text(
            text = when (stats.evidence) {
                EvidenceLevel.STRONG -> stringResource(R.string.verdict_strong, name)
                EvidenceLevel.EMERGING -> stringResource(R.string.verdict_emerging, name)
                EvidenceLevel.EARLY -> pluralStringResource(R.plurals.verdict_early, stats.withTotal, name, stats.withTotal)
                EvidenceLevel.INSUFFICIENT -> stringResource(R.string.verdict_insufficient, name)
                EvidenceLevel.NO_LINK -> stringResource(R.string.verdict_no_link, name)
            },
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 8.dp)
        )
        ExposureComparison(name = name, stats = stats)
        if (stats.withTotal > 0) {
            Text(
                stringResource(
                    R.string.interval_hint,
                    name,
                    (stats.ciLow * 100).roundToInt(),
                    (stats.ciHigh * 100).roundToInt()
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
internal fun OnsetCard(content: AnalysisDetailContent) {
    InfoCard(title = stringResource(R.string.onset_card_title)) {
        val histogram = content.suspect?.onsetHistogram.orEmpty()
        val peak = OnsetHistogramBinner.peakBinIndex(histogram)
        if (peak == null) {
            Text(
                stringResource(R.string.no_onset_data),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
            return@InfoCard
        }
        val peakText = stringResource(R.string.onset_peak, OnsetHistogramBinner.binLabel(peak))
        val window = content.gasBand
            ?.takeIf { content.outcomeType == OutcomeAnalysisType.GAS }
            ?.let { OnsetHistogramBinner.binRangeForWindow(it.minHours, it.maxHours) }

        Text(
            peakText,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
        )
        CountBarChart(
            values = histogram,
            xLabels = OnsetHistogramBinner.binStartLabels(),
            summary = stringResource(R.string.onset_a11y, peakText),
            highlight = window
        )
        Text(
            stringResource(R.string.onset_axis_caption),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
        )
        if (window != null) {
            Text(
                stringResource(R.string.onset_window_legend),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
internal fun ExposureTrendCard(
    content: AnalysisDetailContent,
    onRangeChange: (TrendRange) -> Unit
) {
    val chart = chartColors()
    val symptomColor = chart.symptom
    val clearColor = chart.clear
    InfoCard(title = stringResource(R.string.exposure_trend_title, content.ingredientName)) {
        // Chips stay visible even with no data so a short range can always be widened.
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            TrendRange.entries.forEach { option ->
                AppFilterChip(
                    selected = content.trendRange == option,
                    onClick = { onRangeChange(option) },
                    label = { Text(trendRangeLabel(option)) }
                )
            }
        }
        val trend = content.exposureTrend
        if (trend.none { it.symptomCount + it.clearCount > 0 }) {
            Text(
                stringResource(R.string.no_trend_data),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
            return@InfoCard
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            ChartLegendItem(symptomColor, stringResource(R.string.legend_symptom))
            ChartLegendItem(clearColor, stringResource(R.string.legend_clear))
        }
        // Keyed on the range so the chart rebuilds instead of reusing state from another bar count.
        key(content.trendRange) {
            StackedCountBarChart(
                symptomValues = trend.map { it.symptomCount },
                clearValues = trend.map { it.clearCount },
                xLabels = trend.map { it.label },
                summary = stringResource(R.string.exposure_chart_a11y),
                symptomColor = symptomColor,
                clearColor = clearColor
            )
        }
    }
}

@Composable
private fun trendRangeLabel(range: TrendRange): String = when (range) {
    TrendRange.THREE_MONTHS -> stringResource(R.string.trend_range_3mo)
    TrendRange.SIX_MONTHS -> stringResource(R.string.trend_range_6mo)
    TrendRange.TWELVE_MONTHS -> stringResource(R.string.trend_range_12mo)
    TrendRange.ALL -> stringResource(R.string.trend_range_all)
}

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
