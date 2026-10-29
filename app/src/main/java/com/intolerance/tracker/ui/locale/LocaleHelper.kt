package com.intolerance.tracker.ui.locale

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.intolerance.tracker.data.preferences.AppLanguage
import java.util.Locale

object LocaleHelper {
    /**
     * Compose reads strings through [LocaleContextWrapper], but everything else (application-context
     * strings in repositories/notifications, `Locale.getDefault()` date formats) follows the process
     * locale, which otherwise stays on the system language. The framework resets that default to the
     * system locale whenever it applies a configuration, so call this again after each such change.
     */
    fun applyProcessLocale(app: Context, language: AppLanguage) {
        Locale.setDefault(Locale.forLanguageTag(language.toLanguageTag()))
        (app.applicationContext as? LocaleAwareApplication)?.applyLanguage(language)
    }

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
