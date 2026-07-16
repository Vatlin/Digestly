package com.intolerance.tracker.domain.analysis

import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

internal class CorrelationTrendEngine {

    fun computeWeeklyIntensityTrend(
        outcomes: List<OutcomeEventEntity>,
        outcomeType: OutcomeAnalysisType,
        windowStart: Long,
        windowEnd: Long
    ): List<TrendPoint> {
        val weekMs = TimeUnit.DAYS.toMillis(7)
        val alignedStart = alignToWeekStart(windowStart)
        val weekCount = weeksForAutoRange(windowStart, windowEnd)
        return (0 until weekCount).map { weekIndex ->
            val binStart = alignedStart + weekIndex * weekMs
            val binEnd = binStart + weekMs - 1
            val inBin = outcomes.filter { it.occurredAt in binStart..binEnd }
            val values = inBin.mapNotNull { outcome -> intensityValue(outcome, outcomeType) }
            val avg = if (values.isEmpty()) 0.0 else values.average()
            val labelTimestamp = inBin
                .filter { intensityValue(it, outcomeType) != null }
                .minByOrNull { it.occurredAt }
                ?.occurredAt
                ?: binStart
            TrendPoint(
                label = formatDayLabel(labelTimestamp),
                value = (avg * 10).roundToInt() / 10.0
            )
        }
    }

    fun computeDailyIntensityTrend(
        outcomes: List<OutcomeEventEntity>,
        outcomeType: OutcomeAnalysisType,
        windowStart: Long,
        windowEnd: Long
    ): List<TrendPoint> {
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val alignedStart = alignToDayStart(windowStart)
        val dayCount = daysForAutoRange(windowStart, windowEnd)
        return (0 until dayCount).map { dayIndex ->
            val binStart = alignedStart + dayIndex * dayMs
            val binEnd = binStart + dayMs - 1
            val inBin = outcomes.filter { it.occurredAt in binStart..binEnd }
            val values = inBin.mapNotNull { outcome -> intensityValue(outcome, outcomeType) }
            val avg = if (values.isEmpty()) 0.0 else values.average()
            TrendPoint(
                label = formatDayLabel(binStart),
                value = (avg * 10).roundToInt() / 10.0
            )
        }
    }

    fun weeksForAutoRange(windowStart: Long, windowEnd: Long): Int {
        val weekMs = TimeUnit.DAYS.toMillis(7)
        val span = (windowEnd - windowStart).coerceAtLeast(0L)
        val rawWeeks = if (span == 0L) {
            MIN_AUTO_WEEKS
        } else {
            (span / weekMs).toInt() + 1
        }
        return rawWeeks.coerceAtLeast(MIN_AUTO_WEEKS)
    }

    fun daysForAutoRange(windowStart: Long, windowEnd: Long): Int {
        val dayMs = TimeUnit.DAYS.toMillis(1)
        val span = (windowEnd - windowStart).coerceAtLeast(0L)
        val rawDays = if (span == 0L) {
            MIN_AUTO_DAYS
        } else {
            (span / dayMs).toInt() + 1
        }
        return rawDays.coerceAtLeast(MIN_AUTO_DAYS)
    }

    private fun intensityValue(
        outcome: OutcomeEventEntity,
        outcomeType: OutcomeAnalysisType
    ): Double? = when (outcomeType) {
        OutcomeAnalysisType.GAS -> outcome.gasLevel?.toDouble()
        OutcomeAnalysisType.BRISTOL -> outcome.bristolType?.toDouble()
    }

    private fun alignToDayStart(timestamp: Long): Long {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun alignToWeekStart(timestamp: Long): Long {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(java.util.Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun formatDayLabel(timestamp: Long): String =
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))

    companion object {
        const val MIN_AUTO_WEEKS = 2
        const val MIN_AUTO_DAYS = 14
    }
}
