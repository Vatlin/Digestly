package com.intolerance.tracker.ui.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

/** Targets ~6 X labels across the series for readable spacing. */
private fun xLabelSpacing(pointCount: Int): Int =
    if (pointCount <= 1) 1 else maxOf(1, ceil(pointCount / 6.0).toInt())

/**
 * Skips labels glued to the visible edges so Vico does not assign them a near-zero
 * maxWidth (which clips e.g. "Jul 8" to "l 8") and so text does not run under the Y-axis.
 */
private class InsetHorizontalItemPlacer(
    private val delegate: HorizontalAxis.ItemPlacer
) : HorizontalAxis.ItemPlacer {
    override fun getShiftExtremeLines(context: CartesianDrawingContext): Boolean =
        delegate.getShiftExtremeLines(context)

    override fun getFirstLabelValue(context: CartesianMeasuringContext, maxLabelWidth: Float): Double? =
        null

    override fun getLastLabelValue(context: CartesianMeasuringContext, maxLabelWidth: Float): Double? =
        null

    override fun getLabelValues(
        context: CartesianDrawingContext,
        visibleXRange: ClosedFloatingPointRange<Double>,
        fullXRange: ClosedFloatingPointRange<Double>,
        maxLabelWidth: Float
    ): List<Double> {
        val raw = delegate.getLabelValues(context, visibleXRange, fullXRange, maxLabelWidth)
        val xSpacing = context.horizontalDimensions.xSpacing
        if (raw.isEmpty() || xSpacing <= 0f || maxLabelWidth <= 0f) return raw
        val marginX = (maxLabelWidth / 2f) / xSpacing * context.chartValues.xStep
        val inset = raw.filter { x ->
            x >= visibleXRange.start + marginX && x <= visibleXRange.endInclusive - marginX
        }
        return inset.ifEmpty { raw }
    }

    override fun getWidthMeasurementLabelValues(
        context: CartesianMeasuringContext,
        horizontalDimensions: HorizontalDimensions,
        fullXRange: ClosedFloatingPointRange<Double>
    ): List<Double> = emptyList()

    override fun getHeightMeasurementLabelValues(
        context: CartesianMeasuringContext,
        horizontalDimensions: HorizontalDimensions,
        fullXRange: ClosedFloatingPointRange<Double>,
        maxLabelWidth: Float
    ): List<Double> =
        delegate.getHeightMeasurementLabelValues(context, horizontalDimensions, fullXRange, maxLabelWidth)

    override fun getLineValues(
        context: CartesianDrawingContext,
        visibleXRange: ClosedFloatingPointRange<Double>,
        fullXRange: ClosedFloatingPointRange<Double>,
        maxLabelWidth: Float
    ): List<Double>? = delegate.getLineValues(context, visibleXRange, fullXRange, maxLabelWidth)

    override fun getStartHorizontalAxisInset(
        context: CartesianMeasuringContext,
        horizontalDimensions: HorizontalDimensions,
        tickThickness: Float,
        maxLabelWidth: Float
    ): Float = delegate.getStartHorizontalAxisInset(
        context,
        horizontalDimensions,
        tickThickness,
        maxLabelWidth
    )

    override fun getEndHorizontalAxisInset(
        context: CartesianMeasuringContext,
        horizontalDimensions: HorizontalDimensions,
        tickThickness: Float,
        maxLabelWidth: Float
    ): Float = delegate.getEndHorizontalAxisInset(
        context,
        horizontalDimensions,
        tickThickness,
        maxLabelWidth
    )
}

@Composable
private fun ThemedChartHost(content: @Composable () -> Unit) {
    ProvideVicoTheme(rememberM3VicoTheme()) {
        content()
    }
}

@Composable
private fun ChartAxisLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 4.dp)
    )
}

@Composable
private fun rememberYAxisOverrider(axisConfig: ChartAxisConfig?): AxisValueOverrider =
    if (axisConfig != null) {
        remember(axisConfig) {
            AxisValueOverrider.fixed(minY = 0.0, maxY = axisConfig.yMax.toDouble())
        }
    } else {
        remember { AxisValueOverrider.auto() }
    }

@Composable
private fun rememberConfiguredStartAxis(axisConfig: ChartAxisConfig?) =
    if (axisConfig != null) {
        val step = remember(axisConfig) {
            val ticks = axisConfig.yTickValues.sorted()
            if (ticks.size >= 2) (ticks[1] - ticks[0]).toDouble() else 1.0
        }
        val yFormatter = remember {
            CartesianValueFormatter { value, _, _ ->
                if (abs(value - value.roundToInt()) < 0.01) value.roundToInt().toString() else ""
            }
        }
        rememberStartAxis(
            itemPlacer = remember(step) { VerticalAxis.ItemPlacer.step(step = { step }) },
            valueFormatter = yFormatter
        )
    } else {
        rememberStartAxis(
            valueFormatter = remember {
                CartesianValueFormatter { value, _, _ ->
                    if (abs(value - value.roundToInt()) < 0.01) value.roundToInt().toString() else ""
                }
            }
        )
    }

@Composable
private fun rememberLabeledBottomAxis(labels: List<String>) =
    rememberBottomAxis(
        valueFormatter = remember(labels) {
            CartesianValueFormatter { value, _, _ ->
                val index = value.roundToInt()
                if (index in labels.indices) labels[index] else ""
            }
        },
        itemPlacer = remember(labels.size) {
            InsetHorizontalItemPlacer(
                HorizontalAxis.ItemPlacer.default(
                    spacing = xLabelSpacing(labels.size),
                    addExtremeLabelPadding = false
                )
            )
        }
    )

@Composable
private fun rememberColumnLayer(
    axisConfig: ChartAxisConfig?,
    barThickness: Dp?
): ColumnCartesianLayer {
    val axisOverrider = rememberYAxisOverrider(axisConfig)
    return if (barThickness != null) {
        val barColor = MaterialTheme.colorScheme.primary
        rememberColumnCartesianLayer(
            columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                rememberLineComponent(barColor, barThickness)
            ),
            axisValueOverrider = axisOverrider
        )
    } else if (axisConfig != null) {
        rememberColumnCartesianLayer(axisValueOverrider = axisOverrider)
    } else {
        rememberColumnCartesianLayer()
    }
}

@Composable
fun SafeLineChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    xLabels: List<String> = emptyList(),
    yAxisLabel: String? = null,
    axisConfig: ChartAxisConfig? = null,
    emptyLabel: String = "No chart data yet."
) {
    if (values.isEmpty()) {
        Text(emptyLabel, style = MaterialTheme.typography.bodySmall)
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
    emptyLabel: String = "No chart data yet."
) {
    if (values.isEmpty()) {
        Text(emptyLabel, style = MaterialTheme.typography.bodySmall)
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
    emptyLabel: String = "No chart data yet."
) {
    if (suspectValues.isEmpty() || clearValues.isEmpty()) {
        Text(emptyLabel, style = MaterialTheme.typography.bodySmall)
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
        )
    }
    yAxisLabel?.let { ChartAxisLabel(it) }
}
