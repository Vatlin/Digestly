package com.intolerance.tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FodmapDao {
    @Query("SELECT * FROM fodmap_progress WHERE id = 1")
    fun observeProgress(): Flow<FodmapProgressEntity?>

    @Query("SELECT * FROM fodmap_progress WHERE id = 1")
    suspend fun getProgress(): FodmapProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgress(progress: FodmapProgressEntity)

    @Update
    suspend fun updateProgress(progress: FodmapProgressEntity)

    @Query("SELECT * FROM challenge_sessions ORDER BY sequenceDay ASC")
    fun observeChallenges(): Flow<List<ChallengeSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallenges(challenges: List<ChallengeSessionEntity>)

    @Update
    suspend fun updateChallenge(challenge: ChallengeSessionEntity)

    @Query("SELECT * FROM challenge_sessions WHERE gasLevel > 3")
    suspend fun getLegacyGasChallenges(): List<ChallengeSessionEntity>

    @Query("DELETE FROM challenge_sessions")
    suspend fun deleteAllChallenges()

    @Query("SELECT * FROM challenge_sessions ORDER BY sequenceDay ASC, scheduledAt ASC")
    suspend fun getAllChallengesOrdered(): List<ChallengeSessionEntity>
}
