package com.intolerance.tracker.ui.locale

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import com.intolerance.tracker.data.preferences.AppLanguage
import java.util.Locale

/**
 * Keeps the Activity as the base context (so navigation/Hilt keep working) while
 * serving localized resources for Compose string lookups.
 */
internal class LocaleContextWrapper(
    base: Context,
    language: AppLanguage
) : ContextWrapper(base) {
    private val localizedContext = base.createConfigurationContext(
        Configuration(base.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(language.toLanguageTag()))
        }
    )

    override fun getResources() = localizedContext.resources

    override fun getAssets() = localizedContext.assets

    override fun getApplicationContext(): Context {
        val app = super.getApplicationContext()
        return if (app === baseContext) this else app
    }
}

internal fun Context.findActivityContext(): Context {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is android.app.Activity) return current
        current = current.baseContext
    }
    return this
}
