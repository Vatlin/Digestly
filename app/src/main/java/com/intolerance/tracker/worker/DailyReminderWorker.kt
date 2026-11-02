package com.intolerance.tracker.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.intolerance.tracker.data.local.dao.MealDao
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.DailyReminderScheduler
import com.intolerance.tracker.notification.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.Calendar

@HiltWorker
class DailyReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val mealDao: MealDao,
    private val settingsRepository: SettingsRepository,
    private val notificationHelper: NotificationHelper,
    private val dailyReminderScheduler: DailyReminderScheduler
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val enabled = settingsRepository.dailyRemindersEnabled.first()
        if (!enabled) {
            return Result.success()
        }

        // Re-arm the next run before anything below can throw, so the daily chain never dies silently.
        val hour = settingsRepository.dailyReminderHour.first()
        val minute = settingsRepository.dailyReminderMinute.first()
        dailyReminderScheduler.schedule(hour, minute)

        val dayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayEnd = dayStart.clone() as Calendar
        dayEnd.add(Calendar.DAY_OF_MONTH, 1)

        val mealCount = mealDao.countMealsBetween(dayStart.timeInMillis, dayEnd.timeInMillis)
        if (mealCount == 0) {
            notificationHelper.showDailyMealReminder()
        }

        return Result.success()
    }
}
