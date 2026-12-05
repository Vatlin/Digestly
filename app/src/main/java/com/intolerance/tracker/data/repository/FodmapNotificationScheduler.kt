package com.intolerance.tracker.data.repository

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.intolerance.tracker.data.local.dao.FodmapDao
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.domain.fodmap.ChallengeBoard
import com.intolerance.tracker.domain.fodmap.ChallengeReminderPlanner
import com.intolerance.tracker.notification.FodmapChallengeAlarmReceiver
import com.intolerance.tracker.notification.FodmapNotificationHelper
import com.intolerance.tracker.worker.FodmapReminderWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FodmapNotificationScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val fodmapDao: FodmapDao,
    private val notificationHelper: FodmapNotificationHelper,
    private val settingsRepository: SettingsRepository
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val workManager = WorkManager.getInstance(context)

    fun schedulePhaseReminders(stepStartedAt: Long) {
        listOf(14L, 21L, 28L).forEach { day ->
            val delay = stepStartedAt + TimeUnit.DAYS.toMillis(day) - System.currentTimeMillis()
            if (delay > 0) {
                val request = OneTimeWorkRequestBuilder<FodmapReminderWorker>()
                    .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                    .setInputData(
                        Data.Builder()
                            .putInt(FodmapReminderWorker.KEY_REMINDER_DAY, day.toInt())
                            .build()
                    )
                    .addTag(PHASE_TAG_PREFIX + day)
                    .build()
                workManager.enqueueUniqueWork(
                    PHASE_WORK_PREFIX + day,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }
    }

    fun cancelPhaseReminders() {
        listOf(14L, 21L, 28L).forEach { day ->
            workManager.cancelUniqueWork(PHASE_WORK_PREFIX + day)
        }
    }

    /**
     * Makes the single Step 2 reminder match the board: cleared, then armed again for the planned
     * time. Nothing is armed outside Step 2.
     */
    suspend fun syncChallengeReminders() {
        cancelChallengeReminders()
        if (!settingsRepository.fodmapRemindersEnabled.first()) return
        val progress = fodmapDao.getProgress() ?: return
        if (progress.currentStep != FodmapStep.STEP2_REINTRODUCTION.name) return
        val board = ChallengeBoard.from(fodmapDao.getAllChallengesOrdered())
        val reminder = ChallengeReminderPlanner.plan(board, progress.stepStartedAt, System.currentTimeMillis())
            ?: return
        notificationHelper.ensureChannelsCreated()
        setReminderAlarm(reminder.triggerAt, reminderIntent(REMINDER_REQUEST_CODE))
    }

    /** Clears the reminder, including alarms left behind by the per-dose alarms of older builds. */
    suspend fun cancelChallengeReminders() {
        fodmapDao.getAllChallengesOrdered().forEach { cancelAlarm(it.id.toInt()) }
        cancelAlarm(REMINDER_REQUEST_CODE)
    }

    /** Releases the PendingIntent too, so no trace of a cancelled alarm is left behind. */
    private fun cancelAlarm(requestCode: Int) {
        val intent = reminderIntent(requestCode)
        alarmManager.cancel(intent)
        intent.cancel()
    }

    /** Runs when the reminder alarm fires: shows the due dose if it is still due, then arms the next reminder. */
    suspend fun onChallengeAlarm() {
        val progress = fodmapDao.getProgress()
        if (progress?.currentStep == FodmapStep.STEP2_REINTRODUCTION.name) {
            ChallengeBoard.from(fodmapDao.getAllChallengesOrdered()).dueDose
                ?.let { notificationHelper.showChallengeReminder(it) }
        }
        syncChallengeReminders()
    }

    suspend fun rescheduleAll() {
        notificationHelper.ensureChannelsCreated()
        val progress = fodmapDao.getProgress() ?: return
        // Unknown saved step text must not crash boot or app update; just do nothing.
        val step = runCatching { FodmapStep.valueOf(progress.currentStep) }.getOrNull() ?: return
        when (step) {
            FodmapStep.STEP1_RESTRICTION -> {
                progress.stepStartedAt?.let { schedulePhaseReminders(it) }
            }
            FodmapStep.STEP2_REINTRODUCTION -> {
                cancelPhaseReminders()
                syncChallengeReminders()
            }
            else -> {
                cancelPhaseReminders()
                cancelChallengeReminders()
            }
        }
    }

    // Inexact on purpose: SCHEDULE_EXACT_ALARM is restricted on Google Play for non-alarm apps.
    private fun setReminderAlarm(triggerAt: Long, pendingIntent: PendingIntent) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    private fun reminderIntent(requestCode: Int): PendingIntent {
        val intent = Intent(context, FodmapChallengeAlarmReceiver::class.java).apply {
            action = FodmapChallengeAlarmReceiver.ACTION_CHALLENGE_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val PHASE_WORK_PREFIX = "fodmap_phase_day_"
        private const val PHASE_TAG_PREFIX = "fodmap_reminder_day_"
        private const val REMINDER_REQUEST_CODE = 7101
    }
}
