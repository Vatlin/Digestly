package com.intolerance.tracker.data.repository

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import com.intolerance.tracker.data.local.AppDatabase
import com.intolerance.tracker.data.local.dao.IngredientDao
import com.intolerance.tracker.data.local.dao.MealDao
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.model.FoodChartItem
import com.intolerance.tracker.data.model.IngredientAsset
import com.intolerance.tracker.data.preferences.AppLanguage
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.domain.search.foldForSearch
import com.intolerance.tracker.domain.search.matchesSearch
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IngredientRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val ingredientDao: IngredientDao,
    private val mealDao: MealDao,
    private val settingsRepository: SettingsRepository,
    private val database: AppDatabase
) {
    val allIngredients: Flow<List<IngredientEntity>> = ingredientDao.observeAll()
    val favorites: Flow<List<IngredientEntity>> = ingredientDao.observeFavorites()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val storedVersion = settingsRepository.getIngredientSeedVersion()
        val ingredientCount = ingredientDao.count()
        if (storedVersion == INGREDIENT_SEED_VERSION && ingredientCount > 0) return@withContext

        // v6 was orphan-link repair only (same asset generation). Newer bumps replace bundled rows.
        if (storedVersion == 6 && INGREDIENT_SEED_VERSION == 6) {
            database.withTransaction { recoverOrphanLinksFromV5Order() }
            settingsRepository.setIngredientSeedVersion(INGREDIENT_SEED_VERSION)
            return@withContext
        }

        // Both assets are read before any write: a broken asset must abort the reseed, not drop links.
        val bundled = loadBundledEntities()
        val aliasAsset = loadExternalIdAliases()
        database.withTransaction {
            if (storedVersion == 6) {
                recoverOrphanLinksFromV5Order()
            }
            mealDao.deleteOrphanMealIngredients()
            val existing = ingredientDao.observeAll().first()
            val oldIdToExternal = existing.associate { it.id to it.externalId }
            val favoriteExternalIds = existing
                .filter { it.isFavorite && !it.isCustom }
                .map { it.externalId }
            if (ingredientCount > 0) {
                ingredientDao.deleteBundled()
            }
            ingredientDao.insertAll(bundled)
            if (favoriteExternalIds.isNotEmpty()) {
                ingredientDao.setFavoritesByExternalId(favoriteExternalIds)
            }
            val newExternalToId = ingredientDao.observeAll().first()
                .associate { it.externalId to it.id }
            remapMealIngredientIds(oldIdToExternal, newExternalToId, aliasAsset.aliases, aliasAsset.intentionalDrops)
        }

        settingsRepository.setIngredientSeedVersion(INGREDIENT_SEED_VERSION)
    }

    private suspend fun loadBundledEntities(): List<IngredientEntity> {
        val language = settingsRepository.getAppLanguage()
        val json = context.assets.open(assetPathFor(language)).bufferedReader().use { it.readText() }
        val array = JSONObject(json).getJSONArray("ingredients")
        return (0 until array.length()).map { i ->
            IngredientAsset.fromJson(array.getJSONObject(i)).toEntity()
        }
    }

    /**
     * Repair meals broken by seed v6 delete+reinsert (Room PKs changed; links kept old ids).
     * v5 bundled rows were inserted in asset order with ids 1..183.
     */
    private suspend fun recoverOrphanLinksFromV5Order() {
        val orderJson = context.assets.open(V5_ID_ORDER_ASSET).bufferedReader().use { it.readText() }
        val order = JSONArray(orderJson)
        val oldIdToExternal = (0 until order.length()).associate { i ->
            (i + 1).toLong() to order.getString(i)
        }
        val newExternalToId = ingredientDao.observeAll().first()
            .associate { it.externalId to it.id }
        remapMealIngredientIds(oldIdToExternal, newExternalToId, emptyMap(), emptySet())
    }

    private suspend fun remapMealIngredientIds(
        oldIdToExternal: Map<Long, String>,
        newExternalToId: Map<String, Long>,
        externalAliases: Map<String, String>,
        intentionalDrops: Set<String>
    ) {
        if (oldIdToExternal.isEmpty()) return
        for ((oldId, externalId) in oldIdToExternal) {
            val resolvedExternal = resolveExternalId(externalId, newExternalToId, externalAliases)
            val newId = resolvedExternal?.let { newExternalToId[it] }
            when {
                newId == null -> dropMealLinks(oldId, externalId, externalId in intentionalDrops)
                newId != oldId -> repointMealLinks(oldId, newId)
            }
        }
    }

    private suspend fun dropMealLinks(oldId: Long, externalId: String, retired: Boolean) {
        val reason = if (retired) "retired" else "UNMAPPED"
        Log.w(TAG, "Dropping meal links for $reason ingredient '$externalId'")
        mealDao.deleteMealIngredientsByIngredientId(oldId)
    }

    private suspend fun repointMealLinks(oldId: Long, newId: Long) {
        for (link in mealDao.getMealsWithIngredient(oldId)) {
            val alreadyHasNew = mealDao.getIngredientsForMeal(link.mealId).any { it.ingredientId == newId }
            if (alreadyHasNew) {
                mealDao.deleteMealIngredient(link.mealId, oldId)
            } else {
                mealDao.remapMealIngredient(link.mealId, oldId, newId)
            }
        }
    }

    private fun resolveExternalId(
        externalId: String,
        newExternalToId: Map<String, Long>,
        externalAliases: Map<String, String>
    ): String? {
        if (newExternalToId.containsKey(externalId)) return externalId
        var current = externalId
        val visited = mutableSetOf<String>()
        while (visited.add(current)) {
            val aliased = externalAliases[current] ?: return null
            if (newExternalToId.containsKey(aliased)) return aliased
            current = aliased
        }
        return null
    }

    private class AliasAsset(val aliases: Map<String, String>, val intentionalDrops: Set<String>)

    /** Throws when the asset is missing or malformed so the reseed aborts before touching data. */
    private fun loadExternalIdAliases(): AliasAsset {
        val json = context.assets.open(V11_ALIAS_ASSET).bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        val aliases = root.getJSONObject("aliases")
        val out = mutableMapOf<String, String>()
        val keys = aliases.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = aliases.getString(key).trim()
            if (value.isNotEmpty()) {
                out[key.trim()] = value
            }
        }
        val drops = root.optJSONArray("intentionalDrops")
        val dropped = (0 until (drops?.length() ?: 0)).map { drops!!.getString(it) }.toSet()
        return AliasAsset(out, dropped)
    }

    suspend fun search(query: String, limit: Int = 50): List<IngredientEntity> =
        searchFilteredAll(query).take(limit)

    suspend fun searchFiltered(
        query: String,
        category: String? = null,
        lowOnly: Boolean = false,
        limit: Int = 100
    ): List<IngredientEntity> = searchFilteredAll(query, category, lowOnly).take(limit)

    /**
     * Matching happens here rather than in SQL, which cannot ignore accents or ligatures.
     * An exact name comes first so that a result limit can never cut it off.
     */
    suspend fun searchFilteredAll(
        query: String,
        category: String? = null,
        lowOnly: Boolean = false
    ): List<IngredientEntity> {
        val rows = ingredientDao.getFiltered(category.orEmpty(), if (lowOnly) 1 else 0)
        val wanted = foldForSearch(query.trim())
        val collator = Collator.getInstance(Locale.FRENCH)
        return rows
            .filter { matchesSearch(query, it.name, it.synonyms) }
            .sortedWith(
                compareBy<IngredientEntity> { foldForSearch(it.name) != wanted }
                    .thenComparator { a, b -> collator.compare(a.name, b.name) }
            )
    }

    suspend fun getLowFavorites(): List<IngredientEntity> =
        favorites.first().filter { it.fodmapLevel == "LOW" }

    suspend fun getRecentIngredients(limit: Int = 12): List<IngredientEntity> =
        mealDao.getRecentIngredients(limit)

    suspend fun getById(id: Long): IngredientEntity? = ingredientDao.getById(id)

    suspend fun getByIds(ids: List<Long>): List<IngredientEntity> =
        if (ids.isEmpty()) emptyList() else ingredientDao.getByIds(ids)

    suspend fun getByExternalId(externalId: String): IngredientEntity? =
        ingredientDao.getByExternalId(externalId)

    fun observeByExternalId(externalId: String): Flow<IngredientEntity?> =
        ingredientDao.observeByExternalId(externalId)

    suspend fun getByExternalIds(externalIds: List<String>): List<IngredientEntity> =
        if (externalIds.isEmpty()) emptyList() else
            ingredientDao.getByExternalIds(externalIds)

    suspend fun resolveChartItem(item: FoodChartItem): IngredientEntity? =
        getByExternalId(item.ingredientId)

    suspend fun addCustomIngredient(
        name: String,
        category: String,
        fodmapLevel: String
    ): String {
        val trimmedName = validatedName(name, category, fodmapLevel)
        val externalId = "custom_${java.util.UUID.randomUUID()}"
        ingredientDao.insert(
            IngredientEntity(
                externalId = externalId,
                name = trimmedName,
                category = category,
                fodmapLevel = fodmapLevel,
                isCustom = true
            )
        )
        return externalId
    }

    /** Only user-created ingredients can be edited: bundled rows are replaced on reseed. */
    suspend fun updateCustomIngredient(
        externalId: String,
        name: String,
        category: String,
        fodmapLevel: String
    ) {
        val trimmedName = validatedName(name, category, fodmapLevel)
        val existing = requireNotNull(ingredientDao.getByExternalId(externalId)) {
            "Unknown ingredient: $externalId"
        }
        require(existing.isCustom) { "Bundled ingredients are read-only: $externalId" }
        ingredientDao.update(
            existing.copy(name = trimmedName, category = category, fodmapLevel = fodmapLevel)
        )
    }

    /** Checks the user-editable fields and returns the name as it should be stored. */
    private fun validatedName(name: String, category: String, fodmapLevel: String): String {
        val trimmedName = name.trim()
        require(trimmedName.isNotBlank()) { "Ingredient name must not be blank" }
        require(category in VALID_CATEGORIES) { "Invalid category: $category" }
        require(fodmapLevel in VALID_FODMAP_LEVELS) { "Invalid FODMAP level: $fodmapLevel" }
        return trimmedName
    }

    suspend fun toggleFavorite(id: Long, favorite: Boolean) {
        ingredientDao.setFavorite(id, favorite)
    }

    suspend fun getByFodmapLevel(level: String): List<IngredientEntity> =
        ingredientDao.getByFodmapLevel(level)

    suspend fun getByFodmapGroup(group: String): List<IngredientEntity> =
        ingredientDao.getByFodmapGroupContaining(group)

    suspend fun getByCategory(category: String): List<IngredientEntity> =
        ingredientDao.getByCategory(category)

    suspend fun refreshBundledLocale(language: AppLanguage) = withContext(Dispatchers.IO) {
        val json = context.assets.open(assetPathFor(language)).bufferedReader().use { it.readText() }
        val array = JSONObject(json).getJSONArray("ingredients")
        for (i in 0 until array.length()) {
            val asset = IngredientAsset.fromJson(array.getJSONObject(i))
            val existing = ingredientDao.getByExternalId(asset.id)
            if (existing != null && !existing.isCustom) {
                ingredientDao.update(
                    existing.copy(
                        name = asset.name,
                        synonyms = asset.synonyms.joinToString("|"),
                        servingNote = asset.servingNote
                    )
                )
            }
        }
    }

    private fun assetPathFor(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> "ingredients.json"
        AppLanguage.FRENCH -> "locales/fr/ingredients.json"
    }

    private fun IngredientAsset.toEntity() = IngredientEntity(
        externalId = id,
        name = name,
        synonyms = synonyms.joinToString("|"),
        category = category,
        fodmapLevel = fodmapLevel,
        fodmapGroups = fodmapGroups.joinToString(","),
        servingNote = servingNote,
        sources = sources.joinToString(","),
        confidence = confidence,
        ratingAgreement = ratingAgreement,
        classificationsJson = classificationsJson(),
        isCustom = false
    )

    private companion object {
        const val TAG = "IngredientRepository"
        const val INGREDIENT_SEED_VERSION = 24
        const val V5_ID_ORDER_ASSET = "migrations/ingredient_id_order_v5.json"
        // Hand-maintained. AliasAssetTest fails if a target id does not exist in ingredients.json.
        const val V11_ALIAS_ASSET = "migrations/ingredient_external_id_aliases_v11.json"

        val VALID_CATEGORIES = setOf(
            "vegetable", "fruit", "legume", "grain", "nut_seed",
            "condiment", "animal", "dairy", "beverage"
        )

        val VALID_FODMAP_LEVELS = setOf("LOW", "MODERATE", "HIGH", "UNKNOWN")
    }
}
