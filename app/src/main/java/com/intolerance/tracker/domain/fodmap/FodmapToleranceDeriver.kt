package com.intolerance.tracker.domain.fodmap

import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapTolerance
import com.intolerance.tracker.domain.fodmap.ChallengeStatus

object FodmapToleranceDeriver {

    private val TERMINAL_STATUSES = setOf(
        ChallengeStatus.COMPLETED,
        ChallengeStatus.STOPPED,
        ChallengeStatus.SKIPPED
    )

    fun deriveTolerance(subgroup: String, challenges: List<ChallengeSessionEntity>): FodmapTolerance {
        val subgroupDays = challenges
            .filter { it.fodmapSubgroup.equals(subgroup, ignoreCase = true) }
            .sortedBy { it.dayNumber }

        if (subgroupDays.isEmpty()) return FodmapTolerance.UNKNOWN

        val stoppedDay = subgroupDays.firstOrNull { ChallengeStatus.fromStored(it.status) == ChallengeStatus.STOPPED }
        if (stoppedDay != null) {
            return when (stoppedDay.dayNumber) {
                1 -> FodmapTolerance.AVOID
                else -> FodmapTolerance.LIMIT
            }
        }

        val allCompleted = subgroupDays.all { ChallengeStatus.fromStored(it.status) == ChallengeStatus.COMPLETED }
        if (allCompleted) return FodmapTolerance.TOLERATED

        val allTerminal = subgroupDays.all { ChallengeStatus.fromStored(it.status) in TERMINAL_STATUSES }
        if (allTerminal) {
            val completedCount = subgroupDays.count { ChallengeStatus.fromStored(it.status) == ChallengeStatus.COMPLETED }
            return when {
                completedCount == 3 -> FodmapTolerance.TOLERATED
                completedCount > 0 -> FodmapTolerance.LIMIT
                else -> FodmapTolerance.UNKNOWN
            }
        }

        return FodmapTolerance.UNKNOWN
    }

    fun deriveAllTolerances(challenges: List<ChallengeSessionEntity>): Map<String, FodmapTolerance> =
        FodmapSubgroupGroups.ALL_SUBGROUPS.associateWith { deriveTolerance(it, challenges) }

    fun sequenceDayRange(subgroup: String, challenges: List<ChallengeSessionEntity>): Pair<Int, Int>? {
        val days = challenges
            .filter { it.fodmapSubgroup.equals(subgroup, ignoreCase = true) }
            .sortedBy { it.sequenceDay }
        if (days.isEmpty()) return null
        return days.first().sequenceDay to days.last().sequenceDay
    }
}
