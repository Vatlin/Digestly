package com.intolerance.tracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** One color mapping shared by the hand-built bars and the Vico charts. */
@Immutable
data class ChartColors(
    val symptom: Color,
    val clear: Color,
    val neutral: Color
)

@Composable
fun chartColors(): ChartColors = ChartColors(
    symptom = appSemanticColors().gasAccent,
    clear = MaterialTheme.colorScheme.primary,
    neutral = MaterialTheme.colorScheme.outline
)
