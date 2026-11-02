package com.intolerance.tracker.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.intolerance.tracker.R
import kotlin.math.abs
import kotlin.math.roundToInt

/** Plain-text summary of a series, because the drawn chart itself is invisible to screen readers. */
@Composable
internal fun chartDescription(yAxisLabel: String?, values: List<Float>): String {
    val summary = stringResource(
        R.string.chart_summary,
        values.size,
        formatChartValue(values.min()),
        formatChartValue(values.max()),
        formatChartValue(values.last())
    )
    return listOfNotNull(yAxisLabel, summary).joinToString(". ")
}

@Composable
internal fun stackedChartDescription(
    yAxisLabel: String?,
    suspectValues: List<Float>,
    clearValues: List<Float>
): String {
    val summary = stringResource(
        R.string.chart_summary_stacked,
        suspectValues.size,
        formatChartValue(suspectValues.last()),
        formatChartValue(suspectValues.max()),
        formatChartValue(clearValues.last()),
        formatChartValue(clearValues.max())
    )
    return listOfNotNull(yAxisLabel, summary).joinToString(". ")
}

private fun formatChartValue(value: Float): String =
    if (abs(value) >= 10f || value == value.roundToInt().toFloat()) {
        value.roundToInt().toString()
    } else {
        String.format(java.util.Locale.getDefault(), "%.1f", value)
    }
