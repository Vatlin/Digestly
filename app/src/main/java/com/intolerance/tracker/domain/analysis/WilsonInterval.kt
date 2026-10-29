package com.intolerance.tracker.domain.analysis

import kotlin.math.sqrt

/**
 * Wilson score interval for a proportion (95%). Preferred over the plain ratio for the small
 * samples a personal food diary produces: 1 of 1 gives a wide interval, not "100%".
 */
object WilsonInterval {
    private const val Z = 1.96

    fun bounds(successes: Int, total: Int): Pair<Double, Double> {
        if (total <= 0) return 0.0 to 1.0
        val n = total.toDouble()
        val p = successes.coerceIn(0, total) / n
        val z2 = Z * Z
        val denominator = 1 + z2 / n
        val center = (p + z2 / (2 * n)) / denominator
        val margin = Z * sqrt(p * (1 - p) / n + z2 / (4 * n * n)) / denominator
        return (center - margin).coerceAtLeast(0.0) to (center + margin).coerceAtMost(1.0)
    }
}
