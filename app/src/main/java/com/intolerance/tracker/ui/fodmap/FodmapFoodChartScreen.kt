package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.ui.common.AppFilterChip

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.FodmapLevelDot
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.InfoTooltipButton
import com.intolerance.tracker.ui.common.UiStateContent
import com.intolerance.tracker.ui.theme.appSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FodmapFoodChartScreen(
    onBack: () -> Unit,
    onIngredientClick: (String) -> Unit,
    viewModel: FodmapFoodChartViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.food_chart_title),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) },
                actions = {
                    InfoTooltipButton(
                        text = stringResource(R.string.food_chart_disclaimer) + "\n\n" +
                            stringResource(R.string.food_chart_level_note),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            )
        }
    ) { padding ->
        UiStateContent(
            state = state,
            modifier = Modifier.fillMaxSize().padding(padding),
            onRetry = viewModel::retry
        ) { categories, contentModifier ->
            val selected = categories.getOrNull(selectedIndex.coerceIn(0, (categories.size - 1).coerceAtLeast(0)))
            val semantic = appSemanticColors()
            LazyColumn(
                modifier = contentModifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEachIndexed { index, category ->
                            AppFilterChip(
                                selected = selectedIndex == index,
                                onClick = { selectedIndex = index },
                                label = {
                                    // The emoji is decoration: screen readers announce the plain category name only.
                                    Text(
                                        text = "${category.emoji} ${category.label}",
                                        modifier = Modifier.semantics { contentDescription = category.label }
                                    )
                                }
                            )
                        }
                    }
                }
                selected?.let { category ->
                    // Foods listed as "eat freely" that the ingredient data rates Moderate move to a caution list.
                    val (watchPortion, eatFreely) = category.eatFreely.partition {
                        it.isLinked && it.fodmapLevel == "MODERATE"
                    }
                    item {
                        FoodChartSection(
                            title = stringResource(R.string.eat_freely),
                            items = eatFreely,
                            headerColor = semantic.success,
                            onIngredientClick = onIngredientClick
                        )
                    }
                    if (watchPortion.isNotEmpty()) {
                        item {
                            FoodChartSection(
                                title = stringResource(R.string.watch_portion),
                                items = watchPortion,
                                headerColor = semantic.warning,
                                onIngredientClick = onIngredientClick
                            )
                        }
                    }
                    item {
                        FoodChartSection(
                            title = stringResource(R.string.avoid_completely),
                            items = category.avoid,
                            headerColor = semantic.danger,
                            onIngredientClick = onIngredientClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodChartSection(
    title: String,
    items: List<ResolvedFoodChartItem>,
    headerColor: Color,
    onIngredientClick: (String) -> Unit
) {
    InfoCard(title = title) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (items.isEmpty()) {
                Text(
                    text = stringResource(R.string.food_chart_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items.forEach { item ->
                val textColor = if (item.isLinked) headerColor else MaterialTheme.colorScheme.onSurfaceVariant
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .then(
                            if (item.isLinked) {
                                Modifier.clickable(role = Role.Button) { onIngredientClick(item.ingredientId) }
                            } else {
                                Modifier
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.isLinked && item.fodmapLevel != null) {
                        FodmapLevelDot(item.fodmapLevel)
                    } else {
                        Text("•", color = textColor)
                    }
                    Text(text = item.displayName, color = textColor)
                }
            }
        }
    }
}
