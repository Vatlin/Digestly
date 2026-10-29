package com.intolerance.tracker.ui.locale

import com.intolerance.tracker.data.preferences.AppLanguage

/** Application whose own resources (used by `@ApplicationContext` consumers) follow the in-app language. */
interface LocaleAwareApplication {
    fun applyLanguage(language: AppLanguage)
}
