package com.intolerance.tracker.domain.analysis

import kotlin.math.floor

object OnsetHistogramBinner {
    const val BIN_COUNT = 26

    fun binIndex(delayHours: Double): Int = when {
        delayHours < 0 -> 0
        delayHours < 12 -> delayHours.toInt().coerceIn(0, 11)
        delayHours < 24 -> (12 + floor((delayHours - 12) / 2.0).toInt()).coerceIn(12, 17)
        delayHours < 72 -> (18 + floor((delayHours - 24) / 6.0).toInt()).coerceIn(18, 25)
        else -> 25
    }

    fun binLabel(index: Int): String {
        val safeIndex = index.coerceIn(0, BIN_COUNT - 1)
        return when {
            safeIndex < 12 -> "${safeIndex}h"
            safeIndex < 18 -> {
                val start = 12 + (safeIndex - 12) * 2
                "${start}–${start + 2}h"
            }
            else -> {
                val start = 24 + (safeIndex - 18) * 6
                "${start}–${start + 6}h"
            }
        }
    }

    fun binLabels(): List<String> = (0 until BIN_COUNT).map(::binLabel)

    fun buildHistogram(delays: List<Double>): List<Int> {
        val histogram = IntArray(BIN_COUNT)
        delays.forEach { delay ->
            histogram[binIndex(delay)]++
        }
        return histogram.toList()
    }
}
