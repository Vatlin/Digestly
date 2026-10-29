package com.intolerance.tracker.domain.analysis

import kotlin.math.ceil
import kotlin.math.floor

/**
 * Uniform 2-hour bins from 0 to 24 h plus a final "24 h+" bin, so bar width always
 * represents the same amount of time.
 */
object OnsetHistogramBinner {
    const val BIN_COUNT = 13
    const val BIN_HOURS = 2
    private const val LAST_BIN = BIN_COUNT - 1

    fun binIndex(delayHours: Double): Int = when {
        delayHours < 0 -> 0
        else -> floor(delayHours / BIN_HOURS).toInt().coerceIn(0, LAST_BIN)
    }

    fun binLabel(index: Int): String {
        val safeIndex = index.coerceIn(0, LAST_BIN)
        return if (safeIndex < LAST_BIN) {
            val start = safeIndex * BIN_HOURS
            "$start–${start + BIN_HOURS}h"
        } else {
            "${LAST_BIN * BIN_HOURS}h+"
        }
    }

    /** Short axis label: only the start hour, e.g. "4" or "24+". */
    fun binStartLabel(index: Int): String {
        val safeIndex = index.coerceIn(0, LAST_BIN)
        return if (safeIndex < LAST_BIN) (safeIndex * BIN_HOURS).toString() else "${LAST_BIN * BIN_HOURS}+"
    }

    fun binLabels(): List<String> = (0 until BIN_COUNT).map(::binLabel)

    fun binStartLabels(): List<String> = (0 until BIN_COUNT).map(::binStartLabel)

    fun buildHistogram(delays: List<Double>): List<Int> {
        val histogram = IntArray(BIN_COUNT)
        delays.forEach { delay ->
            histogram[binIndex(delay)]++
        }
        return histogram.toList()
    }

    /** Bins overlapping an analysis window, used to highlight it on the chart. */
    fun binRangeForWindow(minHours: Int, maxHours: Int): IntRange {
        val first = binIndex(minHours.toDouble())
        val last = (ceil(maxHours.toDouble() / BIN_HOURS).toInt() - 1).coerceIn(first, LAST_BIN)
        return first..last
    }

    fun peakBinIndex(histogram: List<Int>): Int? {
        val max = histogram.maxOrNull() ?: return null
        if (max <= 0) return null
        return histogram.indexOf(max)
    }
}
