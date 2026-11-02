package com.intolerance.tracker.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Unit tests run with the module directory (app/) as working directory. */
class AliasAssetTest {

    private fun ingredientIds(path: String): Set<String> {
        val array: JSONArray = JSONObject(File(path).readText()).getJSONArray("ingredients")
        return (0 until array.length()).map { array.getJSONObject(it).getString("id") }.toSet()
    }

    @Test
    fun everyAliasTargetExists() {
        val ids = ingredientIds("src/main/assets/ingredients.json")
        val aliases = JSONObject(
            File("src/main/assets/migrations/ingredient_external_id_aliases_v11.json").readText()
        ).getJSONObject("aliases")
        val missing = aliases.keys().asSequence()
            .filter { aliases.getString(it) !in ids }
            .toList()
        assertTrue("Dangling alias targets: $missing", missing.isEmpty())
    }

    @Test
    fun englishAndFrenchHaveSameIngredientIds() {
        val en = ingredientIds("src/main/assets/ingredients.json")
        val fr = ingredientIds("src/main/assets/locales/fr/ingredients.json")
        assertEquals(en, fr)
    }
}
