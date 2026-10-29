package com.intolerance.tracker.ui.analysis

import com.intolerance.tracker.ui.common.AppFilterChip

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.analysis.SuspectResult
import com.intolerance.tracker.ui.common.EvidenceChip
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.theme.Spacing

/** Sort and search live behind one chip so suspects appear before any controls. */
@Composable
internal fun AnalysisFilters(
    sortMode: SortMode,
    onSortChange: (SortMode) -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(query.isNotBlank()) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        AppFilterChip(
            selected = expanded,
            onClick = { expanded = !expanded },
            label = { Text(stringResource(R.string.analysis_filters)) },
            leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null) }
        )
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    AppFilterChip(
                        selected = sortMode == SortMode.STRONGEST,
                        onClick = { onSortChange(SortMode.STRONGEST) },
                        label = { Text(stringResource(R.string.sort_strongest)) }
                    )
                    AppFilterChip(
                        selected = sortMode == SortMode.MOST_DATA,
                        onClick = { onSortChange(SortMode.MOST_DATA) },
                        label = { Text(stringResource(R.string.sort_most_data)) }
                    )
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.search_ingredients)) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_clear_search))
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
internal fun SuspectCard(
    rank: Int?,
    suspect: SuspectResult,
    onClick: () -> Unit
) {
    InfoCard(
        title = null,
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (rank != null) "$rank. ${suspect.ingredientName}" else suspect.ingredientName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                EvidenceChip(suspect.stats.evidence, modifier = Modifier.padding(top = Spacing.xs))
                ExposureComparison(name = suspect.ingredientName, stats = suspect.stats)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
