package com.intolerance.tracker.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.intolerance.tracker.domain.model.GasSeverity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class DateRangeFilter {
    ALL, THREE_MONTHS, SIX_MONTHS, TWELVE_MONTHS;

    companion object {
        fun parseOrNull(value: String?): DateRangeFilter? =
            entries.firstOrNull { it.name == value }
    }
}

enum class ThemeMode {
    LIGHT, DARK, SYSTEM;

    companion object {
        fun parseOrNull(value: String?): ThemeMode? =
            entries.firstOrNull { it.name == value }
    }
}

enum class AppLanguage {
    ENGLISH, FRENCH;

    fun toLanguageTag(): String = when (this) {
        // Bare "en" is treated as default and clears the app locale override on
        // devices whose system language is not English — use an explicit region tag.
        ENGLISH -> "en-US"
        FRENCH -> "fr-FR"
    }

    companion object {
        fun parseOrNull(value: String?): AppLanguage? =
            entries.firstOrNull { it.name == value }
    }
}

@Singleton
class SettingsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private object Keys {
        val analysisWindowHours = intPreferencesKey("analysis_window_hours")
        val gasThreshold = intPreferencesKey("gas_threshold")
        val bristolThreshold = intPreferencesKey("bristol_threshold")
        val dateRangeFilter = stringPreferencesKey("date_range_filter")
        val onboardingShown = booleanPreferencesKey("onboarding_shown")
        val diaryLoggingTipShown = booleanPreferencesKey("diary_logging_tip_shown")
        val lastAnalysisUpdate = longPreferencesKey("last_analysis_update")
        val ingredientSeedVersion = intPreferencesKey("ingredient_seed_version")
        val mealsClearVersion = intPreferencesKey("meals_clear_version")
        val mealsWipedV1Legacy = booleanPreferencesKey("meals_wiped_v1")
        val themeMode = stringPreferencesKey("theme_mode")
        val appLanguage = stringPreferencesKey("app_language")
        val dailyRemindersEnabled = booleanPreferencesKey("daily_reminders_enabled")
        val dailyReminderHour = intPreferencesKey("daily_reminder_hour")
        val dailyReminderMinute = intPreferencesKey("daily_reminder_minute")
        val gasScaleVersion = intPreferencesKey("gas_scale_version")
    }

    companion object {
        const val REQUIRED_MEALS_CLEAR_VERSION = 2
        const val REQUIRED_GAS_SCALE_VERSION = 1
        const val DEFAULT_DAILY_REMINDER_HOUR = 20
        const val DEFAULT_DAILY_REMINDER_MINUTE = 0
    }

    val analysisWindowHours: Flow<Int> = context.dataStore.data.map {
        it[Keys.analysisWindowHours] ?: 24
    }

    val gasThreshold: Flow<Int> = context.dataStore.data.map {
        it[Keys.gasThreshold] ?: GasSeverity.DEFAULT_THRESHOLD
    }

    val bristolThreshold: Flow<Int> = context.dataStore.data.map {
        it[Keys.bristolThreshold] ?: 5
    }

    val dateRangeFilter: Flow<DateRangeFilter> = context.dataStore.data.map {
        DateRangeFilter.parseOrNull(it[Keys.dateRangeFilter]) ?: DateRangeFilter.ALL
    }

    val onboardingShown: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.onboardingShown] ?: false
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map {
        ThemeMode.parseOrNull(it[Keys.themeMode]) ?: ThemeMode.SYSTEM
    }

    val appLanguage: Flow<AppLanguage> = context.dataStore.data.map {
        AppLanguage.parseOrNull(it[Keys.appLanguage]) ?: AppLanguage.ENGLISH
    }

    val dailyRemindersEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.dailyRemindersEnabled] ?: false
    }

    val dailyReminderHour: Flow<Int> = context.dataStore.data.map {
        it[Keys.dailyReminderHour] ?: DEFAULT_DAILY_REMINDER_HOUR
    }

    val dailyReminderMinute: Flow<Int> = context.dataStore.data.map {
        it[Keys.dailyReminderMinute] ?: DEFAULT_DAILY_REMINDER_MINUTE
    }

    suspend fun setAnalysisWindowHours(hours: Int) {
        context.dataStore.edit { it[Keys.analysisWindowHours] = hours.coerceIn(1, 24) }
    }

    suspend fun setGasThreshold(threshold: Int) {
        context.dataStore.edit {
            it[Keys.gasThreshold] = threshold.coerceIn(GasSeverity.MIN, GasSeverity.MAX)
        }
    }

    suspend fun setBristolThreshold(threshold: Int) {
        context.dataStore.edit { it[Keys.bristolThreshold] = threshold.coerceIn(1, 7) }
    }

    suspend fun setDateRangeFilter(filter: DateRangeFilter) {
        context.dataStore.edit { it[Keys.dateRangeFilter] = filter.name }
    }

    suspend fun setOnboardingShown(shown: Boolean) {
        context.dataStore.edit { it[Keys.onboardingShown] = shown }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.themeMode] = mode.name }
    }

    suspend fun getAppLanguage(): AppLanguage =
        context.dataStore.data.map {
            AppLanguage.parseOrNull(it[Keys.appLanguage]) ?: AppLanguage.ENGLISH
        }.first()

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.appLanguage] = language.name }
    }

    suspend fun setDailyRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.dailyRemindersEnabled] = enabled }
    }

    suspend fun setDailyReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.dailyReminderHour] = hour.coerceIn(0, 23)
            it[Keys.dailyReminderMinute] = minute.coerceIn(0, 59)
        }
    }

    suspend fun isDiaryLoggingTipShown(): Boolean =
        context.dataStore.data.map { it[Keys.diaryLoggingTipShown] ?: false }.first()

    suspend fun setDiaryLoggingTipShown(shown: Boolean) {
        context.dataStore.edit { it[Keys.diaryLoggingTipShown] = shown }
    }

    suspend fun markAnalysisUpdated() {
        context.dataStore.edit { it[Keys.lastAnalysisUpdate] = System.currentTimeMillis() }
    }

    suspend fun getIngredientSeedVersion(): Int =
        context.dataStore.data.map { it[Keys.ingredientSeedVersion] ?: 0 }.first()

    suspend fun setIngredientSeedVersion(version: Int) {
        context.dataStore.edit { it[Keys.ingredientSeedVersion] = version }
    }

    suspend fun getMealsClearVersion(): Int =
        context.dataStore.data.map { prefs ->
            when {
                prefs[Keys.mealsClearVersion] != null -> prefs[Keys.mealsClearVersion]!!
                prefs[Keys.mealsWipedV1Legacy] == true -> 1
                else -> 0
            }
        }.first()

    suspend fun setMealsClearVersion(version: Int) {
        context.dataStore.edit { it[Keys.mealsClearVersion] = version }
    }

    suspend fun getGasScaleVersion(): Int =
        context.dataStore.data.map { it[Keys.gasScaleVersion] ?: 0 }.first()

    suspend fun setGasScaleVersion(version: Int) {
        context.dataStore.edit { it[Keys.gasScaleVersion] = version }
    }

    suspend fun migrateGasThresholdIfNeeded() {
        context.dataStore.edit { prefs ->
            val raw = prefs[Keys.gasThreshold] ?: return@edit
            if (raw > GasSeverity.MAX) {
                prefs[Keys.gasThreshold] = GasSeverity.migrateFromLegacy10(raw)
            }
        }
    }
}
