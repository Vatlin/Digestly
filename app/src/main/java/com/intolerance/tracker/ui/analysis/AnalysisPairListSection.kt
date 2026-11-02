package com.intolerance.tracker.ui.analysis

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.EvidenceLevel
import com.intolerance.tracker.domain.analysis.PairSuspectResult
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import com.intolerance.tracker.ui.common.EmptyState
import com.intolerance.tracker.ui.common.EvidenceChip
import com.intolerance.tracker.ui.common.InfoCard

private const val MAX_PAIRS = 5

fun LazyListScope.analysisPairListSection(pairSuspects: List<PairSuspectResult>) {
    val shown = pairSuspects
        .filter { it.stats.evidence != EvidenceLevel.NO_LINK }
        .take(MAX_PAIRS)

    item {
        Text(
            stringResource(R.string.top_combinations),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            stringResource(R.string.combinations_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }

    if (shown.isEmpty()) {
        item {
            EmptyState(
                icon = Icons.Default.Search,
                title = stringResource(R.string.no_combinations_title),
                body = stringResource(R.string.no_combinations_body)
            )
        }
    } else {
        itemsIndexed(shown) { index, pair ->
            AnalysisPairListItem(index = index, pair = pair)
        }
    }
}

@Composable
private fun AnalysisPairListItem(
    index: Int,
    pair: PairSuspectResult
) {
    InfoCard(title = "${index + 1}. ${pair.displayName}") {
        EvidenceChip(pair.stats.evidence, modifier = Modifier.padding(top = 6.dp))
        ExposureComparison(name = pair.displayName, stats = pair.stats)
    }
}
