package com.intolerance.tracker.ui.common

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Every string key in English must exist in French, and the reverse. Unit tests run from app/. */
class StringParityTest {

    private fun keys(path: String): Set<String> =
        STRING_NAME.findAll(File(path).readText()).map { it.groupValues[1] }.toSet()

    @Test
    fun englishAndFrenchHaveSameStringKeys() {
        val en = keys("src/main/res/values/strings.xml")
        val fr = keys("src/main/res/values-fr/strings.xml")
        val missingInFrench = en - fr
        val missingInEnglish = fr - en
        assertTrue(
            "Missing in French: $missingInFrench; missing in English: $missingInEnglish",
            missingInFrench.isEmpty() && missingInEnglish.isEmpty()
        )
    }

    private companion object {
        val STRING_NAME = Regex("<string name=\"([^\"]+)\"")
    }
}
