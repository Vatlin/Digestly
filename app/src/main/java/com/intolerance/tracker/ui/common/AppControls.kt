package com.intolerance.tracker.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.ui.theme.LeafGreen

private val ActiveBorderWidth = 1.5.dp

/**
 * Filled save action for the log screens: medium green with white text in both light and dark
 * mode, so the color does not follow the theme.
 */
@Composable
fun AppSaveButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = LeafGreen, contentColor = Color.White)
    ) {
        Text(text)
    }
}

/**
 * The app's standard button: outlined and transparent, tinted by [accent] (primary by default)
 * rather than filled, which keeps screens light.
 */
@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable RowScope.() -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
        border = BorderStroke(
            width = ActiveBorderWidth,
            color = if (enabled) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        content = content
    )
}

/**
 * Filter chip that is outlined instead of filled: selected chips get a stronger border and label
 * in [accent] (the selection or status color); unselected chips keep a quiet neutral outline.
 */
@Composable
fun AppFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Transparent,
            selectedContainerColor = Color.Transparent,
            selectedLabelColor = accent,
            selectedLeadingIconColor = accent,
            selectedTrailingIconColor = accent
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = accent,
            selectedBorderWidth = ActiveBorderWidth
        )
    )
}
