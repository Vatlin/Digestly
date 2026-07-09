package com.intolerance.tracker.ui.organizer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.DisclaimerBanner
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.FodmapLevelDot
import com.intolerance.tracker.ui.common.IngredientFilterBar
import com.intolerance.tracker.ui.common.LocalizedLabels

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientBrowserScreen(
    isTopLevel: Boolean = false,
    onBack: () -> Unit = {},
    onIngredientClick: ((String) -> Unit)? = null,
    onAddCustomClick: () -> Unit = {},
    viewModel: IngredientBrowserViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.ingredients_title),
                primaryStyle = isTopLevel,
                navigationIcon = if (!isTopLevel) {
                    { AppTopBarBackButton(onClick = onBack) }
                } else {
                    null
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                DisclaimerBanner(stringResource(R.string.disclaimer_fodmap_ratings))
            }
            item {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::search,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.search_ingredients)) }
                )
            }
            item {
                IngredientFilterBar(
                    selectedCategory = state.filterCategory,
                    lowFodmapOnly = state.lowFodmapOnly,
                    onCategorySelected = viewModel::setCategory,
                    onLowFodmapOnlyChanged = viewModel::setLowFodmapOnly
                )
            }
            item {
                RowFilters(state.filterLevel, viewModel::setFilter)
            }
            item {
                OutlinedButton(
                    onClick = onAddCustomClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.add_custom_ingredient))
                }
            }
            items(state.results, key = { it.id }) { ingredient ->
                InfoCard(
                    title = ingredient.name,
                    modifier = if (onIngredientClick != null) {
                        Modifier.clickable { onIngredientClick(ingredient.externalId) }
                    } else {
                        Modifier
                    }
                ) {
                    IngredientDetailBody(
                        ingredient = ingredient,
                        onToggleFavorite = { viewModel.toggleFavorite(ingredient) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RowFilters(selected: String?, onSelect: (String?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.fodmap_level_label), style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(null, "LOW", "MODERATE", "HIGH").forEach { level ->
                FilterChip(
                    selected = selected == level,
                    onClick = { onSelect(level) },
                    label = {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (level != null) {
                                FodmapLevelDot(level)
                            }
                            Text(LocalizedLabels.fodmapLevel(level))
                        }
                    }
                )
            }
        }
    }
}
