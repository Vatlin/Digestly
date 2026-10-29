package com.intolerance.tracker.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.domain.analysis.EvidenceLevel
import com.intolerance.tracker.ui.theme.appSemanticColors
import com.intolerance.tracker.ui.theme.chartColors
import kotlin.math.roundToInt

private val ChartBarAreaHeight = 120.dp
private val ChartValueLabelHeight = 20.dp

/**
 * Plain bar chart with a value above each bar and a short label under it. Bars inside
 * [highlight] use [highlightColor], the rest a neutral tone. [summary] is what TalkBack reads.
 */
@Composable
fun CountBarChart(
    values: List<Int>,
    xLabels: List<String>,
    summary: String,
    modifier: Modifier = Modifier,
    highlight: IntRange? = null,
    highlightColor: Color = MaterialTheme.colorScheme.primary,
    baseColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
) {
    val maxValue = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = summary }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ChartBarAreaHeight + ChartValueLabelHeight),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            values.forEachIndexed { index, value ->
                val color = if (highlight == null || index in highlight) highlightColor else baseColor
                BarColumn(
                    modifier = Modifier.weight(1f),
                    label = value.takeIf { it > 0 }?.toString(),
                    segments = listOf(value to color),
                    maxValue = maxValue
                )
            }
        }
        ChartBaseline()
        ChartXLabels(xLabels)
    }
}

/** Stacked bars (symptom on top of clear) per period, for the exposure-over-time chart. */
@Composable
fun StackedCountBarChart(
    symptomValues: List<Int>,
    clearValues: List<Int>,
    xLabels: List<String>,
    summary: String,
    symptomColor: Color,
    clearColor: Color,
    modifier: Modifier = Modifier
) {
    val totals = symptomValues.zip(clearValues) { s, c -> s + c }
    val maxValue = (totals.maxOrNull() ?: 0).coerceAtLeast(1)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = summary }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ChartBarAreaHeight + ChartValueLabelHeight),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            totals.forEachIndexed { index, total ->
                BarColumn(
                    modifier = Modifier.weight(1f),
                    label = total.takeIf { it > 0 }?.toString(),
                    segments = listOf(symptomValues[index] to symptomColor, clearValues[index] to clearColor),
                    maxValue = maxValue
                )
            }
        }
        ChartBaseline()
        ChartXLabels(xLabels)
    }
}

/** Segments are drawn top-to-bottom in list order. */
@Composable
private fun BarColumn(
    label: String?,
    segments: List<Pair<Int, Color>>,
    maxValue: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
        val visible = segments.filter { it.first > 0 }
        visible.forEachIndexed { index, (value, color) ->
            val height = maxOf(2.dp, ChartBarAreaHeight * (value.toFloat() / maxValue))
            val shape = if (index == 0) {
                RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)
            } else {
                RoundedCornerShape(0.dp)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .clip(shape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun ChartBaseline() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun ChartXLabels(labels: List<String>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        labels.forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
