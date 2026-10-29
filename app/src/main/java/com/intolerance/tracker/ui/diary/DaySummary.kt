package com.intolerance.tracker.ui.diary

/** One-line digest of a diary day: how many meals and the range of symptom readings. */
data class DaySummary(
    val mealCount: Int,
    val maxGasLevel: Int?,
    val minBristolType: Int?,
    val maxBristolType: Int?
) {
    val isEmpty: Boolean
        get() = mealCount == 0 && maxGasLevel == null && minBristolType == null
}

fun daySummary(items: List<TimelineItem>): DaySummary {
    val bristol = items.mapNotNull { it.outcomeBristolType }
    return DaySummary(
        mealCount = items.count { it.isMeal },
        maxGasLevel = items.mapNotNull { it.outcomeGasLevel }.maxOrNull(),
        minBristolType = bristol.minOrNull(),
        maxBristolType = bristol.maxOrNull()
    )
}
