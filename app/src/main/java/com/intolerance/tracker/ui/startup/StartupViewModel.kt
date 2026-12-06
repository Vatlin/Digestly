package com.intolerance.tracker.ui.startup

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.preferences.SettingsRepository
import kotlinx.coroutines.flow.update
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class StartupState(
    val isReady: Boolean = false
)

@HiltViewModel
class StartupViewModel @Inject constructor(
    private val startupInitializer: StartupInitializer,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    val languagePromptPending = settingsRepository.languagePromptPending
    val appIntroPending = settingsRepository.appIntroPending

    private val _state = MutableStateFlow(StartupState())
    val state = _state.asStateFlow()

    fun dismissLanguagePrompt() {
        viewModelScope.launch { settingsRepository.setLanguagePromptPending(false) }
    }

    fun finishAppIntro() {
        viewModelScope.launch { settingsRepository.setAppIntroPending(false) }
    }

    fun initialize() {
        viewModelScope.launch {
            startupInitializer.initialize()
            _state.update { it.copy(isReady = true) }
        }
    }
}
