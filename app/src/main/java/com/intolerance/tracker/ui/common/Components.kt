package com.intolerance.tracker.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.ui.theme.appSemanticColors

@Composable
fun ScoreBarRow(
    label: String,
    scorePercent: Int,
    confidencePercent: Int,
    modifier: Modifier = Modifier
) {
    val semantic = appSemanticColors()
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
        ) {
            MetricBar(
                modifier = Modifier.weight(1f),
                fraction = scorePercent / 100f,
                color = semantic.danger,
                description = "Score $scorePercent percent"
            )
            MetricBar(
                modifier = Modifier.weight(1f),
                fraction = confidencePercent / 100f,
                color = semantic.success,
                description = "Confidence $confidencePercent percent"
            )
        }
    }
}

@Composable
private fun MetricBar(
    fraction: Float,
    color: Color,
    description: String,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = modifier
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(trackColor)
            .semantics { contentDescription = description }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
    }
}

@Composable
fun BaselineComparisonRow(
    withLabel: String,
    withoutLabel: String,
    withRatePercent: Int,
    withoutRatePercent: Int,
    modifier: Modifier = Modifier
) {
    val semantic = appSemanticColors()
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
    ) {
        BaselineRateBar(
            label = withLabel,
            ratePercent = withRatePercent,
            color = semantic.danger
        )
        BaselineRateBar(
            label = withoutLabel,
            ratePercent = withoutRatePercent,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun BaselineRateBar(
    label: String,
    ratePercent: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "$label  $ratePercent%",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        MetricBar(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            fraction = ratePercent / 100f,
            color = color,
            description = "$label $ratePercent percent symptom rate"
        )
    }
}

@Composable
fun InfoCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardModifier = modifier.fillMaxWidth()
    val cardContent: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(contentPadding)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface
                )
            }
            content()
        }
    }

    if (isSystemInDarkTheme()) {
        OutlinedCard(
            modifier = cardModifier,
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.outlinedCardColors(containerColor = colorScheme.surface),
            border = BorderStroke(1.dp, colorScheme.outlineVariant)
        ) {
            cardContent()
        }
    } else {
        Card(
            modifier = cardModifier,
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            cardContent()
        }
    }
}

@Composable
fun DisclaimerBanner(text: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}
