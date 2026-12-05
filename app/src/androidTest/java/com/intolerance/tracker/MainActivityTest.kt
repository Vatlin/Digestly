package com.intolerance.tracker

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun diaryTabIsDisplayed() {
        // The screen title says "Diary" too; only the tab is selectable.
        composeRule.onNode(hasText("Diary") and isSelectable()).assertExists()
    }
}
