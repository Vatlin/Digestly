package com.intolerance.tracker.ui.fodmap

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.DisclaimerBanner
import com.intolerance.tracker.ui.common.InfoCard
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
                navigationIcon = { AppTopBarBackButton(onClick = onBack) }
            )
        }
    ) { padding ->
        UiStateContent(
            state = state,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) { categories, contentModifier ->
            val selected = categories.getOrNull(selectedIndex.coerceIn(0, (categories.size - 1).coerceAtLeast(0)))
            val semantic = appSemanticColors()
            LazyColumn(
                modifier = contentModifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    DisclaimerBanner(stringResource(R.string.food_chart_disclaimer))
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEachIndexed { index, category ->
                            FilterChip(
                                selected = selectedIndex == index,
                                onClick = { selectedIndex = index },
                                label = { Text("${category.emoji} ${category.label}") }
                            )
                        }
                    }
                }
                selected?.let { category ->
                    item {
                        FoodChartSection(
                            title = stringResource(R.string.eat_freely),
                            items = category.eatFreely,
                            headerColor = semantic.success,
                            onIngredientClick = onIngredientClick
                        )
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
            items.forEach { item ->
                val textColor = if (item.isLinked) headerColor else MaterialTheme.colorScheme.onSurfaceVariant
                Text(
                    text = "• ${item.displayName}",
                    color = textColor,
                    modifier = if (item.isLinked) {
                        Modifier.clickable { onIngredientClick(item.ingredientId) }
                    } else {
                        Modifier
                    }
                )
            }
        }
    }
}
