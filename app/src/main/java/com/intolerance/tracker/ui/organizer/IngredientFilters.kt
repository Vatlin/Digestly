package com.intolerance.tracker.ui.organizer

import com.intolerance.tracker.ui.common.AppFilterChip

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Info
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.ui.common.FodmapLevelDot
import com.intolerance.tracker.ui.common.IngredientCategories
import com.intolerance.tracker.ui.common.fodmapColor
import com.intolerance.tracker.ui.common.LocalizedLabels
import com.intolerance.tracker.ui.theme.Spacing

/** One scrolling line: category picker, FODMAP level chips and the add-custom shortcut. */
@Composable
internal fun IngredientFilterRow(
    category: String?,
    level: String?,
    onCategorySelected: (String?) -> Unit,
    onLevelSelected: (String?) -> Unit,
    onAddCustom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSheet by remember { mutableStateOf(false) }
    if (showSheet) {
        CategorySheet(
            selected = category,
            onSelect = {
                onCategorySelected(it)
                showSheet = false
            },
            onDismiss = { showSheet = false }
        )
    }
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppFilterChip(
            selected = category != null,
            onClick = { showSheet = true },
            label = {
                Text(
                    if (category == null) {
                        stringResource(R.string.category_filter_all)
                    } else {
                        "${IngredientCategories.emojiFor(category)} ${IngredientCategories.labelFor(category)}"
                    }
                )
            },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) }
        )
        listOf(null, "LOW", "MODERATE", "HIGH").forEach { option ->
            AppFilterChip(
                selected = level == option,
                onClick = { onLevelSelected(option) },
                accent = if (option == null) MaterialTheme.colorScheme.primary else fodmapColor(option),
                label = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (option != null) FodmapLevelDot(option, decorative = true)
                        Text(LocalizedLabels.fodmapLevel(option))
                    }
                }
            )
        }
        AssistChip(
            onClick = onAddCustom,
            label = { Text(stringResource(R.string.add_custom_ingredient)) },
            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategorySheet(
    selected: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Column(modifier = Modifier.padding(bottom = Spacing.xl)) {
            Text(
                text = stringResource(R.string.category_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(horizontal = Spacing.l, vertical = Spacing.s)
                    .semantics { heading() }
            )
            CategoryOption(
                label = stringResource(R.string.category_filter_all),
                selected = selected == null,
                onClick = { onSelect(null) }
            )
            IngredientCategories.all.forEach { info ->
                CategoryOption(
                    label = "${info.emoji} ${IngredientCategories.labelFor(info.id)}",
                    selected = selected == info.id,
                    onClick = { onSelect(info.id) }
                )
            }
        }
    }
}

@Composable
private fun CategoryOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.minTouchTarget)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
internal fun SourcesDifferTag() {
    Row(
        modifier = Modifier
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .padding(horizontal = Spacing.s, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = stringResource(R.string.sources_differ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
