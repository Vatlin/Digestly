package com.intolerance.tracker.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val FluorescentYellow = Color(0xFFD2FF28)
val AcidGreen = Color(0xFF9BF019)
val ToxicGreen = Color(0xFF4BD200)
val LaurelGreen = Color(0xFF008200)
val ForestGreen = Color(0xFF004119)

/** "Fresh Calm" palette: leaf green anchor with a warm clay accent. */
val LeafGreen = Color(0xFF2E7D4F)
val WarmClay = Color(0xFFB4543A)

@Immutable
data class AppSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val neutral: Color,
    val accentStrong: Color,
    val accentSoft: Color,
    val gasAccent: Color,
    val gasAccentLight: Color,
    val gasAccentDeep: Color,
    val gasAccentPale: Color,
    val stoolAccent: Color,
    val stoolAccentLight: Color,
    val stoolAccentDeep: Color,
    val stoolAccentPale: Color
)

val LightSemanticColors = AppSemanticColors(
    success = Color(0xFF187050),
    onSuccess = Color.White,
    successContainer = Color(0xFFD5EFE3),
    onSuccessContainer = Color(0xFF07301F),
    warning = Color(0xFF9A5800),
    onWarning = Color.White,
    warningContainer = Color(0xFFFFEFD2),
    onWarningContainer = Color(0xFF4A2C00),
    danger = Color(0xFFC0392B),
    onDanger = Color.White,
    dangerContainer = Color(0xFFFFDAD4),
    onDangerContainer = Color(0xFF5C0008),
    neutral = Color(0xFF5C6359),
    accentStrong = LeafGreen,
    accentSoft = Color(0xFFE3F0E4),
    gasAccent = WarmClay,
    gasAccentLight = Color(0xFFE8A898),
    gasAccentDeep = Color(0xFF8F3A25),
    gasAccentPale = Color(0xFFFBE9E3),
    stoolAccent = Color(0xFF7D6232),
    stoolAccentLight = Color(0xFFC4A464),
    stoolAccentDeep = Color(0xFF5C4515),
    stoolAccentPale = Color(0xFFF3EAD6)
)

val DarkSemanticColors = AppSemanticColors(
    success = Color(0xFF6FCF9B),
    onSuccess = Color(0xFF003920),
    successContainer = Color(0xFF12402B),
    onSuccessContainer = Color(0xFFBDF0D4),
    warning = Color(0xFFFFB74D),
    onWarning = Color(0xFF3D2A00),
    warningContainer = Color(0xFF3D2E10),
    onWarningContainer = Color(0xFFFFE0B2),
    danger = Color(0xFFEF5350),
    onDanger = Color(0xFF3E0004),
    dangerContainer = Color(0xFF4A1512),
    onDangerContainer = Color(0xFFFFDAD6),
    neutral = Color(0xFF9EA69B),
    accentStrong = Color(0xFF8FD3A4),
    accentSoft = Color(0xFF1B2A1F),
    gasAccent = Color(0xFFFFB5A0),
    gasAccentLight = Color(0xFF7B3220),
    gasAccentDeep = Color(0xFFFFB5A0),
    gasAccentPale = Color(0xFF2A1C17),
    stoolAccent = Color(0xFFE0C58A),
    stoolAccentLight = Color(0xFF8A6D3B),
    stoolAccentDeep = Color(0xFFF1E4C8),
    stoolAccentPale = Color(0xFF26211A)
)

val LocalAppSemanticColors = staticCompositionLocalOf { LightSemanticColors }

@Composable
fun appSemanticColors(): AppSemanticColors = LocalAppSemanticColors.current

val GreenConfidence: Color get() = LeafGreen
val RedSuspect: Color get() = Color(0xFFC0392B)
