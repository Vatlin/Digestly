package com.intolerance.tracker.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val LightColorScheme = lightColorScheme(
    primary = LeafGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFEBD6),
    onPrimaryContainer = Color(0xFF0B2E1A),
    secondary = Color(0xFF8A6D3B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF1E4C8),
    onSecondaryContainer = Color(0xFF2E2108),
    tertiary = WarmClay,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBD0),
    onTertiaryContainer = Color(0xFF3B0E03),
    background = Color.White,
    onBackground = Color(0xFF1C1B16),
    surface = Color.White,
    onSurface = Color(0xFF1C1B16),
    surfaceVariant = Color(0xFFE7E4D8),
    onSurfaceVariant = Color(0xFF49473E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF0F0F0),
    surfaceContainerHigh = Color(0xFFEAEAEA),
    surfaceContainerHighest = Color(0xFFE4E4E4),
    outline = Color(0xFF7A776C),
    outlineVariant = Color(0xFFCCC9BC),
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF5C0008)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8FD3A4),
    onPrimary = Color(0xFF003919),
    primaryContainer = Color(0xFF14502C),
    onPrimaryContainer = Color(0xFFCFEBD6),
    secondary = Color(0xFFD8C08E),
    onSecondary = Color(0xFF3B2E0A),
    secondaryContainer = Color(0xFF54441F),
    onSecondaryContainer = Color(0xFFF1E4C8),
    tertiary = Color(0xFFFFB5A0),
    onTertiary = Color(0xFF5A1A08),
    tertiaryContainer = Color(0xFF7B3220),
    onTertiaryContainer = Color(0xFFFFDBD0),
    background = Color.Black,
    onBackground = Color(0xFFE3E3DA),
    surface = Color.Black,
    onSurface = Color(0xFFE3E3DA),
    surfaceVariant = Color(0xFF444840),
    onSurfaceVariant = Color(0xFFC5C7BC),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color.Black,
    surfaceContainer = Color(0xFF1E211C),
    surfaceContainerHigh = Color(0xFF292C26),
    surfaceContainerHighest = Color(0xFF343730),
    outline = Color(0xFF8F9186),
    outlineVariant = Color(0xFF444840),
    error = Color(0xFFEF5350),
    onError = Color.Black,
    errorContainer = Color(0xFF4A1512),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Suppress("SpellCheckingInspection")
@Composable
fun FodmapGuideTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            AppliedThemeState.resolvedDark = darkTheme
            val window = (view.context as Activity).window
            val backgroundArgb = colorScheme.background.toArgb()
            window.setBackgroundDrawable(backgroundArgb.toDrawable())
            window.decorView.setBackgroundColor(backgroundArgb)
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalAppSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
