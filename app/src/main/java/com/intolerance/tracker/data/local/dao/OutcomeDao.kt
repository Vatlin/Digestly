package com.intolerance.tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OutcomeDao {
    @Query("SELECT * FROM outcome_events ORDER BY occurredAt DESC")
    fun observeAll(): Flow<List<OutcomeEventEntity>>

    @Query("SELECT * FROM outcome_events WHERE occurredAt >= :from AND occurredAt <= :to ORDER BY occurredAt ASC")
    suspend fun getInRange(from: Long, to: Long): List<OutcomeEventEntity>

    @Query("SELECT * FROM outcome_events WHERE id = :id")
    suspend fun getById(id: Long): OutcomeEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(outcome: OutcomeEventEntity): Long

    @Query("SELECT * FROM outcome_events WHERE gasLevel > 3")
    suspend fun getLegacyGasOutcomes(): List<OutcomeEventEntity>

    @Query("DELETE FROM outcome_events WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM outcome_events")
    suspend fun deleteAll()
}
