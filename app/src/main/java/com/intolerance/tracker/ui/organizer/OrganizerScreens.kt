package com.intolerance.tracker.ui.organizer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.ui.common.AppAddFab
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.BottomFade
import com.intolerance.tracker.ui.common.DefaultErrorContent
import com.intolerance.tracker.ui.common.EmptyState
import com.intolerance.tracker.ui.common.FodmapBadge
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.InfoTooltipButton
import com.intolerance.tracker.ui.common.IngredientCategories
import com.intolerance.tracker.ui.theme.Spacing

/** Height of the + button and its label, plus breathing room. */
private val FabClearance = 120.dp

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
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            AppAddFab(
                label = stringResource(R.string.add_ingredient),
                onClick = onAddCustomClick,
                modifier = Modifier.offset(y = 12.dp)
            )
        },
        topBar = {
            AppTopBar(
                title = stringResource(R.string.ingredients_title),
                primaryStyle = isTopLevel,
                navigationIcon = if (!isTopLevel) {
                    { AppTopBarBackButton(onClick = onBack) }
                } else {
                    null
                },
                actions = {
                    InfoTooltipButton(
                        text = stringResource(R.string.disclaimer_fodmap_ratings),
                        tint = if (isTopLevel) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Search and filters stay put while the list scrolls.
            Column(
                modifier = Modifier.padding(start = Spacing.l, end = Spacing.l, top = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.s)
            ) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::search,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.search_ingredients)) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.search("") }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_clear_search))
                            }
                        }
                    }
                )
                IngredientFilterRow(
                    category = state.filterCategory,
                    levels = state.filterLevels,
                    favoritesOnly = state.favoritesOnly,
                    onCategorySelected = viewModel::setCategory,
                    onLevelToggled = viewModel::toggleLevel,
                    onFavoritesToggled = viewModel::toggleFavoritesOnly
                )
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    // Extra room at the bottom so the + button never hides the last row.
                    contentPadding = PaddingValues(
                        start = Spacing.l,
                        end = Spacing.l,
                        top = Spacing.l,
                        bottom = FabClearance
                    ),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s)
                ) {
                    when {
                        state.hasError -> item {
                            DefaultErrorContent(message = "", onRetry = viewModel::refresh)
                        }
                        state.isLoading -> item {
                            Box(modifier = Modifier.fillMaxWidth().padding(Spacing.xl), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        state.results.isEmpty() -> item {
                            EmptyState(
                                icon = Icons.Default.Search,
                                title = stringResource(R.string.ingredients_empty_title),
                                body = stringResource(R.string.ingredients_empty_body),
                                actionLabel = stringResource(R.string.add_custom_ingredient),
                                onAction = onAddCustomClick
                            )
                        }
                        else -> items(state.results, key = { it.id }) { ingredient ->
                            IngredientListRow(
                                ingredient = ingredient,
                                onClick = onIngredientClick?.let { click -> { click(ingredient.externalId) } },
                                onToggleFavorite = { viewModel.toggleFavorite(ingredient) }
                            )
                        }
                    }
                }
                BottomFade(modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun IngredientListRow(
    ingredient: IngredientEntity,
    onClick: (() -> Unit)?,
    onToggleFavorite: () -> Unit
) {
    InfoCard(
        title = null,
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        contentPadding = PaddingValues(start = Spacing.l, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.xs)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            Text(IngredientCategories.emojiFor(ingredient.category), style = MaterialTheme.typography.titleLarge)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s)
            ) {
                Text(
                    text = ingredient.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                FodmapBadge(ingredient.fodmapLevel)
                if (ingredient.ratingAgreement.equals("DISAGREE", ignoreCase = true)) {
                    SourcesDifferIcon()
                }
            }
            IconToggleButton(checked = ingredient.isFavorite, onCheckedChange = { onToggleFavorite() }) {
                Icon(
                    imageVector = if (ingredient.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                    contentDescription = stringResource(
                        if (ingredient.isFavorite) R.string.cd_favorite_remove else R.string.cd_favorite_add
                    ),
                    tint = if (ingredient.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}
