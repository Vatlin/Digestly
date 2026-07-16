package com.intolerance.tracker.ui.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.AppTopBar
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.fodmapColor
import com.intolerance.tracker.ui.theme.appSemanticColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SymptomCardPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
private val CompactIconButtonSize = 36.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiaryScreen(
    onAddClick: () -> Unit,
    onEditMeal: (Long) -> Unit,
    onEditDuplicatedMeal: (Long) -> Unit,
    onEditOutcome: (Long) -> Unit,
    viewModel: DiaryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dateFormat = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    Scaffold(
        topBar = {
            AppTopBar(title = stringResource(R.string.diary_title), primaryStyle = true)
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 78.dp, start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.items.isEmpty()) {
                    item {
                        InfoCard(title = stringResource(R.string.diary_empty_title)) {
                            Text(stringResource(R.string.diary_empty_body))
                        }
                    }
                } else {
                    var lastDay = ""
                    items(state.items, key = { "${it.isMeal}_${it.id}" }) { item ->
                        val day = dateFormat.format(Date(item.timestamp))
                        if (day != lastDay) {
                            lastDay = day
                            Text(
                                text = day,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        if (item.isMeal) {
                            val title = LocalizedLabels.mealType(item.mealType!!)
                            InfoCard(title = title) {
                                Column {
                                    MealIngredientsText(item.ingredients)
                                    Row(
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        IconButton(
                                            onClick = {
                                                viewModel.copyMeal(item.id) { newMealId ->
                                                    onEditDuplicatedMeal(newMealId)
                                                }
                                            },
                                            modifier = Modifier.size(CompactIconButtonSize),
                                            colors = IconButtonDefaults.iconButtonColors()
                                        ) {
                                            Icon(
                                                Icons.Default.ContentCopy,
                                                contentDescription = stringResource(R.string.cd_copy_meal),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onEditMeal(item.id) },
                                            modifier = Modifier.size(CompactIconButtonSize),
                                            colors = IconButtonDefaults.iconButtonColors()
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = stringResource(R.string.cd_edit_meal),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { viewModel.deleteItem(item) },
                                            modifier = Modifier.size(CompactIconButtonSize),
                                            colors = IconButtonDefaults.iconButtonColors()
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = stringResource(R.string.cd_delete_entry),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            InfoCard(
                                title = null,
                                contentPadding = SymptomCardPadding
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutcomeSubtitle(
                                        item = item,
                                        gasThreshold = state.gasThreshold,
                                        bristolThreshold = state.bristolThreshold,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 4.dp)
                                    )
                                    DiaryOutcomeActions(
                                        onEdit = { onEditOutcome(item.id) },
                                        onDelete = { viewModel.deleteItem(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            FloatingActionButton(
                onClick = onAddClick,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = 4.dp)
                    .size(67.dp),
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = stringResource(R.string.cd_add_entry),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(29.dp)
                )
            }
        }
    }
}

@Composable
private fun DiaryOutcomeActions(
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
        IconButton(
            onClick = onEdit,
            modifier = Modifier.size(CompactIconButtonSize),
            colors = IconButtonDefaults.iconButtonColors()
        ) {
            Icon(
                Icons.Default.Edit,
                contentDescription = stringResource(R.string.cd_edit_symptoms),
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(CompactIconButtonSize),
            colors = IconButtonDefaults.iconButtonColors()
        ) {
            Icon(
                Icons.Default.Delete,
                contentDescription = stringResource(R.string.cd_delete_entry),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun OutcomeSubtitle(
    item: TimelineItem,
    gasThreshold: Int,
    bristolThreshold: Int,
    modifier: Modifier = Modifier
) {
    val errorColor = MaterialTheme.colorScheme.error
    val belowThresholdColor = appSemanticColors().success
    val text = buildAnnotatedString {
        var first = true
        item.outcomeGasLevel?.let { level ->
            if (!first) append(" · ")
            first = false
            val part = stringResource(R.string.gas_level, LocalizedLabels.gasLevelLabel(level))
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.Bold,
                    color = if (level >= gasThreshold) errorColor else belowThresholdColor
                )
            ) {
                append(part)
            }
        }
        item.outcomeBristolType?.let { type ->
            if (!first) append(" · ")
            val part = stringResource(R.string.bristol_type, type)
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.Bold,
                    color = if (type >= bristolThreshold) errorColor else belowThresholdColor
                )
            ) {
                append(part)
            }
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealIngredientsText(ingredients: List<MealIngredientDisplay>) {
    if (ingredients.isEmpty()) {
        Text(
            text = stringResource(R.string.no_ingredients),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ingredients.forEachIndexed { index, ingredient ->
            Text(
                text = ingredient.name,
                color = fodmapColor(ingredient.fodmapLevel),
                style = MaterialTheme.typography.bodyMedium
            )
            if (index < ingredients.lastIndex) {
                Text(
                    text = ",",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
