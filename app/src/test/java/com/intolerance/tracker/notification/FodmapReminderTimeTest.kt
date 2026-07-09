package com.intolerance.tracker.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class FodmapReminderTimeTest {

    private val zone = ZoneId.of("America/New_York")

    @Test
    fun reminderTriggerAt_normalizesToEightAmOnScheduledDay() {
        val scheduledAt = ZonedDateTime.of(2026, 7, 6, 15, 30, 0, 0, zone).toInstant().toEpochMilli()
        val expected = LocalDate.of(2026, 7, 6).atTime(8, 0).atZone(zone).toInstant().toEpochMilli()

        assertEquals(expected, FodmapReminderTime.reminderTriggerAt(scheduledAt, zone))
    }

    @Test
    fun reminderTriggerAt_usesCalendarDayNotWallClockOffset() {
        val lateNight = ZonedDateTime.of(2026, 7, 6, 23, 45, 0, 0, zone).toInstant().toEpochMilli()
        val expected = LocalDate.of(2026, 7, 6).atTime(8, 0).atZone(zone).toInstant().toEpochMilli()

        assertEquals(expected, FodmapReminderTime.reminderTriggerAt(lateNight, zone))
    }

    @Test
    fun isFutureReminder_returnsFalseWhenEightAmAlreadyPassed() {
        val scheduledAt = ZonedDateTime.of(2026, 7, 6, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val now = ZonedDateTime.of(2026, 7, 6, 9, 0, 0, 0, zone).toInstant().toEpochMilli()

        assertFalse(FodmapReminderTime.isFutureReminder(scheduledAt, now, zone))
    }

    @Test
    fun isFutureReminder_returnsTrueWhenEightAmStillAhead() {
        val scheduledAt = ZonedDateTime.of(2026, 7, 7, 12, 0, 0, 0, zone).toInstant().toEpochMilli()
        val now = ZonedDateTime.of(2026, 7, 6, 9, 0, 0, 0, zone).toInstant().toEpochMilli()

        assertTrue(FodmapReminderTime.isFutureReminder(scheduledAt, now, zone))
    }
}
