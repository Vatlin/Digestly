package com.intolerance.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class FodmapStep {
    NOT_STARTED, FIRST_LINE, STEP1_RESTRICTION, STEP2_REINTRODUCTION, STEP3_PERSONALIZATION, EXITED
}

enum class FodmapTolerance {
    UNKNOWN, TOLERATED, LIMIT, AVOID
}

@Entity(tableName = "fodmap_progress")
data class FodmapProgressEntity(
    @PrimaryKey val id: Int = 1,
    val currentStep: String = FodmapStep.NOT_STARTED.name,
    val stepStartedAt: Long? = null,
    val onboardingCompleted: Boolean = false,
    val eligibilityPassed: Boolean = false,
    val firstLineCompleted: Boolean = false,
    val lactoseTolerance: String = FodmapTolerance.UNKNOWN.name,
    val excessFructoseTolerance: String = FodmapTolerance.UNKNOWN.name,
    val sorbitolTolerance: String = FodmapTolerance.UNKNOWN.name,
    val mannitolTolerance: String = FodmapTolerance.UNKNOWN.name,
    val gosTolerance: String = FodmapTolerance.UNKNOWN.name,
    val fructansTolerance: String = FodmapTolerance.UNKNOWN.name,
    val lastRetestReminderAt: Long? = null
)

@Entity(tableName = "challenge_sessions")
data class ChallengeSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fodmapSubgroup: String,
    val dayNumber: Int,
    val sequenceDay: Int = 0,
    val scheduledAt: Long,
    val completedAt: Long? = null,
    val status: String,
    val challengeFood: String,
    val portionText: String,
    val gasLevel: Int? = null,
    val bristolType: Int? = null,
    val symptomNotes: String = ""
)
