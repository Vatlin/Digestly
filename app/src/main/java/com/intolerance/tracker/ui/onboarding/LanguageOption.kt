package com.intolerance.tracker.ui.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * One language as a large radio card. Languages get a code badge, not a flag: a flag stands for a
 * country, and French or English are not tied to one.
 */
@Composable
internal fun LanguageOption(
    nativeName: String,
    localizedName: String,
    code: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (selected) colors.secondaryContainer else colors.surfaceContainerLow, label = "optionContainer"
    )
    val border by animateColorAsState(
        if (selected) colors.primary else colors.outlineVariant, label = "optionBorder"
    )
    val corner by animateDpAsState(if (selected) 28.dp else 20.dp, label = "optionCorner")

    Surface(
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        shape = RoundedCornerShape(corner),
        color = container,
        border = BorderStroke(if (selected) 2.dp else 1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = if (selected) colors.primary else colors.surfaceContainerHighest,
                contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(code, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(nativeName, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                // Hidden when it would repeat the native name (e.g. "English" while previewing English).
                if (localizedName != nativeName) {
                    Text(localizedName, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
            AnimatedVisibility(visible = selected, enter = scaleIn(), exit = scaleOut()) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.primary)
            }
        }
    }
}
