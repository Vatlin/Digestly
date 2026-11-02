package com.intolerance.tracker.ui.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.FodmapBadge
import com.intolerance.tracker.ui.common.ListRowCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.worstFodmapLevel
import com.intolerance.tracker.ui.theme.Spacing

@Composable
private fun EntryTrailing(time: String, menu: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        Text(
            text = time,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = Spacing.xs)
        )
        menu()
    }
}

@Composable
internal fun MealCard(
    item: TimelineItem,
    time: String,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    ListRowCard(
        title = item.mealType?.let { LocalizedLabels.mealType(it) }.orEmpty(),
        modifier = modifier,
        onClick = onEdit,
        leading = {
            Icon(Icons.Default.Restaurant, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        leadingGap = Spacing.xs,
        titleExtra = {
            worstFodmapLevel(item.ingredients.map { it.fodmapLevel })?.let { level ->
                FodmapBadge(
                    level = level,
                    label = stringResource(R.string.meal_fodmap_badge, LocalizedLabels.fodmapLevel(level)),
                    compact = true,
                    outlined = false
                )
            }
        },
        trailing = {
            EntryTrailing(time) {
                EntryOverflowMenu(
                    editLabel = stringResource(R.string.cd_edit_meal),
                    onEdit = onEdit,
                    onCopy = onCopy,
                    onDelete = onDelete
                )
            }
        }
    ) {
        MealIngredientsText(item.ingredients)
        NotePreview(item.notes)
    }
}

@Composable
internal fun OutcomeCard(
    item: TimelineItem,
    time: String,
    gasThreshold: Int,
    bristolThreshold: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    ListRowCard(
        title = stringResource(R.string.symptoms),
        modifier = modifier,
        onClick = onEdit,
        leading = {
            Icon(Icons.Default.Healing, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
        },
        trailing = {
            EntryTrailing(time) {
                EntryOverflowMenu(
                    editLabel = stringResource(R.string.cd_edit_symptoms),
                    onEdit = onEdit,
                    onDelete = onDelete
                )
            }
        }
    ) {
        OutcomeSubtitle(item = item, gasThreshold = gasThreshold, bristolThreshold = bristolThreshold)
        NotePreview(item.notes)
    }
}
