package com.intolerance.tracker.ui.locale

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.intolerance.tracker.data.preferences.AppLanguage

object LocaleHelper {
    fun apply(language: AppLanguage) {
        val before = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        val tag = language.toLanguageTag()
        if (language == AppLanguage.ENGLISH && before.isEmpty()) {
            // AppCompat treats the first en-US set as "app default" (empty override) when
            // the system locale is not English. Seed a non-default locale so en-US persists.
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("fr-FR"))
        }
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }
}
