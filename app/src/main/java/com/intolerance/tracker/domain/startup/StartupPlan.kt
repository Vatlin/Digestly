package com.intolerance.tracker.domain.startup

enum class RemindersPlanAction {
    Schedule,
    Cancel
}

data class RemindersPlan(
    val action: RemindersPlanAction,
    val hour: Int = 0,
    val minute: Int = 0
)

data class StartupPlan(
    val shouldMigrateGasScale: Boolean,
    val remindersPlan: RemindersPlan
)

fun calculateStartupPlan(
    gasScaleVersion: Int,
    requiredGasScaleVersion: Int,
    dailyRemindersEnabled: Boolean,
    dailyReminderHour: Int,
    dailyReminderMinute: Int
): StartupPlan = StartupPlan(
    shouldMigrateGasScale = gasScaleVersion < requiredGasScaleVersion,
    remindersPlan = if (dailyRemindersEnabled) {
        RemindersPlan(
            action = RemindersPlanAction.Schedule,
            hour = dailyReminderHour,
            minute = dailyReminderMinute
        )
    } else {
        RemindersPlan(action = RemindersPlanAction.Cancel)
    }
)

