package com.intolerance.tracker.domain.model

data class GasSeverityLevel(
    val level: Int,
    val label: String,
    val hint: String
)

object GasSeverity {
    const val MIN = 1
    const val MAX = 3
    const val DEFAULT_LEVEL = 2
    const val DEFAULT_THRESHOLD = 2

    val LEVELS = listOf(
        GasSeverityLevel(
            level = 1,
            label = "Minimum",
            hint = "Normal day-to-day gas. Little or no bloating, pressure, or visible distension."
        ),
        GasSeverityLevel(
            level = 2,
            label = "Average",
            hint = "Noticeable bloating or fullness. Some pressure or distension, but manageable."
        ),
        GasSeverityLevel(
            level = 3,
            label = "Excessive",
            hint = "Strong bloating, cramping, or visible swelling. Seek medical advice if persistent or with severe pain, weight loss, or blood in stool."
        )
    )

    fun info(level: Int): GasSeverityLevel =
        LEVELS.firstOrNull { it.level == level.coerceIn(MIN, MAX) } ?: LEVELS[1]

    fun label(level: Int): String = info(level).label

    fun migrateFromLegacy10(value: Int): Int = when {
        value <= 3 -> 1
        value <= 7 -> 2
        else -> 3
    }

    fun thresholdLabel(threshold: Int): String =
        "At or above ${label(threshold.coerceIn(MIN, MAX))}"
}
