package com.intolerance.tracker.notification

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

object FodmapReminderTime {
    private val reminderTime = LocalTime.of(8, 0)

    fun reminderTriggerAt(scheduledAt: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val day = Instant.ofEpochMilli(scheduledAt).atZone(zone).toLocalDate()
        return day.atTime(reminderTime).atZone(zone).toInstant().toEpochMilli()
    }

    fun isFutureReminder(
        scheduledAt: Long,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Boolean = reminderTriggerAt(scheduledAt, zone) > now
}
