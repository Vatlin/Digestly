package com.intolerance.tracker.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.theme.chartColors
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottomAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStartAxis
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.stacked
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.segmented
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.core.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.core.cartesian.CartesianMeasuringContext
import com.patrykandpatrick.vico.core.cartesian.HorizontalDimensions
import com.patrykandpatrick.vico.core.cartesian.HorizontalLayout
import com.patrykandpatrick.vico.core.cartesian.Scroll
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.AxisValueOverrider
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.layer.ColumnCartesianLayer
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

@Immutable
data class ChartAxisConfig(
    val yMax: Float,
    val yTickValues: List<Float>
)

private val ChartHeight = 200.dp

/** Keeps the chart's footprint when there is no data so the card does not collapse and jump. */
@Composable
private fun ChartEmptyState(label: String?) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ChartHeight),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label ?: stringResource(R.string.no_chart_data),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SafeLineChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    xLabels: List<String> = emptyList(),
    yAxisLabel: String? = null,
    axisConfig: ChartAxisConfig? = null,
    emptyLabel: String? = null
) {
    if (values.isEmpty()) {
        ChartEmptyState(emptyLabel)
        return
    }
    val labels = xLabels.takeIf { it.size == values.size }
        ?: List(values.size) { (it + 1).toString() }
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(values) {
        modelProducer.runTransaction {
            lineSeries { series(values) }
        }
    }
    val lineLayer = if (axisConfig != null) {
        val axisOverrider = rememberYAxisOverrider(axisConfig)
        rememberLineCartesianLayer(axisValueOverrider = axisOverrider)
    } else {
        rememberLineCartesianLayer()
    }
    val description = chartDescription(yAxisLabel, values)
    ThemedChartHost {
        CartesianChartHost(
            chart = rememberCartesianChart(
                lineLayer,
                startAxis = rememberConfiguredStartAxis(axisConfig),
                bottomAxis = rememberLabeledBottomAxis(labels),
                horizontalLayout = HorizontalLayout.segmented()
            ),
            modelProducer = modelProducer,
            modifier = modifier
                .fillMaxWidth()
                .height(ChartHeight)
                .semantics { contentDescription = description }
        )
    }
    yAxisLabel?.let { ChartAxisLabel(it) }
}

@Composable
fun SafeColumnChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    xLabels: List<String> = emptyList(),
    yAxisLabel: String? = null,
    axisConfig: ChartAxisConfig? = null,
    barThickness: Dp? = null,
    scrollable: Boolean = false,
    emptyLabel: String? = null
) {
    if (values.isEmpty()) {
        ChartEmptyState(emptyLabel)
        return
    }
    val labels = if (xLabels.size == values.size) {
        xLabels
    } else {
        List(values.size) { "${it}h" }
    }
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(values) {
        modelProducer.runTransaction {
            columnSeries { series(values) }
        }
    }
    val scrollState = if (scrollable) {
        rememberVicoScrollState(
            initialScroll = Scroll.Absolute.End,
            autoScroll = Scroll.Absolute.End
        )
    } else {
        rememberVicoScrollState(scrollEnabled = false)
    }
    val description = chartDescription(yAxisLabel, values)
    ThemedChartHost {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberColumnLayer(axisConfig, barThickness),
                startAxis = rememberConfiguredStartAxis(axisConfig),
                bottomAxis = rememberLabeledBottomAxis(labels),
                horizontalLayout = HorizontalLayout.segmented()
            ),
            modelProducer = modelProducer,
            scrollState = scrollState,
            modifier = modifier
                .fillMaxWidth()
                .height(ChartHeight)
                .semantics { contentDescription = description }
        )
    }
    yAxisLabel?.let { ChartAxisLabel(it) }
}

@Composable
fun SafeStackedColumnChart(
    suspectValues: List<Float>,
    clearValues: List<Float>,
    modifier: Modifier = Modifier,
    xLabels: List<String> = emptyList(),
    yAxisLabel: String? = null,
    emptyLabel: String? = null
) {
    if (suspectValues.isEmpty() || clearValues.isEmpty()) {
        ChartEmptyState(emptyLabel)
        return
    }
    val labels = xLabels.takeIf { it.size == suspectValues.size }
        ?: List(suspectValues.size) { (it + 1).toString() }
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(suspectValues, clearValues) {
        modelProducer.runTransaction {
            columnSeries {
                series(suspectValues)
                series(clearValues)
            }
        }
    }
    val description = stackedChartDescription(yAxisLabel, suspectValues, clearValues)
    ThemedChartHost {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberColumnCartesianLayer(
                    mergeMode = { ColumnCartesianLayer.MergeMode.stacked() }
                ),
                startAxis = rememberConfiguredStartAxis(null),
                bottomAxis = rememberLabeledBottomAxis(labels),
                horizontalLayout = HorizontalLayout.segmented()
            ),
            modelProducer = modelProducer,
            modifier = modifier
                .fillMaxWidth()
                .height(ChartHeight)
                .semantics { contentDescription = description }
        )
    }
    yAxisLabel?.let { ChartAxisLabel(it) }
}
