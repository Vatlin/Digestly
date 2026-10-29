package com.intolerance.tracker.ui.common

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.intolerance.tracker.ui.theme.FodmapGuideTheme
import com.intolerance.tracker.ui.theme.Spacing

@Composable
private fun DesignSystemSample() {
    Surface {
        Column(
            modifier = Modifier.padding(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                FodmapBadge("LOW")
                FodmapBadge("MODERATE")
                FodmapBadge("HIGH")
                FodmapBadge("UNKNOWN")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                FodmapBadge("LOW", compact = true)
                FodmapBadge("MODERATE", compact = true)
                FodmapBadge("HIGH", compact = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                SeverityPill(text = "Gas: Minimum", isHigh = false)
                SeverityPill(text = "Gas: Excessive", isHigh = true)
            }
            EmptyState(
                icon = Icons.Default.Restaurant,
                title = "No entries yet",
                body = "Tap the + button at the bottom right to log meals or symptoms.",
                actionLabel = "Log your first entry",
                onAction = {}
            )
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Composable
private fun PreviewLight() = FodmapGuideTheme(darkTheme = false) { DesignSystemSample() }

@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreviewDark() = FodmapGuideTheme(darkTheme = true) { DesignSystemSample() }

@Preview(name = "French", showBackground = true, locale = "fr")
@Composable
private fun PreviewFrench() = FodmapGuideTheme(darkTheme = false) { DesignSystemSample() }

@Preview(name = "Font 200%", showBackground = true, fontScale = 2f)
@Composable
private fun PreviewLargeFont() = FodmapGuideTheme(darkTheme = false) { DesignSystemSample() }
