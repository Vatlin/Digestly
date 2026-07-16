package com.intolerance.tracker.ui.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.MealType
import com.intolerance.tracker.ui.common.AppTimePickerDialog
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.FodmapLevelDot
import com.intolerance.tracker.ui.common.IngredientCategories
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.common.UiStateContent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogMealScreen(
    onDone: () -> Unit,
    isDuplicate: Boolean = false,
    viewModel: LogMealViewModel = hiltViewModel()
) {
    val screenState by viewModel.state.collectAsStateWithLifecycle()
    val form = (screenState.form as? UiState.Content)?.value
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    if (showDatePicker && form != null) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = form.occurredAt
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedDate ->
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = form.occurredAt
                                val selected = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                    timeInMillis = selectedDate
                                }
                                set(Calendar.YEAR, selected.get(Calendar.YEAR))
                                set(Calendar.MONTH, selected.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, selected.get(Calendar.DAY_OF_MONTH))
                            }
                            viewModel.setOccurredAt(cal.timeInMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker && form != null) {
        val cal = Calendar.getInstance().apply { timeInMillis = form.occurredAt }
        AppTimePickerDialog(
            title = stringResource(R.string.select_time),
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = form.occurredAt
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                viewModel.setOccurredAt(updated.timeInMillis)
                showTimePicker = false
            }
        )
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(
                    if (screenState.isEditing) R.string.edit_meal_title else R.string.log_meal_title
                ),
                actions = {
                    if (isDuplicate && screenState.isEditing) {
                        FilledIconButton(
                            onClick = { viewModel.discardDuplicate(onDone) },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_discard_duplicated_meal)
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (screenState.form is UiState.Content) {
                val formState = (screenState.form as UiState.Content).value
                Surface(tonalElevation = 2.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .imePadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = formState.notes,
                            onValueChange = viewModel::setNotes,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.notes_optional)) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium
                        )
                        if (formState.selectedIngredients.isEmpty()) {
                            Text(
                                text = stringResource(R.string.add_one_ingredient),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { viewModel.save(onDone) },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = formState.selectedIngredients.isNotEmpty()
                        ) {
                            Text(
                                stringResource(
                                    if (screenState.isEditing) R.string.save_changes else R.string.save_meal
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        UiStateContent(
            state = screenState.form,
            modifier = Modifier.fillMaxSize().padding(padding)
        ) { formState, contentModifier ->
            Column(
                modifier = contentModifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactDateTimeField(
                        value = dateFormat.format(Date(formState.occurredAt)),
                        onClick = { showDatePicker = true },
                        icon = Icons.Default.CalendarToday,
                        modifier = Modifier.weight(1f)
                    )
                    CompactDateTimeField(
                        value = timeFormat.format(Date(formState.occurredAt)),
                        onClick = { showTimePicker = true },
                        icon = Icons.Default.Schedule,
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MealType.logMealOptions.forEach { type ->
                        FilterChip(
                            selected = formState.mealType == type,
                            onClick = { viewModel.setMealType(type) },
                            label = {
                                Text(
                                    text = LocalizedLabels.mealType(type),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            modifier = Modifier.heightIn(max = 38.dp)
                        )
                    }
                }
                if (formState.selectedIngredients.isEmpty()) {
                    Text(
                        text = stringResource(R.string.tap_ingredients_hint),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        formState.selectedIngredients.forEach { ingredient ->
                            InputChip(
                                selected = true,
                                onClick = { viewModel.removeIngredient(ingredient.id) },
                                label = {
                                    Text(
                                        text = ingredient.name,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(
                                            R.string.cd_remove_ingredient,
                                            ingredient.name
                                        ),
                                        modifier = Modifier.heightIn(max = 16.dp)
                                    )
                                },
                                modifier = Modifier.heightIn(max = 32.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = formState.searchQuery,
                    onValueChange = viewModel::search,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.search_ingredients)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions()
                )
                if (formState.favoriteLowIngredients.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        formState.favoriteLowIngredients.forEach { ingredient ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.addIngredient(ingredient) },
                                label = {
                                    Text(
                                        text = "${IngredientCategories.emojiFor(ingredient.category)} ${ingredient.name}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.heightIn(max = 32.dp)
                            )
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    items(formState.searchResults, key = { it.id }) { ingredient ->
                        val selected = formState.selectedIngredients.any { it.id == ingredient.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.addIngredient(ingredient) }
                                .background(
                                    if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = IngredientCategories.emojiFor(ingredient.category),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = ingredient.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1
                                )
                                FodmapLevelDot(ingredient.fodmapLevel)
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = stringResource(R.string.cd_added),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.heightIn(max = 18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
