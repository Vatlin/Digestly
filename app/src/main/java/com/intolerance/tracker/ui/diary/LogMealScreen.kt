package com.intolerance.tracker.ui.diary

import com.intolerance.tracker.ui.common.AppFilterChip

import com.intolerance.tracker.ui.common.AppSaveButton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.MealType
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.SaveResultEffect
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.common.UiStateContent
import com.intolerance.tracker.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogMealScreen(
    onDone: () -> Unit,
    isDuplicate: Boolean = false,
    onAddCustom: () -> Unit = {},
    viewModel: LogMealViewModel = hiltViewModel()
) {
    val screenState by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    SaveResultEffect(
        saved = screenState.saved,
        saveFailed = screenState.saveFailed,
        snackbarHostState = snackbarHostState,
        onSaved = onDone,
        onFailureShown = viewModel::saveFailureShown
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(
                    if (screenState.isEditing && !isDuplicate) R.string.edit_meal_title else R.string.log_meal_title
                ),
                actions = {
                    if (isDuplicate && screenState.isEditing) {
                        DiscardDuplicateButton(onConfirm = viewModel::discardDuplicate)
                    }
                }
            )
        },
        bottomBar = {
            val formState = (screenState.form as? UiState.Content)?.value
            if (formState != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .padding(horizontal = Spacing.m, vertical = Spacing.s),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    CollapsibleNotes(notes = formState.notes, onNotesChange = viewModel::setNotes)
                    if (formState.selectedIngredients.isEmpty()) {
                        Text(
                            text = stringResource(R.string.add_one_ingredient),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AppSaveButton(
                        text = stringResource(R.string.save),
                        onClick = viewModel::save,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = formState.selectedIngredients.isNotEmpty() && !screenState.isSaving
                    )
                }
            }
        }
    ) { padding ->
        UiStateContent(
            state = screenState.form,
            modifier = Modifier.fillMaxSize().padding(padding),
            onRetry = viewModel::retry
        ) { formState, contentModifier ->
            val selectedIds = formState.selectedIngredients.map { it.id }.toSet()
            Column(
                modifier = contentModifier
                    .fillMaxSize()
                    .padding(horizontal = Spacing.m, vertical = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.s)
            ) {
                LogDateTimeRow(occurredAt = formState.occurredAt, onChange = viewModel::setOccurredAt)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    MealType.logMealOptions.forEach { type ->
                        AppFilterChip(
                            selected = formState.mealType == type,
                            onClick = { viewModel.setMealType(type) },
                            label = {
                                Text(
                                    text = LocalizedLabels.mealType(type),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        )
                    }
                }
                SelectedIngredientsTray(
                    selected = formState.selectedIngredients,
                    onRemove = viewModel::removeIngredient
                )
                IngredientSearchField(query = formState.searchQuery, onQueryChange = viewModel::search)
                if (formState.searchQuery.isBlank()) {
                    IngredientChipRow(
                        title = stringResource(R.string.recent_ingredients),
                        ingredients = formState.recentIngredients.filter { it.id !in selectedIds },
                        onAdd = viewModel::addIngredient
                    )
                    IngredientChipRow(
                        title = stringResource(R.string.favorite_ingredients),
                        ingredients = formState.favoriteLowIngredients.filter { it.id !in selectedIds },
                        onAdd = viewModel::addIngredient
                    )
                }
                IngredientResultsList(
                    results = formState.searchResults,
                    selectedIds = selectedIds,
                    query = formState.searchQuery,
                    onAdd = viewModel::addIngredient,
                    onAddCustom = onAddCustom,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
