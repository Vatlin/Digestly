package com.intolerance.tracker

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.ui.locale.AppLocaleState
import com.intolerance.tracker.ui.theme.applyThemeMode
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@HiltAndroidApp
class FodmapGuideApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate() {
        super.onCreate()
        // Apply stored theme and locale before the first activity so cold start
        // does not briefly render with system-night resources.
        runBlocking {
            val theme = settingsRepository.themeMode.first()
            val language = settingsRepository.getAppLanguage()
            applyThemeMode(theme, this@FodmapGuideApp)
            AppLocaleState.language = language
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
