package com.intolerance.tracker

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.ui.locale.ActivityRecreator
import com.intolerance.tracker.ui.locale.LocaleHelper
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class FodmapGuideApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var activityRecreator: ActivityRecreator

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        // Apply locale asynchronously to avoid blocking Application.onCreate.
        appScope.launch {
            val language = settingsRepository.getAppLanguage()
            LocaleHelper.apply(language)
            activityRecreator.recreate()
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
