package com.intolerance.tracker.ui.organizer

import com.intolerance.tracker.ui.common.AppFilterChip

import com.intolerance.tracker.ui.common.AppButton

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.AppTopBarBackButton
import com.intolerance.tracker.ui.common.DisclaimerBanner
import com.intolerance.tracker.ui.common.FodmapLevelDot
import com.intolerance.tracker.ui.common.IngredientCategories
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.SaveResultEffect
import com.intolerance.tracker.ui.common.fodmapColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddCustomIngredientScreen(
    onDone: (externalId: String?) -> Unit,
    onBack: () -> Unit,
    viewModel: AddCustomIngredientViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    SaveResultEffect(
        saved = state.saved,
        saveFailed = state.saveFailed,
        snackbarHostState = snackbarHostState,
        onSaved = { onDone(state.savedExternalId) },
        onFailureShown = viewModel::saveFailureShown
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AppTopBar(
                title = stringResource(
                    if (state.isEditing) {
                        R.string.edit_custom_ingredient_title
                    } else {
                        R.string.add_custom_ingredient_title
                    }
                ),
                navigationIcon = { AppTopBarBackButton(onClick = onBack) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DisclaimerBanner(stringResource(R.string.disclaimer_fodmap_ratings))

            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::setName,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.ingredient_name_label)) },
                singleLine = true
            )

            Text(stringResource(R.string.category_label), style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IngredientCategories.all.forEach { category ->
                    AppFilterChip(
                        selected = state.category == category.id,
                        onClick = { viewModel.setCategory(category.id) },
                        label = {
                            Text("${category.emoji} ${LocalizedLabels.categoryLabel(category.id)}")
                        }
                    )
                }
            }

            Text(stringResource(R.string.fodmap_level_label), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LOW", "MODERATE", "HIGH", "UNKNOWN").forEach { level ->
                    AppFilterChip(
                        selected = state.fodmapLevel == level,
                        onClick = { viewModel.setFodmapLevel(level) },
                        label = { Text(LocalizedLabels.fodmapLevel(level)) }
                    )
                }
            }

            val selectedLevel = state.fodmapLevel
            if (selectedLevel != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FodmapLevelDot(selectedLevel, decorative = true)
                    Text(
                        text = stringResource(
                            R.string.fodmap_level_value,
                            LocalizedLabels.fodmapLevel(state.fodmapLevel)
                        ),
                        color = fodmapColor(selectedLevel),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            AppButton(
                onClick = viewModel::save,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.canSave
            ) {
                Text(
                    stringResource(
                        if (state.isEditing) R.string.save_ingredient_button else R.string.add_ingredient_button
                    )
                )
            }
        }
    }
}
