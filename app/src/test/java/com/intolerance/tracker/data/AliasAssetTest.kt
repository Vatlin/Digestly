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
    fun intentionalDropsAreNotAliasedAndNotCurrentIds() {
        val ids = ingredientIds("src/main/assets/ingredients.json")
        val root = JSONObject(
            File("src/main/assets/migrations/ingredient_external_id_aliases_v11.json").readText()
        )
        val aliases = root.getJSONObject("aliases")
        val drops = root.getJSONArray("intentionalDrops")
        val bad = (0 until drops.length()).map { drops.getString(it) }
            .filter { it in ids || aliases.has(it) }
        assertTrue("Intentional drops that now exist or are aliased: $bad", bad.isEmpty())
    }

    @Test
    fun everyReleasedIdResolvesOrIsAnIntentionalDrop() {
        val current = ingredientIds("src/main/assets/ingredients.json")
        val root = JSONObject(
            File("src/main/assets/migrations/ingredient_external_id_aliases_v11.json").readText()
        )
        val aliases = root.getJSONObject("aliases")
        val drops = root.getJSONArray("intentionalDrops")
        val allowed = (0 until drops.length()).map { drops.getString(it) }.toSet()
        val released = releasedIdsSnapshot()
        val orphaned = released.filter { it !in current && !aliases.has(it) && it !in allowed }
        assertTrue("Released ids with no alias and not allow-listed: $orphaned", orphaned.isEmpty())
    }

    /** Ids shipped in v1.0.1-1.0.3 (commit 6086e21 asset), kept in src/test/resources. */
    private fun releasedIdsSnapshot(): Set<String> {
        val array = JSONArray(File("src/test/resources/released_ingredient_ids.json").readText())
        return (0 until array.length()).map { array.getString(it) }.toSet()
    }

    /** Guards ids added after v1.0.3: removing one needs an alias or an intentional drop. */
    @Test
    fun everySeedVersion20IdStillResolves() {
        val current = ingredientIds("src/main/assets/ingredients.json")
        val root = JSONObject(
            File("src/main/assets/migrations/ingredient_external_id_aliases_v11.json").readText()
        )
        val aliases = root.getJSONObject("aliases")
        val drops = root.getJSONArray("intentionalDrops")
        val allowed = (0 until drops.length()).map { drops.getString(it) }.toSet()
        val snapshot = JSONArray(File("src/test/resources/current_ingredient_ids.json").readText())
        val orphaned = (0 until snapshot.length()).map { snapshot.getString(it) }
            .filter { it !in current && !aliases.has(it) && it !in allowed }
        assertTrue("Ids with no alias and not allow-listed: $orphaned", orphaned.isEmpty())
    }

    @Test
    fun englishAndFrenchHaveSameIngredientIds() {
        val en = ingredientIds("src/main/assets/ingredients.json")
        val fr = ingredientIds("src/main/assets/locales/fr/ingredients.json")
        assertEquals(en, fr)
    }
}
