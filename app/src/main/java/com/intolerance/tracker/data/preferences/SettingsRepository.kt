package com.intolerance.tracker.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.intolerance.tracker.domain.analysis.AnalysisSettingsSnapshot
import com.intolerance.tracker.domain.analysis.AnalysisWindowDefaults
import com.intolerance.tracker.domain.analysis.TimeBand
import com.intolerance.tracker.domain.model.GasSeverity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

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
    private val startupCache by lazy { context.getSharedPreferences(CACHE_FILE, Context.MODE_PRIVATE) }

    private object Keys {
        val analysisWindowHours = intPreferencesKey("analysis_window_hours")
        val gasWindowMinHours = intPreferencesKey("gas_window_min_hours")
        val gasWindowMaxHours = intPreferencesKey("gas_window_max_hours")
        val gasThreshold = intPreferencesKey("gas_threshold")
        val bristolThreshold = intPreferencesKey("bristol_threshold")
        val dateRangeFilter = stringPreferencesKey("date_range_filter")
        val diaryLoggingTipShown = booleanPreferencesKey("diary_logging_tip_shown")
        val lastAnalysisUpdate = longPreferencesKey("last_analysis_update")
        val ingredientSeedVersion = intPreferencesKey("ingredient_seed_version")
        val themeMode = stringPreferencesKey("theme_mode")
        val appLanguage = stringPreferencesKey("app_language")
        val languagePromptPending = booleanPreferencesKey("language_prompt_pending")
        val appIntroPending = booleanPreferencesKey("app_intro_pending")
        val dailyRemindersEnabled = booleanPreferencesKey("daily_reminders_enabled")
        val fodmapRemindersEnabled = booleanPreferencesKey("fodmap_reminders_enabled")
        val dailyReminderHour = intPreferencesKey("daily_reminder_hour")
        val dailyReminderMinute = intPreferencesKey("daily_reminder_minute")
        val gasScaleVersion = intPreferencesKey("gas_scale_version")

        fun bristolWindowMinHours(type: Int) = intPreferencesKey("bristol_window_min_hours_$type")
        fun bristolWindowMaxHours(type: Int) = intPreferencesKey("bristol_window_max_hours_$type")
    }

    companion object {
        private const val CACHE_FILE = "startup_cache"
        private const val CACHE_THEME = "theme"
        private const val CACHE_LANGUAGE = "language"
        const val REQUIRED_GAS_SCALE_VERSION = 1
        const val DEFAULT_DAILY_REMINDER_HOUR = 20
        const val DEFAULT_DAILY_REMINDER_MINUTE = 0
    }

    val analysisWindowHours: Flow<Int> = context.dataStore.data.map {
        it[Keys.analysisWindowHours] ?: 24
    }

    val gasBand: Flow<TimeBand> = context.dataStore.data.map { prefs ->
        readGasBand(prefs)
    }

    val bristolBands: Flow<Array<TimeBand>> = context.dataStore.data.map { prefs ->
        readBristolBands(prefs)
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

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map {
        ThemeMode.parseOrNull(it[Keys.themeMode]) ?: ThemeMode.SYSTEM
    }

    val appLanguage: Flow<AppLanguage> = context.dataStore.data.map {
        AppLanguage.parseOrNull(it[Keys.appLanguage]) ?: AppLanguage.ENGLISH
    }

    /** True from a fresh install until the user has picked a language. */
    val languagePromptPending: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.languagePromptPending] ?: false
    }

    suspend fun setLanguagePromptPending(pending: Boolean) {
        context.dataStore.edit { it[Keys.languagePromptPending] = pending }
    }

    /** True from a fresh install until the user has finished or skipped the intro slides. */
    val appIntroPending: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.appIntroPending] ?: false
    }

    suspend fun setAppIntroPending(pending: Boolean) {
        context.dataStore.edit { it[Keys.appIntroPending] = pending }
    }

    suspend fun hasStoredLanguage(): Boolean =
        context.dataStore.data.map { Keys.appLanguage in it }.first()

    val dailyRemindersEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.dailyRemindersEnabled] ?: false
    }

    /** Step 2 dose reminders; on unless the user turns the bell off. */
    val fodmapRemindersEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.fodmapRemindersEnabled] ?: true
    }

    val dailyReminderHour: Flow<Int> =context.dataStore.data.map {
        it[Keys.dailyReminderHour] ?: DEFAULT_DAILY_REMINDER_HOUR
    }

    val dailyReminderMinute: Flow<Int> = context.dataStore.data.map {
        it[Keys.dailyReminderMinute] ?: DEFAULT_DAILY_REMINDER_MINUTE
    }

    suspend fun setAnalysisWindowHours(hours: Int) {
        context.dataStore.edit { it[Keys.analysisWindowHours] = hours.coerceIn(1, 24) }
    }

    suspend fun getGasBand(): TimeBand = gasBand.first()

    suspend fun setGasBand(band: TimeBand) {
        val validated = AnalysisWindowDefaults.validateGasBand(band)
        context.dataStore.edit {
            it[Keys.gasWindowMinHours] = validated.minHours
            it[Keys.gasWindowMaxHours] = validated.maxHours
        }
    }

    suspend fun getBristolBands(): Array<TimeBand> = bristolBands.first()

    suspend fun setBristolBands(bands: Array<TimeBand>) {
        val validated = AnalysisWindowDefaults.validateBristolBands(bands)
        context.dataStore.edit { prefs ->
            for (type in AnalysisWindowDefaults.BRISTOL_TYPE_MIN..AnalysisWindowDefaults.BRISTOL_TYPE_MAX) {
                prefs[Keys.bristolWindowMinHours(type)] = validated[type].minHours
                prefs[Keys.bristolWindowMaxHours(type)] = validated[type].maxHours
            }
        }
    }

    suspend fun setBristolBand(type: Int, band: TimeBand) {
        val current = getBristolBands()
        val index = type.coerceIn(
            AnalysisWindowDefaults.BRISTOL_TYPE_MIN,
            AnalysisWindowDefaults.BRISTOL_TYPE_MAX
        )
        current[index] = band
        setBristolBands(current)
    }

    suspend fun resetAnalysisSettingsToDefaults() {
        val defaults = AnalysisWindowDefaults.defaultAnalysisSettings()
        context.dataStore.edit { prefs ->
            prefs[Keys.gasWindowMinHours] = defaults.gasBand.minHours
            prefs[Keys.gasWindowMaxHours] = defaults.gasBand.maxHours
            prefs[Keys.gasThreshold] = defaults.gasThreshold
            prefs[Keys.bristolThreshold] = defaults.bristolThreshold
            for (type in AnalysisWindowDefaults.BRISTOL_TYPE_MIN..AnalysisWindowDefaults.BRISTOL_TYPE_MAX) {
                val band = defaults.bristolBands[type]
                prefs[Keys.bristolWindowMinHours(type)] = band.minHours
                prefs[Keys.bristolWindowMaxHours(type)] = band.maxHours
            }
        }
    }

    suspend fun getAnalysisSettingsSnapshot(): AnalysisSettingsSnapshot {
        val gas = getGasBand()
        val bristol = getBristolBands()
        return AnalysisSettingsSnapshot(
            gasBand = gas,
            gasThreshold = gasThreshold.first(),
            bristolThreshold = bristolThreshold.first(),
            bristolBands = bristol
        )
    }

    private fun readGasBand(prefs: Preferences): TimeBand {
        val defaults = AnalysisWindowDefaults.DEFAULT_GAS_BAND
        val legacyMax = prefs[Keys.analysisWindowHours]
        val max = prefs[Keys.gasWindowMaxHours]
            ?: legacyMax?.coerceIn(AnalysisWindowDefaults.GAS_MAX_HOURS_RANGE)
            ?: defaults.maxHours
        val min = prefs[Keys.gasWindowMinHours] ?: defaults.minHours
        return AnalysisWindowDefaults.validateGasBand(TimeBand(min, max))
    }

    private fun readBristolBands(prefs: Preferences): Array<TimeBand> {
        val defaults = AnalysisWindowDefaults.defaultBristolBands()
        val bands = Array(AnalysisWindowDefaults.BRISTOL_TYPE_MAX + 1) { TimeBand(0, 0) }
        for (type in AnalysisWindowDefaults.BRISTOL_TYPE_MIN..AnalysisWindowDefaults.BRISTOL_TYPE_MAX) {
            val defaultBand = defaults[type]
            val min = prefs[Keys.bristolWindowMinHours(type)] ?: defaultBand.minHours
            val max = prefs[Keys.bristolWindowMaxHours(type)] ?: defaultBand.maxHours
            bands[type] = TimeBand(min, max)
        }
        return AnalysisWindowDefaults.validateBristolBands(bands)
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

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.themeMode] = mode.name }
        startupCache.edit().putString(CACHE_THEME, mode.name).apply()
    }

    /**
     * Theme and language from a tiny synchronous cache, so `Application.onCreate` does not have to
     * block on DataStore. Null until the cache has been written once.
     */
    fun cachedStartupPrefs(): Pair<ThemeMode, AppLanguage>? {
        val theme = ThemeMode.parseOrNull(startupCache.getString(CACHE_THEME, null)) ?: return null
        val language = AppLanguage.parseOrNull(startupCache.getString(CACHE_LANGUAGE, null)) ?: return null
        return theme to language
    }

    /** Copies the DataStore values into the cache; also repairs a cache that drifted from them. */
    suspend fun refreshStartupCache() {
        startupCache.edit()
            .putString(CACHE_THEME, themeMode.first().name)
            .putString(CACHE_LANGUAGE, getAppLanguage().name)
            .apply()
    }

    suspend fun getAppLanguage(): AppLanguage =
        context.dataStore.data.map {
            AppLanguage.parseOrNull(it[Keys.appLanguage]) ?: AppLanguage.ENGLISH
        }.first()

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.appLanguage] = language.name }
        startupCache.edit().putString(CACHE_LANGUAGE, language.name).apply()
    }

    suspend fun setDailyRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.dailyRemindersEnabled] = enabled }
    }

    suspend fun setFodmapRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.fodmapRemindersEnabled] = enabled }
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
