package com.intolerance.tracker.ui.startup

import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.DailyReminderScheduler
import com.intolerance.tracker.data.repository.DiaryRepository
import com.intolerance.tracker.data.repository.FodmapNotificationScheduler
import com.intolerance.tracker.data.repository.FodmapRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import com.intolerance.tracker.domain.startup.calculateStartupPlan
import com.intolerance.tracker.domain.startup.RemindersPlanAction
import dagger.hilt.android.scopes.ActivityRetainedScoped
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

@ActivityRetainedScoped
class StartupInitializer @Inject constructor(
    private val ingredientRepository: IngredientRepository,
    private val fodmapRepository: FodmapRepository,
    private val diaryRepository: DiaryRepository,
    private val settingsRepository: SettingsRepository,
    private val dailyReminderScheduler: DailyReminderScheduler,
    private val notificationScheduler: FodmapNotificationScheduler
) {
    private val mutex = Mutex()
    private var hasRun = false

    suspend fun initialize() {
        mutex.withLock {
            if (hasRun) return

            // Keeps the synchronous theme/language cache in step with DataStore.
            settingsRepository.refreshStartupCache()
            // Must run before seeding: an unseeded database with no stored language means a fresh install.
            if (settingsRepository.getIngredientSeedVersion() == 0 && !settingsRepository.hasStoredLanguage()) {
                // Intro first: if the process dies between the writes, the next launch redoes both.
                settingsRepository.setAppIntroPending(true)
                settingsRepository.setLanguagePromptPending(true)
            }
            ingredientRepository.ensureSeeded()
            ingredientRepository.refreshBundledLocale(settingsRepository.getAppLanguage())
            fodmapRepository.ensureInitialized()
            fodmapRepository.refreshChallengeLocale()
            fodmapRepository.normalizeChallengeLayout()

            val gasScaleVersion = settingsRepository.getGasScaleVersion()
            val dailyRemindersEnabled = settingsRepository.dailyRemindersEnabled.first()
            val dailyReminderHour = settingsRepository.dailyReminderHour.first()
            val dailyReminderMinute = settingsRepository.dailyReminderMinute.first()

            val plan = calculateStartupPlan(
                gasScaleVersion = gasScaleVersion,
                requiredGasScaleVersion = SettingsRepository.REQUIRED_GAS_SCALE_VERSION,
                dailyRemindersEnabled = dailyRemindersEnabled,
                dailyReminderHour = dailyReminderHour,
                dailyReminderMinute = dailyReminderMinute
            )

            if (plan.shouldMigrateGasScale) {
                diaryRepository.migrateGasScaleIfNeeded()
                fodmapRepository.migrateGasScaleIfNeeded()
                settingsRepository.migrateGasThresholdIfNeeded()
                settingsRepository.setGasScaleVersion(SettingsRepository.REQUIRED_GAS_SCALE_VERSION)
            }

            when (plan.remindersPlan.action) {
                RemindersPlanAction.Schedule ->
                    dailyReminderScheduler.schedule(plan.remindersPlan.hour, plan.remindersPlan.minute)
                RemindersPlanAction.Cancel ->
                    dailyReminderScheduler.cancel()
            }

            notificationScheduler.rescheduleAll()
            hasRun = true
        }
    }
}

