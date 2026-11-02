package com.intolerance.tracker.ui.analysis

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.GroupSuspectResult
import com.intolerance.tracker.ui.common.EvidenceChip
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels

/** FODMAP groups ranked like ingredients; hidden until at least one group appears in a classified meal. */
fun LazyListScope.analysisGroupListSection(groups: List<GroupSuspectResult>) {
    if (groups.isEmpty()) return

    item {
        Text(
            stringResource(R.string.analysis_groups_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding(top = 8.dp)
                .semantics { heading() }
        )
        Text(
            stringResource(R.string.analysis_groups_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }

    items(groups, key = { "group-${it.group}" }) { result ->
        val name = LocalizedLabels.fodmapSubgroup(result.group)
        InfoCard(title = name) {
            EvidenceChip(result.stats.evidence, modifier = Modifier.padding(top = 6.dp))
            ExposureComparison(name = name, stats = result.stats)
        }
    }
}
