package com.intolerance.tracker.ui.common

import androidx.compose.runtime.Immutable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottomAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStartAxis
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.core.cartesian.data.AxisValueOverrider
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.layer.ColumnCartesianLayer

@Immutable
data class ChartAxisConfig(
    val yMax: Float,
    val yTickValues: List<Float>
)

private val ChartHeight = 200.dp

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
private fun ChartXLabelRow(
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    if (labels.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        labels.forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier.weight(1f)
            )
        }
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
        val axisOverrider = remember(axisConfig) {
            AxisValueOverrider.fixed(minY = 0.0, maxY = axisConfig.yMax.toDouble())
        }
        rememberLineCartesianLayer(axisValueOverrider = axisOverrider)
    } else {
        rememberLineCartesianLayer()
    }
    val startAxis = if (axisConfig != null) {
        val tickSet = remember(axisConfig) { axisConfig.yTickValues.map { it.toDouble() }.toSet() }
        val yFormatter = remember(axisConfig) {
            CartesianValueFormatter { value, _, _ ->
                if (tickSet.any { kotlin.math.abs(it - value) < 0.01 }) {
                    value.toInt().toString()
                } else {
                    ""
                }
            }
        }
        rememberStartAxis(valueFormatter = yFormatter)
    } else {
        rememberStartAxis()
    }
    ThemedChartHost {
        CartesianChartHost(
            chart = rememberCartesianChart(
                lineLayer,
                startAxis = startAxis,
                bottomAxis = rememberBottomAxis()
            ),
            modelProducer = modelProducer,
            modifier = modifier
                .fillMaxWidth()
                .height(ChartHeight)
        )
    }
    ChartXLabelRow(labels)
    yAxisLabel?.let { ChartAxisLabel(it) }
}

@Composable
fun SafeDualLineChart(
    primaryValues: List<Float>,
    secondaryValues: List<Float>,
    modifier: Modifier = Modifier,
    xLabels: List<String> = emptyList(),
    emptyLabel: String = "No chart data yet."
) {
    if (primaryValues.isEmpty() || secondaryValues.isEmpty()) {
        Text(emptyLabel, style = MaterialTheme.typography.bodySmall)
        return
    }
    val labels = xLabels.takeIf { it.size == primaryValues.size }
        ?: List(primaryValues.size) { (it + 1).toString() }
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(primaryValues, secondaryValues) {
        modelProducer.runTransaction {
            lineSeries {
                series(primaryValues)
                series(secondaryValues)
            }
        }
    }
    ThemedChartHost {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(),
                startAxis = rememberStartAxis(),
                bottomAxis = rememberBottomAxis()
            ),
            modelProducer = modelProducer,
            modifier = modifier
                .fillMaxWidth()
                .height(ChartHeight)
        )
    }
    ChartXLabelRow(labels)
}

@Composable
fun SafeColumnChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    xLabels: List<String> = emptyList(),
    yAxisLabel: String? = null,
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
    ThemedChartHost {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberColumnCartesianLayer(),
                startAxis = rememberStartAxis(),
                bottomAxis = rememberBottomAxis()
            ),
            modelProducer = modelProducer,
            modifier = modifier
                .fillMaxWidth()
                .height(ChartHeight)
        )
    }
    ChartXLabelRow(labels)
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
                    mergeMode = { ColumnCartesianLayer.MergeMode.Stacked }
                ),
                startAxis = rememberStartAxis(),
                bottomAxis = rememberBottomAxis()
            ),
            modelProducer = modelProducer,
            modifier = modifier
                .fillMaxWidth()
                .height(ChartHeight)
        )
    }
    ChartXLabelRow(labels)
    yAxisLabel?.let { ChartAxisLabel(it) }
}
