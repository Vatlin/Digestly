package com.intolerance.tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.intolerance.tracker.data.local.entity.IngredientEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IngredientDao {
    @Query("SELECT * FROM ingredients ORDER BY name ASC")
    fun observeAll(): Flow<List<IngredientEntity>>

    @Query(
        """
        SELECT * FROM ingredients
        WHERE name LIKE '%' || :query || '%'
           OR synonyms LIKE '%' || :query || '%'
        ORDER BY name ASC
        LIMIT :limit
        """
    )
    suspend fun search(query: String, limit: Int = 50): List<IngredientEntity>

    @Query("SELECT * FROM ingredients WHERE id = :id")
    suspend fun getById(id: Long): IngredientEntity?

    @Query("SELECT * FROM ingredients WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<Long>): List<IngredientEntity>

    @Query("SELECT * FROM ingredients WHERE externalId = :externalId ORDER BY id ASC LIMIT 1")
    suspend fun getByExternalId(externalId: String): IngredientEntity?

    @Query("SELECT * FROM ingredients WHERE externalId IN (:externalIds)")
    suspend fun getByExternalIds(externalIds: List<String>): List<IngredientEntity>

    @Query("SELECT COUNT(*) FROM ingredients")
    suspend fun count(): Int

    @Query("SELECT * FROM ingredients WHERE isFavorite = 1 ORDER BY name ASC")
    fun observeFavorites(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM ingredients WHERE fodmapLevel = :level ORDER BY name ASC")
    suspend fun getByFodmapLevel(level: String): List<IngredientEntity>

    @Query(
        """
        SELECT * FROM ingredients
        WHERE (',' || fodmapGroups || ',') LIKE '%,' || :group || ',%'
          AND fodmapLevel IN ('HIGH', 'MODERATE')
        ORDER BY fodmapLevel DESC, name ASC
        """
    )
    suspend fun getByFodmapGroupContaining(group: String): List<IngredientEntity>

    @Query("SELECT * FROM ingredients WHERE category = :category ORDER BY name ASC")
    suspend fun getByCategory(category: String): List<IngredientEntity>

    @Query(
        """
        SELECT * FROM ingredients
        WHERE (:category = '' OR category = :category)
          AND (:lowOnly = 0 OR fodmapLevel = 'LOW')
          AND (name LIKE '%' || :query || '%' OR synonyms LIKE '%' || :query || '%')
        ORDER BY name ASC
        LIMIT :limit
        """
    )
    suspend fun searchFiltered(query: String, category: String, lowOnly: Int, limit: Int): List<IngredientEntity>

    @Query(
        """
        SELECT * FROM ingredients
        WHERE (:category = '' OR category = :category)
          AND (:lowOnly = 0 OR fodmapLevel = 'LOW')
          AND (name LIKE '%' || :query || '%' OR synonyms LIKE '%' || :query || '%')
        ORDER BY name ASC
        """
    )
    suspend fun searchFilteredAll(query: String, category: String, lowOnly: Int): List<IngredientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(ingredients: List<IngredientEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(ingredient: IngredientEntity): Long

    @Update
    suspend fun update(ingredient: IngredientEntity)

    @Query("UPDATE ingredients SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE ingredients SET isFavorite = 1 WHERE isCustom = 0 AND externalId IN (:externalIds)")
    suspend fun setFavoritesByExternalId(externalIds: List<String>)

    @Query("DELETE FROM ingredients WHERE isCustom = 0")
    suspend fun deleteBundled()
}
