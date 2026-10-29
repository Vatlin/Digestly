package com.intolerance.tracker.ui.organizer

import com.intolerance.tracker.ui.common.AppFilterChip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.model.ListClassificationAsset
import com.intolerance.tracker.ui.common.ExpandToggleButton
import com.intolerance.tracker.ui.common.FodmapLevelDot
import com.intolerance.tracker.ui.common.IngredientCategories
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.common.fodmapColor
import com.intolerance.tracker.ui.theme.appSemanticColors

@Composable
internal fun LevelSection(ingredient: IngredientEntity, disagree: Boolean) {
    val semanticColors = appSemanticColors()
    val (container, onContainer) = when (ingredient.fodmapLevel) {
        "LOW" -> semanticColors.successContainer to semanticColors.onSuccessContainer
        "MODERATE" -> semanticColors.warningContainer to semanticColors.onWarningContainer
        "HIGH" -> semanticColors.dangerContainer to semanticColors.onDangerContainer
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(IngredientCategories.emojiFor(ingredient.category))
            Text(
                stringResource(
                    R.string.category_prefix,
                    IngredientCategories.labelFor(ingredient.category)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(color = container, shape = MaterialTheme.shapes.large) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FodmapLevelDot(ingredient.fodmapLevel, decorative = true)
                Text(
                    stringResource(
                        R.string.fodmap_level_value,
                        LocalizedLabels.fodmapLevel(ingredient.fodmapLevel)
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = onContainer
                )
            }
        }
        if (ingredient.servingNote.isNotBlank()) {
            val portions = remember(ingredient.servingNote) { parseServingPortions(ingredient.servingNote) }
            if (portions != null) {
                PortionsList(portions)
            } else {
                Text(
                    stringResource(R.string.serving_prefix, ingredient.servingNote),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        if (disagree) {
            Text(
                stringResource(R.string.ingredient_sources_disagree_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PortionsList(portions: List<ServingPortion>) {
    val isFrench = LocalConfiguration.current.locales[0].language == "fr"
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(R.string.serving_portions_title),
            style = MaterialTheme.typography.titleSmall
        )
        portions.forEach { portion ->
            val detail = listOfNotNull(
                portion.level?.let { LocalizedLabels.fodmapLevel(it) },
                portion.groups.takeIf { it.isNotEmpty() }
                    ?.map { LocalizedLabels.fodmapSubgroup(it) }
                    ?.joinToString(", ")
            ).joinToString(" · ")
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                portion.level?.let { FodmapLevelDot(it, decorative = true) }
                Column {
                    Text(
                        if (isFrench) localizeAmountFr(portion.amount) else portion.amount,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (detail.isNotEmpty()) {
                        Text(
                            detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = portion.level?.let { fodmapColor(it) }
                                ?: MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoleculesSection(molecules: List<String>) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(R.string.ingredient_molecules_title),
            style = MaterialTheme.typography.titleSmall
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            molecules.forEach { group ->
                if (LocalizedLabels.fodmapSubgroupHint(group) != null) {
                    AppFilterChip(
                        selected = selected == group,
                        onClick = { selected = if (selected == group) null else group },
                        label = { Text(LocalizedLabels.fodmapSubgroup(group)) }
                    )
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            LocalizedLabels.fodmapSubgroup(group),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        selected?.let { group ->
            LocalizedLabels.fodmapSubgroupHint(group)?.let { hint ->
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

