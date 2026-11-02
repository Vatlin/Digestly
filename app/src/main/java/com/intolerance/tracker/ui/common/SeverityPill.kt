package com.intolerance.tracker.ui.common

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.ui.theme.Spacing
import com.intolerance.tracker.ui.theme.appSemanticColors

/**
 * Symptom reading (gas level, stool type) as text in a tinted pill. [isHigh] marks a reading at
 * or above the user's threshold: danger tint, otherwise success tint. The text carries the value,
 * so the meaning does not rely on color alone.
 */
@Composable
fun SeverityPill(
    text: String,
    isHigh: Boolean,
    modifier: Modifier = Modifier
) {
    val semantic = appSemanticColors()
    val content = if (isHigh) semantic.danger else semantic.success
    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .border(1.dp, content, CircleShape)
            .padding(horizontal = Spacing.s, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = content
        )
    }
}
