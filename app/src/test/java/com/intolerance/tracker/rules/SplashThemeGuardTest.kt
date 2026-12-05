package com.intolerance.tracker.rules

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The splash keeps coming back dark in light mode when the in-app theme stops reaching Android.
 * These source checks fail as soon as one of the links is removed. Unit tests run from app/.
 */
class SplashThemeGuardTest {

    private fun read(path: String): String =
        File("src/main/java/com/intolerance/tracker/$path").readText()

    @Test
    fun applyThemeModeSetsBothNightModes() {
        val body = read("ui/theme/ThemeHost.kt")
            .substringAfter("fun applyThemeMode(")
            .substringBefore("class ThemeViewModel")
        assertTrue("AppCompat night mode is no longer set", "AppCompatDelegate.setDefaultNightMode(" in body)
        assertTrue("Android 12+ splash night mode is no longer set", "setApplicationNightMode(" in body)
    }

    @Test
    fun themeIsAppliedAtStartupAndOnChange() {
        assertTrue("applyThemeMode(theme, this)" in read("FodmapGuideApp.kt"))
        val viewModel = read("ui/theme/ThemeHost.kt").substringAfter("fun setThemeMode(")
        assertTrue("applyThemeMode(mode, context)" in viewModel)
    }
}
