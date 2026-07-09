package com.intolerance.tracker.data.repository

import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.intolerance.tracker.worker.DailyReminderWorker
import java.util.Calendar
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyReminderScheduler @Inject constructor(
    private val workManager: WorkManager
) {
    fun schedule(hour: Int, minute: Int) {
        val delay = computeDelayToNext(hour, minute)
        val request = OneTimeWorkRequestBuilder<DailyReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(TAG)
            .build()
        workManager.enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel() {
        workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "daily_meal_reminder"
        const val TAG = "daily_meal_reminder"

        fun computeDelayToNext(hour: Int, minute: Int, now: Calendar = Calendar.getInstance()): Long {
            val scheduled = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (!scheduled.after(now)) {
                scheduled.add(Calendar.DAY_OF_MONTH, 1)
            }
            return scheduled.timeInMillis - now.timeInMillis
        }
    }
}
