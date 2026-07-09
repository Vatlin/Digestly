package com.intolerance.tracker.data.repository

import android.content.Context
import com.intolerance.tracker.data.local.dao.IngredientDao
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.model.FoodChartItem
import com.intolerance.tracker.data.model.IngredientAsset
import com.intolerance.tracker.data.preferences.AppLanguage
import com.intolerance.tracker.data.preferences.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IngredientRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val ingredientDao: IngredientDao,
    private val settingsRepository: SettingsRepository
) {
    val allIngredients: Flow<List<IngredientEntity>> = ingredientDao.observeAll()
    val favorites: Flow<List<IngredientEntity>> = ingredientDao.observeFavorites()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val storedVersion = settingsRepository.getIngredientSeedVersion()
        val ingredientCount = ingredientDao.count()
        if (storedVersion == INGREDIENT_SEED_VERSION && ingredientCount > 0) return@withContext

        if (ingredientCount > 0) {
            ingredientDao.deleteBundled()
        }

        val language = settingsRepository.getAppLanguage()
        val json = context.assets.open(assetPathFor(language)).bufferedReader().use { it.readText() }
        val array = JSONObject(json).getJSONArray("ingredients")
        val entities = (0 until array.length()).map { i ->
            val asset = IngredientAsset.fromJson(array.getJSONObject(i))
            asset.toEntity()
        }
        ingredientDao.insertAll(entities)
        settingsRepository.setIngredientSeedVersion(INGREDIENT_SEED_VERSION)
    }

    suspend fun search(query: String, limit: Int = 50): List<IngredientEntity> {
        if (query.isBlank()) return ingredientDao.search("%", limit)
        return ingredientDao.search(query.trim(), limit)
    }

    suspend fun searchFiltered(
        query: String,
        category: String? = null,
        lowOnly: Boolean = false,
        limit: Int = 100
    ): List<IngredientEntity> {
        val q = if (query.isBlank()) "%" else query.trim()
        return ingredientDao.searchFiltered(q, category.orEmpty(), if (lowOnly) 1 else 0, limit)
    }

    suspend fun getLowFavorites(): List<IngredientEntity> =
        favorites.first().filter { it.fodmapLevel == "LOW" }

    suspend fun getById(id: Long): IngredientEntity? = ingredientDao.getById(id)

    suspend fun getByIds(ids: List<Long>): List<IngredientEntity> =
        if (ids.isEmpty()) emptyList() else ingredientDao.getByIds(ids)

    suspend fun getByExternalId(externalId: String): IngredientEntity? =
        ingredientDao.getByExternalId(externalId)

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
        val trimmedName = name.trim()
        require(trimmedName.isNotBlank()) { "Ingredient name must not be blank" }
        require(category in VALID_CATEGORIES) { "Invalid category: $category" }
        require(fodmapLevel in VALID_FODMAP_LEVELS) { "Invalid FODMAP level: $fodmapLevel" }

        val externalId = "custom_${System.currentTimeMillis()}"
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
            val existing = ingredientDao.getByExternalId(asset.id) ?: continue
            if (existing.isCustom) continue
            ingredientDao.update(
                existing.copy(
                    name = asset.name,
                    synonyms = asset.synonyms.joinToString("|"),
                    servingNote = asset.servingNote
                )
            )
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
        isCustom = false
    )

    private companion object {
        const val INGREDIENT_SEED_VERSION = 5

        val VALID_CATEGORIES = setOf(
            "vegetable", "fruit", "legume", "grain", "nut_seed",
            "condiment", "animal", "dairy", "beverage"
        )

        val VALID_FODMAP_LEVELS = setOf("LOW", "MODERATE", "HIGH")
    }
}
