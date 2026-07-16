package com.intolerance.tracker.ui.locale

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.preferences.AppLanguage
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.FodmapRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LocaleViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val ingredientRepository: IngredientRepository,
    private val fodmapRepository: FodmapRepository
) : ViewModel() {
    val appLanguage = settingsRepository.appLanguage

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            val current = settingsRepository.getAppLanguage()
            if (current == language) {
                return@launch
            }
            settingsRepository.setAppLanguage(language)
            AppLocaleState.language = language
            ingredientRepository.refreshBundledLocale(language)
            fodmapRepository.clearLocaleCache()
        }
    }
}
