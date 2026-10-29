package com.intolerance.tracker.ui.theme

import androidx.compose.ui.unit.dp

/** Animation durations in milliseconds. Prefer these over raw literals in new UI code. */
object Motion {
    const val SHORT_MS = 150
    const val MEDIUM_MS = 250
    const val LONG_MS = 400
}

/** Elevation tokens. Surfaces mostly rely on tonal `surfaceContainer*` roles instead of shadows. */
object Elevation {
    val none = 0.dp
    val low = 1.dp
    val medium = 3.dp
}
