package com.intolerance.tracker.ui.startup

/** The intro waits for startup and for the language choice, so it is shown in that language. */
fun shouldShowAppIntro(
    isReady: Boolean,
    languagePromptPending: Boolean,
    appIntroPending: Boolean
): Boolean = isReady && !languagePromptPending && appIntroPending
