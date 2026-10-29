package com.intolerance.tracker.ui.organizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.model.ListClassificationAsset
import com.intolerance.tracker.ui.common.ExpandToggleButton
import com.intolerance.tracker.ui.common.FodmapLevelDot
import com.intolerance.tracker.ui.common.IngredientCategories
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.fodmapColor
import com.intolerance.tracker.ui.theme.appSemanticColors

@Composable
internal fun DetailsSection(sources: List<String>, classifications: List<ListClassificationAsset>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ExpandToggleButton(
            expanded = expanded,
            onToggle = { expanded = !expanded },
            showLabel = stringResource(R.string.ingredient_details_show),
            hideLabel = stringResource(R.string.ingredient_details_hide)
        )
        if (expanded) {
            if (sources.isNotEmpty()) {
                SourcesSection(sources)
            }
            if (classifications.isNotEmpty()) {
                ConflictsSection(classifications)
            }
        }
    }
}

@Composable
internal fun SourcesSection(sources: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.ingredient_sources_title),
            style = MaterialTheme.typography.titleSmall
        )
        sources.forEach { source ->
            Text(
                text = "• $source",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConflictsSection(classifications: List<ListClassificationAsset>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.ingredient_conflicts_title),
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            stringResource(R.string.ingredient_conflicts_intro),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        classifications.forEach { classification ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        classification.list,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    FodmapLevelDot(classification.level, decorative = true)
                    Text(
                        LocalizedLabels.fodmapLevel(classification.level),
                        color = fodmapColor(classification.level),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (classification.fodmapTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        classification.fodmapTags.forEach { tag ->
                            AssistChip(
                                onClick = {},
                                enabled = false,
                                label = {
                                    Text(
                                        LocalizedLabels.fodmapSubgroup(tag),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun String.splitCsv(): List<String> =
    split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
