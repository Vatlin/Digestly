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
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        ingredients.forEachIndexed { index, ingredient ->
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                if (ingredient.fodmapLevel == "MODERATE" || ingredient.fodmapLevel == "HIGH") {
                    FodmapBadge(ingredient.fodmapLevel, compact = true, outlined = false)
                }
                Text(
                    text = if (index < ingredients.lastIndex) "${ingredient.name}," else ingredient.name,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
