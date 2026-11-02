package com.intolerance.tracker.ui.diary

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.model.BristolScale
import com.intolerance.tracker.ui.common.FodmapBadge
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.SeverityPill
import com.intolerance.tracker.ui.theme.Spacing

@Composable
internal fun AddEntryMenu(
    expanded: Boolean,
    onToggle: () -> Unit,
    onLogMeal: () -> Unit,
    onLogOutcome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                ExtendedFloatingActionButton(
                    onClick = onLogOutcome,
                    icon = { Icon(Icons.Default.Healing, contentDescription = null) },
                    text = { Text(stringResource(R.string.log_gas_bristol)) },
                    modifier = Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, FloatingActionButtonDefaults.extendedFabShape),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
                )
                ExtendedFloatingActionButton(
                    onClick = onLogMeal,
                    icon = { Icon(Icons.Default.Restaurant, contentDescription = null) },
                    text = { Text(stringResource(R.string.log_meal_with_ingredients)) },
                    modifier = Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, FloatingActionButtonDefaults.extendedFabShape),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
                )
            }
        }
        FloatingActionButton(
            onClick = onToggle,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
        ) {
            Icon(
                if (expanded) Icons.Default.Close else Icons.Default.Add,
                contentDescription = null
            )
        }
        Text(
            text = stringResource(R.string.cd_add_entry),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** The single ⋮ menu on a diary card. [onCopy] is only offered for meals. */
@Composable
internal fun EntryOverflowMenu(
    editLabel: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onCopy: (() -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.cd_more_actions)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(editLabel) },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                onClick = {
                    expanded = false
                    onEdit()
                }
            )
            if (onCopy != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.cd_copy_meal)) },
                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onCopy()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.cd_delete_entry)) },
                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                onClick = {
                    expanded = false
                    onDelete()
                }
            )
        }
    }
}

@Composable
internal fun DaySummaryText(summary: DaySummary, modifier: Modifier = Modifier) {
    if (summary.isEmpty) return
    val parts = buildList {
        if (summary.mealCount > 0) add(stringResource(R.string.diary_summary_meals, summary.mealCount))
        summary.maxGasLevel?.let {
            add(stringResource(R.string.diary_summary_gas, LocalizedLabels.gasLevelLabel(it)))
        }
        val low = summary.minBristolType
        val high = summary.maxBristolType
        if (low != null && high != null) {
            val range = if (low == high) "$low" else "$low–$high"
            add(stringResource(R.string.diary_summary_stool, range))
        }
    }
    Text(
        text = parts.joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}

/** One-line preview of an entry's note; nothing is drawn for blank notes. */
@Composable
internal fun NotePreview(notes: String, modifier: Modifier = Modifier) {
    if (notes.isBlank()) return
    Text(
        text = notes.trim(),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** Gas and stool readings as pills; icon and shape (not only color) mark values above threshold. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OutcomeSubtitle(
    item: TimelineItem,
    gasThreshold: Int,
    bristolThreshold: Int,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        item.outcomeGasLevel?.let { level ->
            SeverityPill(
                text = stringResource(R.string.gas_level, LocalizedLabels.gasLevelLabel(level)),
                isHigh = level >= gasThreshold
            )
        }
        item.outcomeBristolType?.let { type ->
            SeverityPill(
                text = stringResource(R.string.bristol_type, type),
                isHigh = BristolScale.isSymptom(type, bristolThreshold)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MealIngredientsText(ingredients: List<MealIngredientDisplay>) {
    if (ingredients.isEmpty()) {
        Text(
            text = stringResource(R.string.no_ingredients),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        ingredients.forEach { ingredient ->
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                if (ingredient.fodmapLevel == "MODERATE" || ingredient.fodmapLevel == "HIGH") {
                    FodmapBadge(ingredient.fodmapLevel, compact = true, outlined = false)
                }
                Text(
                    text = ingredient.name,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
