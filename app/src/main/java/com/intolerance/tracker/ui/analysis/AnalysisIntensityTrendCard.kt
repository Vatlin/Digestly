package com.intolerance.tracker.ui.analysis

import com.intolerance.tracker.ui.common.AppFilterChip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.domain.analysis.TrendPoint
import com.intolerance.tracker.ui.common.ChartAxisConfig
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.SafeColumnChart
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.common.isLoading

private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000
private const val DST_SLACK_MS = 12L * 60 * 60 * 1000

private val PercentAxis = ChartAxisConfig(yMax = 100f, yTickValues = listOf(0f, 50f, 100f))

@Composable
fun AnalysisIntensityTrendCard(
    outcomeType: OutcomeAnalysisType,
    symptomTrend: List<TrendPoint>,
    window: TrendWindow,
    onWindowChange: (TrendWindow) -> Unit,
    dataState: UiState<*>
) {
    val visible = visibleTrend(symptomTrend, window)
    InfoCard(title = stringResource(R.string.symptom_trend_title)) {
        Text(
            stringResource(
                R.string.symptom_trend_subtitle,
                LocalizedLabels.outcomeAnalysisType(outcomeType)
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            TrendWindow.entries.forEach { option ->
                AppFilterChip(
                    selected = window == option,
                    onClick = { onWindowChange(option) },
                    label = { Text(trendWindowLabel(option)) }
                )
            }
        }
        // Keyed on the window so the chart (and its scroll position) rebuilds for the new bar count.
        key(window) {
            SafeColumnChart(
                values = visible.map { it.value.toFloat() },
                xLabels = visible.map { it.label },
                yAxisLabel = stringResource(R.string.symptom_trend_y),
                axisConfig = PercentAxis,
                barThickness = 10.dp,
                scrollable = true,
                modifier = Modifier.padding(top = 8.dp),
                emptyLabel = if (dataState.isLoading) {
                    stringResource(R.string.loading_trend)
                } else {
                    stringResource(R.string.no_trend_data)
                }
            )
        }
    }
}

/** Last [TrendWindow.weeks] weeks of the series, anchored on the most recent logged week. */
internal fun visibleTrend(trend: List<TrendPoint>, window: TrendWindow): List<TrendPoint> {
    val weeks = window.weeks ?: return trend
    val latest = trend.lastOrNull()?.startMillis ?: return trend
    val cutoff = latest - (weeks - 1) * WEEK_MS - DST_SLACK_MS
    return trend.filter { it.startMillis >= cutoff }
}

@Composable
private fun trendWindowLabel(window: TrendWindow): String = when (window) {
    TrendWindow.FOUR_WEEKS -> stringResource(R.string.trend_range_4w)
    TrendWindow.TWELVE_WEEKS -> stringResource(R.string.trend_range_12w)
    TrendWindow.ALL -> stringResource(R.string.trend_range_all)
}
