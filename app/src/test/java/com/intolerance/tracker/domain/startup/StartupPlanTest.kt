package com.intolerance.tracker.domain.startup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartupPlanTest {

    @Test
    fun calculateStartupPlan_whenVersionsLow_and_remindersEnabled() {
        val plan = calculateStartupPlan(
            gasScaleVersion = 0,
            requiredGasScaleVersion = 1,
            dailyRemindersEnabled = true,
            dailyReminderHour = 8,
            dailyReminderMinute = 30
        )

        assertTrue(plan.shouldMigrateGasScale)
        assertEquals(RemindersPlanAction.Schedule, plan.remindersPlan.action)
        assertEquals(8, plan.remindersPlan.hour)
        assertEquals(30, plan.remindersPlan.minute)
    }

    @Test
    fun calculateStartupPlan_whenRemindersDisabled() {
        val plan = calculateStartupPlan(
            gasScaleVersion = 1,
            requiredGasScaleVersion = 1,
            dailyRemindersEnabled = false,
            dailyReminderHour = 20,
            dailyReminderMinute = 0
        )

        assertFalse(plan.shouldMigrateGasScale)
        assertEquals(RemindersPlanAction.Cancel, plan.remindersPlan.action)
        assertEquals(0, plan.remindersPlan.hour)
        assertEquals(0, plan.remindersPlan.minute)
    }
}

