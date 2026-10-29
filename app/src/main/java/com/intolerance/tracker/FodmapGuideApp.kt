package com.intolerance.tracker

import android.app.Application
import android.content.res.Configuration as ResConfiguration
import android.content.res.Resources
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.intolerance.tracker.data.preferences.AppLanguage
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.ui.locale.LocaleAwareApplication
import com.intolerance.tracker.ui.locale.AppLocaleState
import com.intolerance.tracker.ui.locale.LocaleHelper
import com.intolerance.tracker.ui.theme.applyThemeMode
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Locale
import javax.inject.Inject

@HiltAndroidApp
class FodmapGuideApp : Application(), Configuration.Provider, LocaleAwareApplication {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private var localizedResources: Resources? = null

    override fun getResources(): Resources = localizedResources ?: super.getResources()

    override fun applyLanguage(language: AppLanguage) {
        AppLocaleState.language = language
        val config = ResConfiguration(super.getResources().configuration).apply {
            setLocale(Locale.forLanguageTag(language.toLanguageTag()))
        }
        localizedResources = createConfigurationContext(config).resources
    }

    override fun onConfigurationChanged(newConfig: ResConfiguration) {
        super.onConfigurationChanged(newConfig)
        LocaleHelper.applyProcessLocale(this, AppLocaleState.language)
    }

    override fun onCreate() {
        super.onCreate()
        // Apply stored theme and locale before the first activity so cold start
        // does not briefly render with system-night resources.
        runBlocking {
            val theme = settingsRepository.themeMode.first()
            val language = settingsRepository.getAppLanguage()
            applyThemeMode(theme, this@FodmapGuideApp)
            AppLocaleState.language = language
            LocaleHelper.applyProcessLocale(this@FodmapGuideApp, language)
            // Dialogs and bottom sheets open their own window and read the Activity's resources,
            // not the Compose wrapper, so the Activity itself must use the in-app language.
            LocaleHelper.apply(language)
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
