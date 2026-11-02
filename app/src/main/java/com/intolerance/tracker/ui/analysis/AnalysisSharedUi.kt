package com.intolerance.tracker.ui.analysis

import com.intolerance.tracker.ui.common.AppButton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.CorrelationEngine
import com.intolerance.tracker.domain.analysis.ExposureStats
import com.intolerance.tracker.ui.common.WithWithoutBars

/** With-vs-without bars plus a "log N more meals" nudge while the comparison is still thin. */
@Composable
fun ExposureComparison(
    name: String,
    stats: ExposureStats,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WithWithoutBars(
            withLabel = stringResource(R.string.baseline_with, name),
            withDetail = pluralStringResource(R.plurals.meals_fraction, stats.withTotal, stats.withSymptom, stats.withTotal),
            withRate = stats.rateWith,
            withoutLabel = stringResource(R.string.baseline_without, name),
            withoutDetail = pluralStringResource(
                R.plurals.meals_fraction,
                stats.withoutTotal,
                stats.withoutSymptom,
                stats.withoutTotal
            ),
            withoutRate = stats.rateWithout
        )
        val needWith = (CorrelationEngine.MIN_GROUP_MEALS - stats.withTotal).coerceAtLeast(0)
        val needWithout = (CorrelationEngine.MIN_GROUP_MEALS - stats.withoutTotal).coerceAtLeast(0)
        when {
            needWith > 0 -> NeedsMoreHint(pluralStringResource(R.plurals.needs_more_with, needWith, needWith))
            needWithout > 0 -> NeedsMoreHint(pluralStringResource(R.plurals.needs_more_without, needWithout, needWithout))
        }
    }
}

@Composable
private fun NeedsMoreHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HowItWorksSheet(onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.how_it_works_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(stringResource(R.string.how_it_works_1), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.how_it_works_2), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.how_it_works_3), style = MaterialTheme.typography.bodyMedium)
            Text(
                stringResource(R.string.disclaimer_correlation),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AppButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.how_it_works_close))
            }
        }
    }
}
