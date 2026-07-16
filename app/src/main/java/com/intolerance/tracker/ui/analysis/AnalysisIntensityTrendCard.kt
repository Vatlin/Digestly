package com.intolerance.tracker.ui.analysis

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.domain.analysis.TrendPoint
import com.intolerance.tracker.ui.common.ChartAxisConfig
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.SafeColumnChart
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.common.isLoading

@Composable
fun AnalysisIntensityTrendCard(
    outcomeType: OutcomeAnalysisType,
    intensityTrend: List<TrendPoint>,
    dataState: UiState<*>
) {
    InfoCard(title = intensityTrendTitle(outcomeType)) {
        Text(
            stringResource(R.string.trend_range_auto),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SafeColumnChart(
            values = intensityTrend.map { it.value.toFloat() },
            xLabels = intensityTrend.map { it.label },
            axisConfig = intensityTrendAxisConfig(outcomeType),
            barThickness = 5.dp,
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

@Composable
private fun intensityTrendTitle(outcomeType: OutcomeAnalysisType): String = when (outcomeType) {
    OutcomeAnalysisType.GAS -> stringResource(R.string.gas_trend_title)
    OutcomeAnalysisType.BRISTOL -> stringResource(R.string.bristol_trend_title)
}

private fun intensityTrendAxisConfig(outcomeType: OutcomeAnalysisType): ChartAxisConfig = when (outcomeType) {
    OutcomeAnalysisType.GAS -> ChartAxisConfig(yMax = 3f, yTickValues = listOf(1f, 2f, 3f))
    OutcomeAnalysisType.BRISTOL -> ChartAxisConfig(yMax = 7f, yTickValues = listOf(1f, 3f, 5f, 7f))
}
