package com.intolerance.tracker.ui.common

import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.intolerance.tracker.ui.navigation.TopLevelRoute

@Composable
fun AppBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    /** Puts a filled pill behind the selected icon, to point it out. */
    emphasizeSelected: Boolean = false
) {
    val colorScheme = MaterialTheme.colorScheme
    NavigationBar(
        containerColor = colorScheme.surface,
        contentColor = colorScheme.onSurfaceVariant
    ) {
        listOf(
            TopLevelRoute.Diary,
            TopLevelRoute.Analysis,
            TopLevelRoute.Ingredients,
            TopLevelRoute.Fodmap,
            TopLevelRoute.More
        ).forEach { item ->
            val label = LocalizedLabels.tabLabel(item.route)
            val selected = currentRoute == item.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(item.route) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = label,
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = {
                    // Five tabs leave little width on narrow screens: shrink the text rather than wrap it.
                    Text(
                        text = label,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 8.sp,
                            maxFontSize = MaterialTheme.typography.labelMedium.fontSize
                        )
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = if (emphasizeSelected) colorScheme.onPrimaryContainer else colorScheme.primary,
                    selectedTextColor = colorScheme.primary,
                    indicatorColor = if (emphasizeSelected) colorScheme.primaryContainer else Color.Transparent,
                    unselectedIconColor = colorScheme.onSurfaceVariant,
                    unselectedTextColor = colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
