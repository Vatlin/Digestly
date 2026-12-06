package com.intolerance.tracker.ui.startup

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIntroRuleTest {

    @Test
    fun shownOnceReadyAndLanguageChosen() {
        assertTrue(shouldShowAppIntro(isReady = true, languagePromptPending = false, appIntroPending = true))
    }

    @Test
    fun waitsForStartup() {
        assertFalse(shouldShowAppIntro(isReady = false, languagePromptPending = false, appIntroPending = true))
    }

    @Test
    fun waitsForLanguageChoice() {
        assertFalse(shouldShowAppIntro(isReady = true, languagePromptPending = true, appIntroPending = true))
    }

    @Test
    fun hiddenOnceFinishedOrForExistingInstalls() {
        assertFalse(shouldShowAppIntro(isReady = true, languagePromptPending = false, appIntroPending = false))
    }
}
