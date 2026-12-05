package com.intolerance.tracker.ui.locale

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intolerance.tracker.data.preferences.AppLanguage

object AppLocaleState {
    @Volatile
    var language: AppLanguage = AppLanguage.ENGLISH
}

@Composable
fun AppLocaleProvider(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current.findActivityContext()
    val localizedContext = remember(language, baseContext) {
        LocaleContextWrapper(baseContext, language)
    }
    SideEffect { (baseContext as? Activity)?.applyResourcesLocale(language) }
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration
    ) {
        content()
    }
}

@Composable
fun AppLocaleHost(
    viewModel: LocaleViewModel = hiltViewModel(),
    content: @Composable () -> Unit
) {
    val language by viewModel.appLanguage.collectAsStateWithLifecycle(
        initialValue = AppLocaleState.language
    )
    AppLocaleProvider(language = language, content = content)
}
