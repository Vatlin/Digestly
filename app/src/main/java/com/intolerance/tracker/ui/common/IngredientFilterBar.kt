package com.intolerance.tracker.ui.common

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.theme.appSemanticColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IngredientFilterBar(
    selectedCategory: String?,
    lowFodmapOnly: Boolean,
    onCategorySelected: (String?) -> Unit,
    onLowFodmapOnlyChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.low_fodmap_only), style = MaterialTheme.typography.labelLarge)
            Switch(checked = lowFodmapOnly, onCheckedChange = onLowFodmapOnlyChanged)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppFilterChip(
                selected = selectedCategory == null,
                onClick = { onCategorySelected(null) },
                label = { Text(stringResource(R.string.fodmap_all)) }
            )
            IngredientCategories.all.forEach { category ->
                AppFilterChip(
                    selected = selectedCategory == category.id,
                    onClick = { onCategorySelected(category.id) },
                    label = {
                        val plainLabel = IngredientCategories.labelFor(category.id)
                        // The emoji is decoration: screen readers announce the plain category name only.
                        Text(
                            text = "${category.emoji} $plainLabel",
                            modifier = Modifier.semantics { contentDescription = plainLabel }
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun fodmapColor(level: String) = when (level) {
    "LOW" -> appSemanticColors().success
    "MODERATE" -> appSemanticColors().warning
    "HIGH" -> appSemanticColors().danger
    else -> appSemanticColors().neutral
}

@Composable
fun FodmapLevelDot(level: String, modifier: Modifier = Modifier, decorative: Boolean = false) {
    FodmapBadge(level = level, modifier = modifier, compact = true, decorative = decorative)
}
