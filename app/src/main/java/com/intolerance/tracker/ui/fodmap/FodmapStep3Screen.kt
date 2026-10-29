package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.ui.common.AppButton

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.FodmapTolerance
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.ExpandToggleButton
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.theme.appSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FodmapStep3Screen(
    onBack: () -> Unit,
    onIngredientClick: (String) -> Unit = {},
    viewModel: FodmapViewModel = hiltViewModel()
) {
    val subgroups = viewModel.allSubgroups()
    val progress by viewModel.progress.collectAsStateWithLifecycle(initialValue = null)
    val challenges by viewModel.challenges.collectAsStateWithLifecycle(initialValue = emptyList())

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.step3_title),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Text(stringResource(R.string.step3_intro)) }
            item {
                OutlinedButton(
                    onClick = { viewModel.recomputeTolerancesFromChallenges() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.step3_sync_from_challenges))
                }
            }
            if (progress == null) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else items(subgroups) { subgroup ->
                val currentTolerance = progress?.let { toleranceForSubgroup(it, subgroup) }
                    ?: FodmapTolerance.UNKNOWN
                val derived = viewModel.derivedTolerance(subgroup, challenges)
                val dayRange = viewModel.sequenceDayRange(subgroup, challenges)
                SubgroupPersonalizationCard(
                    subgroup = subgroup,
                    currentTolerance = currentTolerance,
                    derivedTolerance = derived,
                    dayRange = dayRange,
                    onSelect = { viewModel.setTolerance(subgroup, it) },
                    onIngredientClick = onIngredientClick,
                    loadGuidance = { tolerance ->
                        viewModel.loadSubgroupIngredientGuidance(subgroup, tolerance)
                    }
                )
            }
        }
    }
}

@Composable
private fun SubgroupPersonalizationCard(
    subgroup: String,
    currentTolerance: FodmapTolerance,
    derivedTolerance: FodmapTolerance,
    dayRange: Pair<Int, Int>?,
    onSelect: (FodmapTolerance) -> Unit,
    onIngredientClick: (String) -> Unit,
    loadGuidance: suspend (FodmapTolerance) -> SubgroupIngredientGuidance
) {
    var expanded by remember { mutableStateOf(false) }
    var guidance by remember { mutableStateOf<SubgroupIngredientGuidance?>(null) }

    LaunchedEffect(currentTolerance, subgroup) {
        guidance = loadGuidance(currentTolerance)
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = LocalizedLabels.fodmapSubgroup(subgroup),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (currentTolerance != FodmapTolerance.UNKNOWN) {
                    TextButton(onClick = { onSelect(FodmapTolerance.UNKNOWN) }) {
                        Text(stringResource(R.string.reset))
                    }
                }
            }
            if (derivedTolerance != FodmapTolerance.UNKNOWN) {
                val sourceText = if (dayRange != null) {
                    stringResource(
                        R.string.step3_suggested_from_days,
                        LocalizedLabels.fodmapTolerance(derivedTolerance),
                        dayRange.first,
                        dayRange.second
                    )
                } else {
                    stringResource(
                        R.string.step3_suggested_result,
                        LocalizedLabels.fodmapTolerance(derivedTolerance)
                    )
                }
                Text(
                    text = sourceText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            SubgroupToleranceRow(
                currentTolerance = currentTolerance,
                onSelect = onSelect
            )
            val currentGuidance = guidance
            if (currentGuidance != null &&
                (currentGuidance.avoid.isNotEmpty() || currentGuidance.limit.isNotEmpty())
            ) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                ExpandToggleButton(
                    expanded = expanded,
                    onToggle = { expanded = !expanded },
                    showLabel = stringResource(R.string.step3_show_ingredients),
                    hideLabel = stringResource(R.string.step3_hide_ingredients)
                )
                if (expanded) {
                    val semantic = appSemanticColors()
                    if (currentGuidance.avoid.isNotEmpty()) {
                        Text(
                            stringResource(R.string.step3_ingredients_avoid),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = semantic.danger
                        )
                        currentGuidance.avoid.forEach { ingredient ->
                            Text(
                                text = ingredient.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onIngredientClick(ingredient.externalId) }
                                    .padding(vertical = 2.dp),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    if (currentGuidance.limit.isNotEmpty()) {
                        Text(
                            stringResource(R.string.step3_ingredients_limit),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        currentGuidance.limit.forEach { ingredient ->
                            Text(
                                text = ingredient.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onIngredientClick(ingredient.externalId) }
                                    .padding(vertical = 2.dp),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

