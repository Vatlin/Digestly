package com.intolerance.tracker.ui.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.FodmapBadge
import com.intolerance.tracker.ui.common.InfoCard
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.worstFodmapLevel
import com.intolerance.tracker.ui.theme.Spacing

private val SymptomCardPadding = PaddingValues(
    start = Spacing.l,
    end = Spacing.xs,
    top = Spacing.xs,
    bottom = Spacing.xs
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MealCard(
    item: TimelineItem,
    time: String,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    InfoCard(
        title = null,
        modifier = modifier.clickable(onClick = onEdit),
        contentPadding = PaddingValues(start = Spacing.l, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.m)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = LocalizedLabels.mealType(item.mealType!!),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = time,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    worstFodmapLevel(item.ingredients.map { it.fodmapLevel })?.let { level ->
                        FodmapBadge(
                            level = level,
                            label = stringResource(R.string.meal_fodmap_badge, LocalizedLabels.fodmapLevel(level))
                        )
                    }
                }
                EntryOverflowMenu(
                    editLabel = stringResource(R.string.cd_edit_meal),
                    onEdit = onEdit,
                    onCopy = onCopy,
                    onDelete = onDelete
                )
            }
            Column(
                modifier = Modifier.padding(end = Spacing.m),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                MealIngredientsText(item.ingredients)
                NotePreview(item.notes)
            }
        }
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
    InfoCard(
        title = null,
        modifier = modifier.clickable(onClick = onEdit),
        contentPadding = SymptomCardPadding
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutcomeSubtitle(
                    item = item,
                    gasThreshold = gasThreshold,
                    bristolThreshold = bristolThreshold
                )
                NotePreview(item.notes)
            }
            EntryOverflowMenu(
                editLabel = stringResource(R.string.cd_edit_symptoms),
                onEdit = onEdit,
                onDelete = onDelete
            )
        }
    }
}
