package com.intolerance.tracker

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.intolerance.tracker.data.csv.DiaryCsvFormat
import com.intolerance.tracker.data.local.entity.MealType
import com.intolerance.tracker.data.repository.ImportException
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ImportRepositoryTest {
    private lateinit var env: TestEnvironment
    private lateinit var file: File

    @Before
    fun setUp() {
        env = TestEnvironment()
        env.seedIngredients()
        file = File(env.context.cacheDir, "import_test.csv")
    }

    @After
    fun tearDown() {
        file.delete()
        env.close()
    }

    private fun csv(vararg lines: String): Uri {
        file.writeText(lines.joinToString("\n") + "\n")
        return Uri.fromFile(file)
    }

    private fun outcomeSection(vararg rows: List<String>) = arrayOf(
        DiaryCsvFormat.VERSION_HEADER, "", DiaryCsvFormat.SECTION_OUTCOMES,
        DiaryCsvFormat.formatCsvRow(DiaryCsvFormat.OUTCOME_HEADERS_V2)
    ) + rows.map { DiaryCsvFormat.formatCsvRow(it) }

    private fun import(uri: Uri, replace: Boolean = false) =
        runBlocking { env.importer.importCsv(uri, replace) }

    private fun mealCount() = runBlocking { env.db.mealDao().getMealsInRange(0, Long.MAX_VALUE).size }

    @Test
    fun outOfRangeGasAndBristolValues_areDroppedNotStored() {
        import(csv(*outcomeSection(listOf("1", "1000", "x", "0", "9", "COMBINED", ""))))

        val outcome = runBlocking { env.db.outcomeDao().getInRange(0, Long.MAX_VALUE) }.single()
        assertNull(outcome.gasLevel)
        assertNull(outcome.bristolType)
    }

    @Test
    fun unknownFodmapStep_fallsBackToNotStarted() {
        val row = DiaryCsvFormat.formatCsvRow(
            listOf("NOT_A_STEP", "", "false", "false", "false", "UNKNOWN", "UNKNOWN", "UNKNOWN", "UNKNOWN", "UNKNOWN", "UNKNOWN", "")
        )
        val result = import(
            csv(DiaryCsvFormat.VERSION_HEADER, "", DiaryCsvFormat.SECTION_FODMAP, DiaryCsvFormat.formatCsvRow(DiaryCsvFormat.FODMAP_HEADERS), row)
        )

        assertTrue(result.fodmapImported)
        assertEquals("NOT_STARTED", runBlocking { env.db.fodmapDao().getProgress() }?.currentStep)
    }

    @Test
    fun progressOnlyFile_inReplaceMode_keepsTheExistingDiary() {
        val apple = runBlocking { env.ingredients.getByExternalId("apple") }!!
        runBlocking { env.diary.logMeal(1_000L, MealType.LUNCH, listOf(apple.id)) }
        val row = DiaryCsvFormat.formatCsvRow(
            listOf("STEP1_RESTRICTION", "", "true", "true", "true", "UNKNOWN", "UNKNOWN", "UNKNOWN", "UNKNOWN", "UNKNOWN", "UNKNOWN", "")
        )

        val result = import(
            csv(DiaryCsvFormat.VERSION_HEADER, "", DiaryCsvFormat.SECTION_FODMAP, DiaryCsvFormat.formatCsvRow(DiaryCsvFormat.FODMAP_HEADERS), row),
            replace = true
        )

        assertTrue(result.fodmapImported)
        assertEquals(1, mealCount())
    }

    @Test
    fun fileWithNoUsableRows_isRejectedAndLeavesTheDiaryAlone() {
        val apple = runBlocking { env.ingredients.getByExternalId("apple") }!!
        runBlocking { env.diary.logMeal(1_000L, MealType.LUNCH, listOf(apple.id)) }

        try {
            import(csv(*outcomeSection(listOf("not-an-id", "1000", "x", "2", "4", "COMBINED", ""))), replace = true)
            fail("Expected ImportException")
        } catch (_: ImportException) {
            // expected
        }
        assertEquals(1, mealCount())
    }

    @Test
    fun oversizedFile_isRejectedWhileReading() {
        file.bufferedWriter().use { writer ->
            val chunk = "a".repeat(1_000_000)
            repeat(21) { writer.write(chunk) }
        }

        try {
            import(Uri.fromFile(file))
            fail("Expected ImportException")
        } catch (_: ImportException) {
            // expected
        }
    }

    @Test
    fun mealNotes_withNewlinesDelimitersAndAGuardedFormula_roundTrip() {
        val ingredients = DiaryCsvFormat.encodeIngredientEntry("apple", "Apple", "half; with | bar")
        val row = DiaryCsvFormat.formatCsvRow(
            listOf("1", "5000", "x", "LUNCH", "line1\nline2; a|b", ingredients)
        )
        import(
            csv(
                DiaryCsvFormat.VERSION_HEADER, "", DiaryCsvFormat.SECTION_MEALS,
                DiaryCsvFormat.formatCsvRow(DiaryCsvFormat.MEAL_HEADERS_V2), row
            )
        )

        val meal = runBlocking { env.db.mealDao().getMealsInRange(0, Long.MAX_VALUE) }.single()
        assertEquals("line1\nline2; a|b", meal.notes)
        val link = runBlocking { env.db.mealDao().getIngredientsForMeal(meal.id) }.single()
        assertEquals("half; with | bar", link.quantityNote)
    }
}
