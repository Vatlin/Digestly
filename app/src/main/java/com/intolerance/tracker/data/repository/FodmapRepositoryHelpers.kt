package com.intolerance.tracker.data.repository

import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.FodmapTolerance

internal fun copyTolerance(
    progress: FodmapProgressEntity,
    subgroup: String,
    tolerance: FodmapTolerance
): FodmapProgressEntity = when (subgroup.uppercase()) {
    "LACTOSE" -> progress.copy(lactoseTolerance = tolerance.name)
    "EXCESS_FRUCTOSE" -> progress.copy(excessFructoseTolerance = tolerance.name)
    "SORBITOL" -> progress.copy(sorbitolTolerance = tolerance.name)
    "MANNITOL" -> progress.copy(mannitolTolerance = tolerance.name)
    "GOS" -> progress.copy(gosTolerance = tolerance.name)
    "FRUCTANS" -> progress.copy(fructansTolerance = tolerance.name)
    else -> progress
}

internal fun educationTitleRes(articleId: String): Int = when (articleId) {
    "first_line_advice" -> R.string.edu_first_line_advice
    "what_are_fodmaps" -> R.string.edu_what_are_fodmaps
    "why_three_steps" -> R.string.edu_why_three_steps
    "substitution_vs_elimination" -> R.string.edu_substitution_vs_elimination
    "portion_size" -> R.string.edu_portion_size
    "when_to_stop" -> R.string.edu_when_to_stop
    else -> R.string.edu_first_line_advice
}
