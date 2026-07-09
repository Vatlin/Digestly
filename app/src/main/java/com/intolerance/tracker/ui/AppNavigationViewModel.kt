package com.intolerance.tracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.preferences.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppNavigationViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    private val _showLoggingTip = MutableStateFlow(false)
    val showLoggingTip = _showLoggingTip.asStateFlow()

    private var tipShown = false
    private var tipLoaded = false

    init {
        viewModelScope.launch {
            tipShown = settingsRepository.isDiaryLoggingTipShown()
            tipLoaded = true
        }
    }

    fun onAddClick(onNavigate: () -> Unit) {
        viewModelScope.launch {
            if (!tipLoaded) {
                tipShown = settingsRepository.isDiaryLoggingTipShown()
                tipLoaded = true
            }
            if (tipShown) {
                onNavigate()
            } else {
                _showLoggingTip.value = true
            }
        }
    }

    fun dismissLoggingTip(onNavigate: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.setDiaryLoggingTipShown(true)
            tipShown = true
            _showLoggingTip.value = false
            onNavigate()
        }
    }

    fun dismissLoggingTipOnly() {
        viewModelScope.launch {
            settingsRepository.setDiaryLoggingTipShown(true)
            tipShown = true
            _showLoggingTip.value = false
        }
    }
}
