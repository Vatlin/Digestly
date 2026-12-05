package com.intolerance.tracker.ui.common

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.ui.theme.Spacing
import com.intolerance.tracker.ui.theme.appSemanticColors

/** Outlined badge: [accent] colors the border, icon and label; the fill stays transparent. */
private data class FodmapBadgeStyle(
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun fodmapBadgeStyle(level: String): FodmapBadgeStyle? {
    val semantic = appSemanticColors()
    return when (level) {
        "LOW" -> FodmapBadgeStyle(Icons.Default.CheckCircle, semantic.success)
        "MODERATE" -> FodmapBadgeStyle(Icons.Default.Warning, semantic.warning)
        "HIGH" -> FodmapBadgeStyle(Icons.Default.Cancel, semantic.danger)
        else -> null
    }
}

/**
 * FODMAP rating shown as icon + container, never color alone. [compact] shows the icon only
 * (the level is still announced); the full form adds the text label, or [label] when given.
 * Set [decorative] when the level is already spoken by neighbouring text.
 * Nothing is drawn for an unrated level such as "UNKNOWN".
 */
@Composable
fun FodmapBadge(
    level: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    decorative: Boolean = false,
    label: String? = null,
    outlined: Boolean = true
) {
    val style = fodmapBadgeStyle(level) ?: return
    val text = label ?: LocalizedLabels.fodmapLevel(level)
    val semanticsModifier = if (decorative) {
        modifier.clearAndSetSemantics {}
    } else {
        modifier.semantics(mergeDescendants = true) { contentDescription = text }
    }
    Row(
        modifier = semanticsModifier
            .then(if (outlined) Modifier.border(1.dp, style.accent, CircleShape) else Modifier)
            .padding(
                horizontal = if (compact) Spacing.xs else Spacing.s,
                vertical = Spacing.xs
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        Icon(
            imageVector = style.icon,
            contentDescription = null,
            tint = style.accent,
            modifier = Modifier.size(16.dp)
        )
        if (!compact) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = style.accent
            )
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
