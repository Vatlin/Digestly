package com.intolerance.tracker.data.repository

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.intolerance.tracker.data.local.dao.FodmapDao
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.domain.fodmap.ChallengeStatus
import com.intolerance.tracker.notification.FodmapChallengeAlarmReceiver
import com.intolerance.tracker.notification.FodmapNotificationHelper
import com.intolerance.tracker.notification.FodmapReminderTime
import com.intolerance.tracker.worker.FodmapReminderWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FodmapNotificationScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val fodmapDao: FodmapDao,
    private val notificationHelper: FodmapNotificationHelper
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

    fun scheduleChallengeReminder(challenge: ChallengeSessionEntity) {
        val status = ChallengeStatus.fromStored(challenge.status) ?: return
        if (status !in ACTIVE_STATUSES || challenge.completedAt != null) return
        if (!FodmapReminderTime.isFutureReminder(challenge.scheduledAt)) return

        val triggerAt = FodmapReminderTime.reminderTriggerAt(challenge.scheduledAt)
        val pendingIntent = challengeAlarmPendingIntent(challenge)
        setExactAlarm(triggerAt, pendingIntent)
    }

    fun scheduleChallengeReminders(challenges: List<ChallengeSessionEntity>) {
        notificationHelper.ensureChannelsCreated()
        challenges.forEach { scheduleChallengeReminder(it) }
    }

    fun cancelChallengeReminder(challengeId: Long) {
        alarmManager.cancel(challengeAlarmPendingIntent(challengeId))
    }

    suspend fun cancelSubgroupRemindersAsync(subgroup: String, fromDay: Int) {
        val remaining = fodmapDao.getRemainingSubgroupChallenges(subgroup, fromDay)
        remaining.forEach { cancelChallengeReminder(it.id) }
    }

    suspend fun cancelAllActiveChallengeReminders() {
        fodmapDao.getActiveChallenges().forEach { cancelChallengeReminder(it.id) }
    }

    suspend fun cancelAllChallengeReminders() {
        fodmapDao.getAllChallengesOrdered().forEach { cancelChallengeReminder(it.id) }
    }

    suspend fun rescheduleAll() {
        notificationHelper.ensureChannelsCreated()
        val progress = fodmapDao.getProgress() ?: return
        when (FodmapStep.valueOf(progress.currentStep)) {
            FodmapStep.STEP1_RESTRICTION -> {
                progress.stepStartedAt?.let { schedulePhaseReminders(it) }
            }
            FodmapStep.STEP2_REINTRODUCTION -> {
                cancelPhaseReminders()
                val active = fodmapDao.getActiveChallenges()
                active.forEach { cancelChallengeReminder(it.id) }
                scheduleChallengeReminders(active)
            }
            else -> {
                cancelPhaseReminders()
                cancelAllActiveChallengeReminders()
            }
        }
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    private fun setExactAlarm(triggerAt: Long, pendingIntent: PendingIntent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    private fun challengeAlarmPendingIntent(challenge: ChallengeSessionEntity): PendingIntent =
        challengeAlarmPendingIntent(challenge.id, challenge.fodmapSubgroup, challenge.dayNumber)

    private fun challengeAlarmPendingIntent(challengeId: Long): PendingIntent =
        challengeAlarmPendingIntent(challengeId, "", 0)

    private fun challengeAlarmPendingIntent(
        challengeId: Long,
        subgroup: String,
        dayNumber: Int
    ): PendingIntent {
        val intent = Intent(context, FodmapChallengeAlarmReceiver::class.java).apply {
            action = FodmapChallengeAlarmReceiver.ACTION_CHALLENGE_REMINDER
            putExtra(FodmapChallengeAlarmReceiver.EXTRA_CHALLENGE_ID, challengeId)
            putExtra(FodmapChallengeAlarmReceiver.EXTRA_SUBGROUP, subgroup)
            putExtra(FodmapChallengeAlarmReceiver.EXTRA_DAY_NUMBER, dayNumber)
        }
        return PendingIntent.getBroadcast(
            context,
            challengeId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val PHASE_WORK_PREFIX = "fodmap_phase_day_"
        private const val PHASE_TAG_PREFIX = "fodmap_reminder_day_"
        private val ACTIVE_STATUSES = setOf(ChallengeStatus.PENDING, ChallengeStatus.SCHEDULED)
    }
}
