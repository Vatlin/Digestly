package com.intolerance.tracker.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.R
import com.intolerance.tracker.domain.model.GasSeverity
import com.intolerance.tracker.domain.model.GasSeverityLevel
import com.intolerance.tracker.ui.theme.appSemanticColors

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
                text = "Rate how your gas symptoms feel right now — bloating, pressure, and abdominal distension.",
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
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .then(
                if (isSelected) {
                    Modifier.border(1.dp, borderColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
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
