package com.intolerance.tracker.domain.fodmap

enum class ChallengeStatus {
    PENDING,
    SCHEDULED,
    COMPLETED,
    STOPPED,
    SKIPPED;

    companion object {
        /**
         * Parses a stored DB/status value safely.
         * Returns null for unknown/unexpected values.
         */
        fun fromStored(value: String): ChallengeStatus? =
            runCatching { valueOf(value) }.getOrNull()
    }
}

