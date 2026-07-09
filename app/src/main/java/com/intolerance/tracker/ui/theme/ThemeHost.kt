package com.intolerance.tracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.preferences.ThemeMode
import com.intolerance.tracker.ui.navigation.DeepLink
import com.intolerance.tracker.ui.FodmapGuideAppRoot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemeViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    val themeMode = settingsRepository.themeMode

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }
}

@Composable
fun FodmapGuideThemeHost(
    deepLink: DeepLink? = null,
    onDeepLinkConsumed: () -> Unit = {},
    viewModel: ThemeViewModel = hiltViewModel(),
    content: @Composable () -> Unit = {
        FodmapGuideAppRoot(
            deepLink = deepLink,
            onDeepLinkConsumed = onDeepLinkConsumed
        )
    }
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    FodmapGuideTheme(darkTheme = darkTheme, content = content)
}
