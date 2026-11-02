package com.intolerance.tracker.domain.analysis

import com.intolerance.tracker.domain.model.DatePatterns
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

internal class CorrelationTrendEngine {

    /**
     * Share of diary-active days with a qualifying symptom, per week (0–100).
     * Days with nothing logged are not counted, so a quiet diary never reads as "symptom-free".
     */
    fun computeWeeklySymptomShare(
        activeTimestamps: List<Long>,
        symptomTimestamps: List<Long>
    ): List<TrendPoint> {
        val symptomDays = symptomTimestamps.mapTo(HashSet()) { alignToDayStart(it) }
        val activeDays = activeTimestamps.mapTo(HashSet()) { alignToDayStart(it) }.apply { addAll(symptomDays) }
        return activeDays
            .groupBy { alignToWeekStart(it) }
            .toSortedMap()
            .map { (weekStart, days) ->
                val share = days.count { it in symptomDays } * 100.0 / days.size
                TrendPoint(
                    label = formatDayLabel(weekStart),
                    value = share.roundToInt().toDouble(),
                    startMillis = weekStart
                )
            }
    }

    fun alignToDayStart(timestamp: Long): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun alignToWeekStart(timestamp: Long): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun formatDayLabel(timestamp: Long): String =
        Locale.getDefault().let { SimpleDateFormat(DatePatterns.monthDay(it), it) }.format(Date(timestamp))
}
