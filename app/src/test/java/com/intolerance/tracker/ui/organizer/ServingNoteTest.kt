package com.intolerance.tracker.ui.organizer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ServingNoteTest {

    @Test
    fun plainNote_isNotParsed() {
        assertNull(parseServingPortions("1 cup"))
        assertNull(parseServingPortions(""))
    }

    @Test
    fun levelAndGroup_areParsed() {
        assertEquals(
            listOf(ServingPortion("3 spears", "MODERATE", listOf("fructans"))),
            parseServingPortions("3 spears (MODERATE fructans)")
        )
    }

    @Test
    fun drinkContext_isDropped() {
        assertEquals(
            listOf(ServingPortion("1 cup", "LOW", emptyList())),
            parseServingPortions("1 cup (LOW drink)")
        )
    }

    @Test
    fun groupWithoutLevel_isParsed() {
        assertEquals(
            listOf(ServingPortion("1 tablespoon", null, listOf("lactose"))),
            parseServingPortions("1 tablespoon (lactose)")
        )
    }

    @Test
    fun sameAmountAndLevel_mergeGroups() {
        assertEquals(
            listOf(
                ServingPortion("1/4 cup", "MODERATE", listOf("fructans")),
                ServingPortion("up to 1/2 cup", "MODERATE", listOf("gos"))
            ),
            parseServingPortions("1/4 cup (MODERATE fructans); up to 1/2 cup (MODERATE); up to 1/2 cup (MODERATE gos)")
        )
        assertEquals(
            listOf(ServingPortion("up to 3 fresh", "MODERATE", listOf("excess_fructose"))),
            parseServingPortions("up to 3 fresh (MODERATE excess_fructose); up to 3 fresh (MODERATE)")
        )
    }

    @Test
    fun frenchAmounts_translateKnownWordsOnly() {
        assertEquals("jusqu'à ¼ tasse", localizeAmountFr("up to ¼ cup"))
        assertEquals("3 pointes", localizeAmountFr("3 spears"))
        assertEquals("1 c. à soupe", localizeAmountFr("1 tablespoon"))
        assertEquals("10 noix", localizeAmountFr("10 noix"))
    }

    @Test
    fun shippedServingNotes_withParentheses_allParse() {
        val file = File("src/main/assets/ingredients.json")
        val notes = Regex("\"servingNote\"\\s*:\\s*\"([^\"]*)\"")
            .findAll(file.readText(Charsets.UTF_8))
            .map { it.groupValues[1] }
            .filter { it.contains('(') }
            .toList()
        assertTrue("expected the marker notes to be present", notes.size >= 20)
        notes.forEach { note ->
            assertNotNull("note did not parse: $note", parseServingPortions(note))
        }
    }

    @Test
    fun malformedNote_fallsBackToNull() {
        assertNull(parseServingPortions("1 cup (MODERATE fructans) extra"))
        assertNull(parseServingPortions("1 cup; 2 cups (LOW)"))
        assertNull(parseServingPortions("(LOW)"))
    }
}
