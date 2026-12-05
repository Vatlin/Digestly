package com.intolerance.tracker.ui.organizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.model.ListClassificationAsset
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.DefaultErrorContent
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.common.UiStateContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IngredientDetailScreen(
    onBack: () -> Unit,
    onEdit: (externalId: String) -> Unit,
    viewModel: IngredientDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val shown = (state as? UiState.Content)?.value
    val title = shown?.name ?: stringResource(R.string.ingredient_default_title)

    Scaffold(
        topBar = {
            AppTopBar(
                title = title,
                navigationIcon = { AppTopBarBackButton(onClick = onBack) },
                actions = {
                    if (shown?.isCustom == true) {
                        IconButton(onClick = { onEdit(shown.externalId) }) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = stringResource(R.string.cd_edit_ingredient)
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            IngredientDetailBody(
                                ingredient = ingredient,
                                onToggleFavorite = viewModel::toggleFavorite
                            )
                            Text(
                                text = stringResource(R.string.disclaimer_fodmap_ratings),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
    val molecules = ingredient.fodmapGroups.splitCsv()
    val sources = ingredient.sources.splitCsv()
    val classifications = ListClassificationAsset.parseJsonArray(ingredient.classificationsJson)
    val disagree = ingredient.ratingAgreement.equals("DISAGREE", ignoreCase = true)

    InfoCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LevelSection(ingredient = ingredient, disagree = disagree)
            if (molecules.isNotEmpty()) {
                MoleculesSection(molecules)
            }
            if (sources.isNotEmpty() || classifications.isNotEmpty()) {
                DetailsSection(sources = sources, classifications = classifications)
            }
            TextButton(
                onClick = onToggleFavorite,
                modifier = Modifier.semantics { selected = ingredient.isFavorite }
            ) {
                Text(
                    stringResource(
                        if (ingredient.isFavorite) R.string.favorite_active else R.string.favorite_add
                    )
                )
            }
        }
    }
}
