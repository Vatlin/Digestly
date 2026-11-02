@file:Suppress("SpellCheckingInspection")

package com.intolerance.tracker.data.csv

import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.data.local.entity.FodmapTolerance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiaryCsvTest {

    @Test
    fun escapeCsvField_roundTripsThroughParse() {
        val values = listOf(
            "plain",
            "has,comma",
            "has\"quote",
            "has;semicolon",
            "multi\nline",
            "all,\";mixed\""
        )
        for (value in values) {
            val line = DiaryCsvFormat.formatCsvRow(listOf(value))
            val parsed = DiaryCsvFormat.parseCsvLine(line)
            assertEquals(value, parsed.single())
        }
    }

    @Test
    fun parseCsvLine_handlesMultipleFields() {
        val line = DiaryCsvFormat.formatCsvRow(
            listOf("1", "1717654320000", """note with "quotes"""", "BREAKFAST")
        )
        val fields = DiaryCsvFormat.parseCsvLine(line)
        assertEquals(4, fields.size)
        assertEquals("1", fields[0])
        assertEquals("1717654320000", fields[1])
        assertEquals("note with \"quotes\"", fields[2])
        assertEquals("BREAKFAST", fields[3])
    }

    @Test
    fun detectSection_supportsV2AndLegacyMarkers() {
        assertEquals(DiaryCsvFormat.Section.MEALS, DiaryCsvFormat.detectSection("[MEALS]"))
        assertEquals(DiaryCsvFormat.Section.MEALS, DiaryCsvFormat.detectSection("=== MEALS ==="))
        assertEquals(DiaryCsvFormat.Section.MEALS, DiaryCsvFormat.detectSection("=== REPAS ==="))
        assertEquals(DiaryCsvFormat.Section.OUTCOMES, DiaryCsvFormat.detectSection("[OUTCOMES]"))
        assertEquals(DiaryCsvFormat.Section.OUTCOMES, DiaryCsvFormat.detectSection("=== SYMPTÔMES ==="))
        assertEquals(DiaryCsvFormat.Section.FODMAP_PROGRESS, DiaryCsvFormat.detectSection("[FODMAP_PROGRESS]"))
        assertNull(DiaryCsvFormat.detectSection("random line"))
    }

    @Test
    fun parseIngredientEntries_v2TripletFormat() {
        val raw = "apple_low|Apple|1 medium;custom_1|Soup|1 bowl"
        val entries = DiaryCsvFormat.parseIngredientEntries(raw)
        assertEquals(2, entries.size)
        assertEquals("apple_low", entries[0].externalId)
        assertEquals("Apple", entries[0].name)
        assertEquals("1 medium", entries[0].quantityNote)
        assertEquals("custom_1", entries[1].externalId)
        assertEquals("Soup", entries[1].name)
        assertEquals("1 bowl", entries[1].quantityNote)
    }

    @Test
    fun parseIngredientEntries_legacyNameOnly() {
        val raw = "Apple;Bread;Milk"
        val entries = DiaryCsvFormat.parseIngredientEntries(raw)
        assertEquals(3, entries.size)
        assertEquals("Apple", entries[0].name)
        assertEquals("", entries[0].externalId)
        assertEquals("Bread", entries[1].name)
        assertEquals("Milk", entries[2].name)
    }

    @Test
    fun encodeIngredientEntry_matchesParseFormat() {
        val encoded = DiaryCsvFormat.encodeIngredientEntry("ext_1", "Tomato", "2 slices")
        val parsed = DiaryCsvFormat.parseIngredientEntries(encoded).single()
        assertEquals("ext_1", parsed.externalId)
        assertEquals("Tomato", parsed.name)
        assertEquals("2 slices", parsed.quantityNote)
    }

    @Test
    fun parseV2SampleFile() {
        val content = """
            # fodmap_guide_export version=2

            [MEALS]
            id,timestamp_epoch,timestamp,meal_type,notes,ingredients
            1,1717654320000,2024-06-06 10:32,BREAKFAST,"felt fine","apple_low|Apple|1 medium"

            [OUTCOMES]
            id,timestamp_epoch,timestamp,gas,bristol,mode,notes
            2,1717660000000,2024-06-06 12:06,2,4,COMBINED,"mild gas"

            [FODMAP_PROGRESS]
            step,started_at,onboarding_completed,eligibility_passed,first_line_completed,lactose_tolerance,excess_fructose_tolerance,sorbitol_tolerance,mannitol_tolerance,gos_tolerance,fructans_tolerance,last_retest_reminder_at
            STEP1_RESTRICTION,1717600000000,true,true,false,UNKNOWN,TOLERATED,LIMIT,UNKNOWN,AVOID,UNKNOWN,
        """.trimIndent()

        var section: DiaryCsvFormat.Section? = null
        var mealFields: List<String>? = null
        var outcomeFields: List<String>? = null
        var fodmapFields: List<String>? = null

        content.lineSequence().forEach { line ->
            if (DiaryCsvFormat.shouldSkipLine(line)) return@forEach
            DiaryCsvFormat.detectSection(line)?.let {
                section = it
                return@forEach
            }
            if (DiaryCsvFormat.isHeaderRow(line)) return@forEach
            val fields = DiaryCsvFormat.parseCsvLine(line)
            when (section) {
                DiaryCsvFormat.Section.MEALS -> mealFields = fields
                DiaryCsvFormat.Section.OUTCOMES -> outcomeFields = fields
                DiaryCsvFormat.Section.FODMAP_PROGRESS -> fodmapFields = fields
                else -> Unit
            }
        }

        val meals = requireNotNull(mealFields)
        assertEquals("1", meals[0])
        assertEquals("1717654320000", meals[1])
        val ingredients = DiaryCsvFormat.parseIngredientEntries(meals[5])
        assertEquals("Apple", ingredients.single().name)

        val outcomes = requireNotNull(outcomeFields)
        assertEquals("2", outcomes[0])
        assertEquals("COMBINED", outcomes[5])

        val fodmap = requireNotNull(fodmapFields)
        assertEquals(FodmapStep.STEP1_RESTRICTION.name, fodmap[0])
        assertEquals(FodmapTolerance.TOLERATED.name, fodmap[6])
    }

    @Test
    fun parseLegacyV1SampleFile() {
        val content = """
            === MEALS ===
            id,timestamp,meal_type,notes,ingredients
            5,2024-06-06 10:32,BREAKFAST,"note","Apple;Bread"

            === OUTCOMES ===
            id,timestamp,gas,bristol,mode,notes
            6,2024-06-06 12:06,2,4,COMBINED,"mild"
        """.trimIndent()

        var section: DiaryCsvFormat.Section? = null
        var headers: List<String> = emptyList()
        val mealRows = mutableListOf<List<String>>()

        content.lineSequence().forEach { line ->
            if (DiaryCsvFormat.shouldSkipLine(line)) return@forEach
            DiaryCsvFormat.detectSection(line)?.let {
                section = it
                headers = emptyList()
                return@forEach
            }
            if (DiaryCsvFormat.isHeaderRow(line)) {
                headers = DiaryCsvFormat.parseCsvLine(line)
                return@forEach
            }
            if (section == DiaryCsvFormat.Section.MEALS && headers.isNotEmpty()) {
                mealRows.add(DiaryCsvFormat.parseCsvLine(line))
            }
        }

        assertEquals(1, mealRows.size)
        assertTrue(DiaryCsvFormat.isMealRowV2(headers).not())
        val ingredients = DiaryCsvFormat.parseIngredientEntries(mealRows[0][4])
        assertEquals(listOf("Apple", "Bread"), ingredients.map { it.name })
    }

    @Test
    fun splitRecords_keepsMultilineNoteInOneRecord() {
        val row = DiaryCsvFormat.formatCsvRow(listOf("1", "2", "x", "LUNCH", "line1\nline2", ""))
        val records = DiaryCsvFormat.splitRecords(row + "\n")
        assertEquals(1, records.size)
        assertEquals("line1\nline2", DiaryCsvFormat.parseCsvLine(records[0])[4])
    }

    @Test
    fun encodeIngredientEntry_escapesDelimitersRoundTrip() {
        val encoded = DiaryCsvFormat.encodeIngredientEntry("x", "A;B|C", "1%")
        val parsed = DiaryCsvFormat.parseIngredientEntries(encoded).single()
        assertEquals("x", parsed.externalId)
        assertEquals("A;B|C", parsed.name)
        assertEquals("1%", parsed.quantityNote)
    }

    @Test
    fun guardFormula_roundTripsAndLeavesPlainText() {
        assertEquals("=SUM(A1)", DiaryCsvFormat.unguardFormula(DiaryCsvFormat.guardFormula("=SUM(A1)")))
        assertEquals("hello", DiaryCsvFormat.guardFormula("hello"))
    }

    @Test
    fun guardFormula_preservesUserTypedLeadingQuote() {
        for (value in listOf("'=x", "''+1", "'@a", "'hello", "'", "\t=x", "plain")) {
            assertEquals(value, DiaryCsvFormat.unguardFormula(DiaryCsvFormat.guardFormula(value)))
        }
        assertEquals("''=x", DiaryCsvFormat.guardFormula("'=x"))
    }
}
