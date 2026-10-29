package com.intolerance.tracker.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.preferences.ThemeMode
import com.intolerance.tracker.ui.locale.AppLocaleHost
import com.intolerance.tracker.ui.navigation.DeepLink
import com.intolerance.tracker.ui.FodmapGuideAppRoot
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

object AppliedThemeState {
    @Volatile
    var mode: ThemeMode = ThemeMode.SYSTEM

    @Volatile
    var resolvedDark: Boolean = false
}

fun resolveDarkTheme(themeMode: ThemeMode, context: Context): Boolean {
    val systemDark =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    return when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
}

fun applyThemeMode(themeMode: ThemeMode, context: Context) {
    AppliedThemeState.mode = themeMode
    AppliedThemeState.resolvedDark = resolveDarkTheme(themeMode, context)
}

@HiltViewModel
class ThemeViewModel @Inject constructor(
  @param:ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    val themeMode = settingsRepository.themeMode

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            val current = settingsRepository.themeMode.first()
            if (current == mode) {
                return@launch
            }
            applyThemeMode(mode, context)
            settingsRepository.setThemeMode(mode)
        }
    }
}

@Composable
fun FodmapGuideThemeHost(
    deepLink: DeepLink? = null,
    onDeepLinkConsumed: () -> Unit = {},
    onContentReady: () -> Unit = {},
    viewModel: ThemeViewModel = hiltViewModel(),
    content: @Composable () -> Unit = {
        FodmapGuideAppRoot(
            deepLink = deepLink,
            onDeepLinkConsumed = onDeepLinkConsumed
        )
    }
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle(
        initialValue = AppliedThemeState.mode
    )
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }
    LaunchedEffect(Unit) {
        onContentReady()
    }
    FodmapGuideTheme(darkTheme = darkTheme) {
        AppLocaleHost(content = content)
    }
}
