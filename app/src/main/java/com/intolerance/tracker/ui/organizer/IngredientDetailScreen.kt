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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.DefaultErrorContent
import com.intolerance.tracker.ui.common.DisclaimerBanner
import com.intolerance.tracker.ui.common.FodmapLevelDot
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.IngredientCategories
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.common.UiStateContent
import com.intolerance.tracker.ui.common.fodmapColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientDetailScreen(
    onBack: () -> Unit,
    viewModel: IngredientDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val title = when (val current = state) {
        is UiState.Content -> current.value.name
        else -> stringResource(R.string.ingredient_default_title)
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = title,
                navigationIcon = { AppTopBarBackButton(onClick = onBack) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DisclaimerBanner(stringResource(R.string.disclaimer_fodmap_ratings))
            }
            item {
                UiStateContent(
                    state = state,
                    error = { message, contentModifier ->
                        val text = when (message) {
                            IngredientDetailViewModel.NOT_FOUND_MESSAGE_KEY ->
                                stringResource(R.string.ingredient_not_found)
                            else -> message
                        }
                        DefaultErrorContent(message = text, modifier = contentModifier)
                    },
                    content = { ingredient, _ ->
                        IngredientDetailBody(
                            ingredient = ingredient,
                            onToggleFavorite = viewModel::toggleFavorite
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun IngredientDetailBody(
    ingredient: IngredientEntity,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    InfoCard(title = ingredient.name, modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(IngredientCategories.emojiFor(ingredient.category))
                Text(
                    stringResource(
                        R.string.category_prefix,
                        IngredientCategories.labelFor(ingredient.category)
                    )
                )
                FodmapLevelDot(ingredient.fodmapLevel)
            }
            Text(
                stringResource(
                    R.string.fodmap_level_value,
                    LocalizedLabels.fodmapLevel(ingredient.fodmapLevel)
                ),
                color = fodmapColor(ingredient.fodmapLevel)
            )
            if (ingredient.fodmapGroups.isNotBlank()) {
                Text(stringResource(R.string.groups_prefix, ingredient.fodmapGroups))
            }
            if (ingredient.servingNote.isNotBlank()) {
                Text(stringResource(R.string.serving_prefix, ingredient.servingNote))
            }
            if (ingredient.sources.isNotBlank()) {
                Text(
                    stringResource(R.string.sources_prefix, ingredient.sources),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = stringResource(
                    if (ingredient.isFavorite) R.string.favorite_active else R.string.favorite_add
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clickable(onClick = onToggleFavorite)
            )
        }
    }
}
