package com.intolerance.tracker.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.model.GasSeverity
import com.intolerance.tracker.domain.model.GasSeverityLevel
import com.intolerance.tracker.ui.theme.Spacing
import com.intolerance.tracker.ui.theme.appSemanticColors
import kotlin.math.roundToInt

const val GAS_SLIDER_STEPS = GasSeverity.MAX - GasSeverity.MIN - 1

fun snapGasSliderValue(value: Float): Int =
    value.roundToInt().coerceIn(GasSeverity.MIN, GasSeverity.MAX)

@Composable
fun GasSelectedPreview(
    selectedLevel: Int,
    modifier: Modifier = Modifier
) {
    val semantic = appSemanticColors()
    val level = GasSeverity.info(selectedLevel).level
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(semantic.gasAccentPale)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GasLevelIcon(level = level, modifier = Modifier.size(48.dp), tint = semantic.gasAccentDeep)
        Column {
            Text(
                text = LocalizedLabels.gasLevelLabel(level),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = semantic.gasAccentDeep
            )
            Text(
                text = LocalizedLabels.gasLevelHint(level),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun GasSeveritySlider(
    selectedLevel: Int,
    onLevelSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Column(modifier = modifier.fillMaxWidth()) {
        GasSelectedPreview(selectedLevel = selectedLevel, modifier = Modifier.padding(top = Spacing.s))
        Slider(
            value = selectedLevel.toFloat(),
            onValueChange = { raw ->
                val snapped = snapGasSliderValue(raw)
                if (snapped != selectedLevel) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onLevelSelected(snapped)
                }
            },
            valueRange = GasSeverity.MIN.toFloat()..GasSeverity.MAX.toFloat(),
            steps = GAS_SLIDER_STEPS,
            colors = greenSliderColors()
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xs),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            GasSeverity.LEVELS.forEach { level ->
                GasLevelIcon(
                    level = level.level,
                    modifier = Modifier.size(28.dp),
                    tint = if (level.level == selectedLevel) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    }
                )
            }
        }
    }
}

@Composable
fun GasSeveritySelector(
    selectedLevel: Int,
    onLevelSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showIntro: Boolean = true,
    title: String? = null
) {
    val semantic = appSemanticColors()
    val displayTitle = title ?: stringResource(R.string.gas_severity_title)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, semantic.gasAccentLight.copy(alpha = 0.5f), MaterialTheme.shapes.medium)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = displayTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = semantic.gasAccentDeep,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        if (showIntro) {
            Text(
                text = stringResource(R.string.gas_severity_intro),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        GasSeverity.LEVELS.forEach { level ->
            GasSeverityRow(
                level = level,
                isSelected = selectedLevel == level.level,
                onClick = { onLevelSelected(level.level) }
            )
        }
    }
}

@Composable
private fun GasSeverityRow(
    level: GasSeverityLevel,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val semantic = appSemanticColors()
    val background = if (isSelected) semantic.gasAccentPale else Color.Transparent
    val borderColor = if (isSelected) semantic.gasAccent else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.minTouchTarget)
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .then(
                if (isSelected) {
                    Modifier.border(1.dp, borderColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            )
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "${level.level}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) semantic.gasAccentDeep else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = LocalizedLabels.gasLevelLabel(level.level),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) semantic.gasAccentDeep else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = LocalizedLabels.gasLevelHint(level.level),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
