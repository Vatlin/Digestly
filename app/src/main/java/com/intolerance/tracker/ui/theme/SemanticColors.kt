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
    success = LaurelGreen,
    onSuccess = Color.White,
    successContainer = Color(0xFFEEF5E8),
    onSuccessContainer = ForestGreen,
    warning = Color(0xFFC98A00),
    onWarning = Color.White,
    warningContainer = Color(0xFFFFF3D6),
    onWarningContainer = Color(0xFF5C4200),
    danger = Color(0xFFC62828),
    onDanger = Color.White,
    dangerContainer = Color(0xFFFFDAD6),
    onDangerContainer = Color(0xFF5C0008),
    neutral = Color(0xFF5C6B5E),
    accentStrong = FluorescentYellow,
    accentSoft = Color(0xFFF5F5F5),
    gasAccent = ToxicGreen,
    gasAccentLight = Color(0xFFB8F57A),
    gasAccentDeep = LaurelGreen,
    gasAccentPale = Color(0xFFF5F5F5),
    stoolAccent = ForestGreen,
    stoolAccentLight = Color(0xFF4A9E5C),
    stoolAccentDeep = Color(0xFF003014),
    stoolAccentPale = Color(0xFFF0F0F0)
)

val DarkSemanticColors = AppSemanticColors(
    success = ToxicGreen,
    onSuccess = Color.Black,
    successContainer = Color(0xFF1E1E1E),
    onSuccessContainer = AcidGreen,
    warning = Color(0xFFFFB74D),
    onWarning = Color(0xFF3D2A00),
    warningContainer = Color(0xFF3D2E10),
    onWarningContainer = Color(0xFFFFE0B2),
    danger = Color(0xFFEF5350),
    onDanger = Color(0xFF3E0004),
    dangerContainer = Color(0xFF4A1512),
    onDangerContainer = Color(0xFFFFDAD6),
    neutral = Color(0xFF9EAE9F),
    accentStrong = AcidGreen,
    accentSoft = Color(0xFF1A1A1A),
    gasAccent = AcidGreen,
    gasAccentLight = Color(0xFF3D6620),
    gasAccentDeep = ToxicGreen,
    gasAccentPale = Color(0xFF1A1A1A),
    stoolAccent = AcidGreen,
    stoolAccentLight = LaurelGreen,
    stoolAccentDeep = FluorescentYellow,
    stoolAccentPale = Color(0xFF1E1E1E)
)

val LocalAppSemanticColors = staticCompositionLocalOf { LightSemanticColors }

@Composable
fun appSemanticColors(): AppSemanticColors = LocalAppSemanticColors.current

val GreenConfidence: Color get() = LaurelGreen
val RedSuspect: Color get() = Color(0xFFC62828)
