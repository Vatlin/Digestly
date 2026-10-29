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
import androidx.compose.foundation.BorderStroke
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


/** Evidence badge: shape-coded dots + text, never colour alone. */
@Composable
fun EvidenceChip(level: EvidenceLevel, modifier: Modifier = Modifier) {
    val semantic = appSemanticColors()
    val accent = when (level) {
        EvidenceLevel.STRONG -> semantic.danger
        EvidenceLevel.EMERGING -> semantic.warning
        EvidenceLevel.EARLY, EvidenceLevel.INSUFFICIENT, EvidenceLevel.NO_LINK ->
            MaterialTheme.colorScheme.outline
    }
    val dots = when (level) {
        EvidenceLevel.STRONG -> "●●●"
        EvidenceLevel.EMERGING -> "●●○"
        EvidenceLevel.EARLY -> "●○○"
        EvidenceLevel.INSUFFICIENT -> "○○○"
        EvidenceLevel.NO_LINK -> "—"
    }
    Surface(
        modifier = modifier,
        color = Color.Transparent,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, accent)
    ) {
        Text(
            text = "$dots  ${LocalizedLabels.evidence(level)}",
            style = MaterialTheme.typography.labelMedium,
            color = if (accent == MaterialTheme.colorScheme.outline) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                accent
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** One labelled horizontal bar on a fixed 0–100% scale. */
@Composable
fun RateBar(
    label: String,
    detail: String,
    rate: Double,
    color: Color,
    modifier: Modifier = Modifier
) {
    val percent = (rate * 100).roundToInt().coerceIn(0, 100)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            if (percent > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(percent / 100f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(color)
                )
            }
        }
        Text(
            text = detail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/** The core "with vs without" comparison used by list rows and the detail screen. */
@Composable
fun WithWithoutBars(
    withLabel: String,
    withDetail: String,
    withRate: Double,
    withoutLabel: String,
    withoutDetail: String,
    withoutRate: Double?,
    modifier: Modifier = Modifier
) {
    val chart = chartColors()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RateBar(
            label = withLabel,
            detail = withDetail,
            rate = withRate,
            color = chart.symptom
        )
        if (withoutRate != null) {
            RateBar(
                label = withoutLabel,
                detail = withoutDetail,
                rate = withoutRate,
                color = chart.clear
            )
        }
    }
}

@Composable
fun ChartLegendItem(color: Color, text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}

