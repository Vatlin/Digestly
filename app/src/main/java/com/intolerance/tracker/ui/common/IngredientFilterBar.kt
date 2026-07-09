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
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.theme.appSemanticColors

@Composable
fun LowFodmapSwitchRow(
    lowFodmapOnly: Boolean,
    onLowFodmapOnlyChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(R.string.low_fodmap_only), style = MaterialTheme.typography.labelMedium)
        Switch(checked = lowFodmapOnly, onCheckedChange = onLowFodmapOnlyChanged)
    }
}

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
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onCategorySelected(null) },
                label = { Text(stringResource(R.string.fodmap_all)) }
            )
            IngredientCategories.all.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category.id,
                    onClick = { onCategorySelected(category.id) },
                    label = { Text("${category.emoji} ${IngredientCategories.labelFor(category.id)}") }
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
fun FodmapLevelDot(level: String, modifier: Modifier = Modifier) {
    Text(
        text = "●",
        color = fodmapColor(level),
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall
    )
}
