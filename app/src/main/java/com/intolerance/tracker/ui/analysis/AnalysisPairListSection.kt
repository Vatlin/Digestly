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
import com.intolerance.tracker.domain.analysis.PairSuspectResult
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.ScoreBarRow

fun LazyListScope.AnalysisPairListSection(pairSuspects: List<PairSuspectResult>) {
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
            modifier = Modifier.padding(top = 4.dp)
        )
    }

    if (pairSuspects.isEmpty()) {
        item {
            InfoCard(title = stringResource(R.string.no_combinations_title)) {
                Text(stringResource(R.string.no_combinations_body))
            }
        }
    } else {
        itemsIndexed(pairSuspects.take(10)) { index, pair ->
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
        ScoreBarRow(
            label = stringResource(
                R.string.score_confidence,
                LocalizedLabels.scoreLabel(pair.score),
                LocalizedLabels.confidenceLevel(pair.confidence)
            ),
            scorePercent = pair.score,
            confidencePercent = pair.confidencePercent
        )
        Text(
            stringResource(
                R.string.suspects_clear,
                pair.suspectCount,
                pair.clearCount
            )
        )
    }
}
