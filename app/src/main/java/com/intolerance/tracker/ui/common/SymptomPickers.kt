package com.intolerance.tracker.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.model.GasSeverity
import com.intolerance.tracker.ui.theme.Spacing
import com.intolerance.tracker.ui.theme.appSemanticColors

@Composable
private fun PickerTile(
    selected: Boolean,
    accent: Color,
    pale: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = modifier
            .heightIn(min = Spacing.minTouchTarget)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        shape = MaterialTheme.shapes.medium,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        content()
    }
}

/** Three side-by-side gas tiles (dots + label) with the hint for the chosen level underneath. */
@Composable
fun GasPicker(
    selectedLevel: Int,
    onLevelSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = appSemanticColors()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            text = stringResource(R.string.gas_severity_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            GasSeverity.LEVELS.forEach { level ->
                val selected = selectedLevel == level.level
                PickerTile(
                    selected = selected,
                    accent = semantic.gasAccent,
                    pale = semantic.gasAccentPale,
                    onClick = { onLevelSelected(level.level) },
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.s),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                    ) {
                        Text(
                            text = "●".repeat(level.level),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) semantic.gasAccentDeep else MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = LocalizedLabels.gasLevelLabel(level.level),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
        Text(
            text = LocalizedLabels.gasLevelHint(selectedLevel),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val BRISTOL_GROUPS = listOf(
    R.string.bristol_group_hard to listOf(1, 2),
    R.string.bristol_group_normal to listOf(3, 4, 5),
    R.string.bristol_group_loose to listOf(6, 7)
)

/** Seven Bristol types in three labelled groups, with a preview card for the chosen type. */
@Composable
fun BristolPicker(
    selectedType: Int,
    onTypeSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = appSemanticColors()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            text = stringResource(R.string.bristol_scale_label),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { heading() }
        )
        BRISTOL_GROUPS.forEach { (groupLabel, types) ->
            Text(
                text = stringResource(groupLabel),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                types.forEach { type ->
                    val selected = selectedType == type
                    PickerTile(
                        selected = selected,
                        accent = semantic.stoolAccent,
                        pale = semantic.stoolAccentPale,
                        onClick = { onTypeSelected(type) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = Spacing.s),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            BristolTypeIcon(
                                type = type,
                                modifier = Modifier.size(36.dp),
                                tint = if (selected) semantic.stoolAccentDeep else semantic.stoolAccent
                            )
                            Text(
                                text = "$type",
                                // The icon above already announces "Bristol type N".
                                modifier = Modifier.clearAndSetSemantics { },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
        BristolSelectedPreview(selectedType = selectedType)
    }
}
