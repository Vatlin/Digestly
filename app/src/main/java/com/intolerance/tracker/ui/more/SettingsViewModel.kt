package com.intolerance.tracker.ui.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.DailyReminderScheduler
import com.intolerance.tracker.domain.analysis.AnalysisWindowDefaults
import com.intolerance.tracker.domain.analysis.TimeBand
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val dailyReminderScheduler: DailyReminderScheduler
) : ViewModel() {
    val dailyRemindersEnabled = settingsRepository.dailyRemindersEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val dailyReminderHour = settingsRepository.dailyReminderHour
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SettingsRepository.DEFAULT_DAILY_REMINDER_HOUR
        )

    val dailyReminderMinute = settingsRepository.dailyReminderMinute
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SettingsRepository.DEFAULT_DAILY_REMINDER_MINUTE
        )

    val gasBand = settingsRepository.gasBand
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalysisWindowDefaults.DEFAULT_GAS_BAND)

    val bristolBands = settingsRepository.bristolBands
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalysisWindowDefaults.defaultBristolBands())

    suspend fun loadGasThreshold() = settingsRepository.gasThreshold.first()
    suspend fun loadBristolThreshold() = settingsRepository.bristolThreshold.first()

    fun saveGasBand(band: TimeBand) = viewModelScope.launch {
        settingsRepository.setGasBand(band)
    }

    fun saveBristolBand(type: Int, band: TimeBand) = viewModelScope.launch {
        settingsRepository.setBristolBand(type, band)
    }

    fun saveGas(threshold: Int) = viewModelScope.launch { settingsRepository.setGasThreshold(threshold) }
    fun saveBristol(threshold: Int) = viewModelScope.launch { settingsRepository.setBristolThreshold(threshold) }

    fun resetAnalysisSettings() = viewModelScope.launch {
        settingsRepository.resetAnalysisSettingsToDefaults()
    }

    fun setDailyRemindersEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setDailyRemindersEnabled(enabled)
        if (enabled) {
            val hour = settingsRepository.dailyReminderHour.first()
            val minute = settingsRepository.dailyReminderMinute.first()
            dailyReminderScheduler.schedule(hour, minute)
        } else {
            dailyReminderScheduler.cancel()
        }
    }

    fun setDailyReminderTime(hour: Int, minute: Int) = viewModelScope.launch {
        settingsRepository.setDailyReminderTime(hour, minute)
        if (settingsRepository.dailyRemindersEnabled.first()) {
            dailyReminderScheduler.schedule(hour, minute)
        }
    }
}
