package com.intolerance.tracker.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * English and French resources must stay in step: same string and plural keys, same format
 * arguments, and the plural quantities each language needs. Unit tests run from app/.
 */
class StringParityTest {

    private fun read(path: String): String = File(path).readText()

    private fun strings(xml: String): Map<String, String> =
        STRING.findAll(xml).associate { it.groupValues[1] to it.groupValues[2] }

    /** Plural name to its items, as quantity to text. */
    private fun plurals(xml: String): Map<String, Map<String, String>> =
        PLURALS.findAll(xml).associate { block ->
            block.groupValues[1] to ITEM.findAll(block.groupValues[2])
                .associate { it.groupValues[1] to it.groupValues[2] }
        }

    private fun args(text: String): Set<String> =
        FORMAT_ARG.findAll(text).map { it.value }.toSet()

    private val en = read("src/main/res/values/strings.xml")
    private val fr = read("src/main/res/values-fr/strings.xml")

    @Test
    fun englishAndFrenchHaveSameStringKeys() {
        val enKeys = strings(en).keys
        val frKeys = strings(fr).keys
        assertTrue(
            "Missing in French: ${enKeys - frKeys}; missing in English: ${frKeys - enKeys}",
            enKeys == frKeys
        )
    }

    @Test
    fun englishAndFrenchHaveSamePluralKeys() {
        val enKeys = plurals(en).keys
        val frKeys = plurals(fr).keys
        assertTrue(
            "Plurals missing in French: ${enKeys - frKeys}; missing in English: ${frKeys - enKeys}",
            enKeys == frKeys
        )
    }

    @Test
    fun stringsUseTheSameFormatArguments() {
        val enStrings = strings(en)
        val frStrings = strings(fr)
        val mismatched = enStrings.keys.intersect(frStrings.keys)
            .filter { args(enStrings.getValue(it)) != args(frStrings.getValue(it)) }
        assertTrue("Format arguments differ for: $mismatched", mismatched.isEmpty())
    }

    @Test
    fun pluralsUseTheSameFormatArguments() {
        val enPlurals = plurals(en)
        val frPlurals = plurals(fr)
        val mismatched = enPlurals.keys.intersect(frPlurals.keys).filter { key ->
            val enArgs = enPlurals.getValue(key).values.flatMap { args(it) }.toSet()
            val frArgs = frPlurals.getValue(key).values.flatMap { args(it) }.toSet()
            enArgs != frArgs
        }
        assertTrue("Plural format arguments differ for: $mismatched", mismatched.isEmpty())
    }

    @Test
    fun pluralsDefineTheQuantitiesEachLanguageNeeds() {
        // English: one/other. French: one/many/other (Android lint requires "many" for fr).
        val missingEn = plurals(en).filterValues { !it.keys.containsAll(listOf("one", "other")) }.keys
        val missingFr = plurals(fr).filterValues { !it.keys.containsAll(listOf("one", "many", "other")) }.keys
        assertEquals("English plurals missing quantities: $missingEn", emptySet<String>(), missingEn)
        assertEquals("French plurals missing quantities: $missingFr", emptySet<String>(), missingFr)
    }

    private companion object {
        val STRING = Regex("<string name=\"([^\"]+)\"[^>]*>(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
        val PLURALS = Regex("<plurals name=\"([^\"]+)\">(.*?)</plurals>", RegexOption.DOT_MATCHES_ALL)
        val ITEM = Regex("<item quantity=\"([^\"]+)\">(.*?)</item>", RegexOption.DOT_MATCHES_ALL)
        val FORMAT_ARG = Regex("%\\d+\\$[sdf]")
    }
}
