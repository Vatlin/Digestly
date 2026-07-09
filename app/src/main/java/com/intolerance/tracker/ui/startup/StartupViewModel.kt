package com.intolerance.tracker.ui.startup

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    private val startupInitializer: StartupInitializer
) : ViewModel() {
    private val _state = MutableStateFlow(StartupState())
    val state = _state.asStateFlow()

    fun initialize() {
        viewModelScope.launch {
            startupInitializer.initialize()
            _state.update { it.copy(isReady = true) }
        }
    }
}
