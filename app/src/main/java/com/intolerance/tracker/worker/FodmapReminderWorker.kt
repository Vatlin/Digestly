package com.intolerance.tracker.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.intolerance.tracker.data.local.dao.FodmapDao
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.notification.FodmapNotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class FodmapReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val notificationHelper: FodmapNotificationHelper,
    private val fodmapDao: FodmapDao
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val day = inputData.getInt(KEY_REMINDER_DAY, -1)
        if (day < 0) return Result.failure()

        val progress = fodmapDao.getProgress() ?: return Result.success()
        if (progress.currentStep != FodmapStep.STEP1_RESTRICTION.name) {
            return Result.success()
        }

        notificationHelper.showPhaseReminder(day)
        return Result.success()
    }

    companion object {
        const val KEY_REMINDER_DAY = "reminder_day"
    }
}
