package com.intolerance.tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.domain.fodmap.ChallengeStatusSql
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

    @Query("SELECT * FROM challenge_sessions ORDER BY scheduledAt ASC")
    fun observeChallenges(): Flow<List<ChallengeSessionEntity>>

    @Query("SELECT * FROM challenge_sessions WHERE id = :id")
    suspend fun getChallengeById(id: Long): ChallengeSessionEntity?

    @Query(
        "SELECT * FROM challenge_sessions WHERE status = '${ChallengeStatusSql.PENDING}' " +
            "ORDER BY scheduledAt ASC LIMIT 1"
    )
    suspend fun getNextPendingChallenge(): ChallengeSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallenges(challenges: List<ChallengeSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallenge(challenge: ChallengeSessionEntity): Long

    @Update
    suspend fun updateChallenge(challenge: ChallengeSessionEntity)

    @Query("SELECT * FROM challenge_sessions WHERE gasLevel > 3")
    suspend fun getLegacyGasChallenges(): List<ChallengeSessionEntity>

    @Query("DELETE FROM challenge_sessions")
    suspend fun deleteAllChallenges()

    @Query(
        "SELECT * FROM challenge_sessions WHERE status IN ('${ChallengeStatusSql.PENDING}'," +
            "'${ChallengeStatusSql.SCHEDULED}') ORDER BY scheduledAt ASC"
    )
    suspend fun getActiveChallenges(): List<ChallengeSessionEntity>

    @Query(
        "SELECT * FROM challenge_sessions WHERE status = '${ChallengeStatusSql.SCHEDULED}' " +
            "ORDER BY scheduledAt ASC LIMIT 1"
    )
    suspend fun getNextScheduledChallenge(): ChallengeSessionEntity?

    @Query("SELECT * FROM challenge_sessions ORDER BY sequenceDay ASC, scheduledAt ASC")
    suspend fun getAllChallengesOrdered(): List<ChallengeSessionEntity>

    @Query(
        "SELECT * FROM challenge_sessions WHERE fodmapSubgroup = :subgroup " +
            "AND dayNumber > :fromDay AND status IN ('${ChallengeStatusSql.PENDING}'," +
            "'${ChallengeStatusSql.SCHEDULED}') ORDER BY dayNumber ASC"
    )
    suspend fun getRemainingSubgroupChallenges(subgroup: String, fromDay: Int): List<ChallengeSessionEntity>
}
