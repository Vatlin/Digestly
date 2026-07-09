package com.intolerance.tracker.domain.fodmap

/**
 * Compile-time SQL status literals for Room @Query annotations.
 * Keep in sync with [ChallengeStatus].
 */
object ChallengeStatusSql {
    const val PENDING = "PENDING"
    const val SCHEDULED = "SCHEDULED"
    const val COMPLETED = "COMPLETED"
    const val STOPPED = "STOPPED"
    const val SKIPPED = "SKIPPED"
}
