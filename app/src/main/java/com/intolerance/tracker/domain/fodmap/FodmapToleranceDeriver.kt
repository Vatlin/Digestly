package com.intolerance.tracker.domain.fodmap

import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapTolerance

object FodmapToleranceDeriver {

    fun deriveTolerance(subgroup: String, challenges: List<ChallengeSessionEntity>): FodmapTolerance {
        val subgroupDays = challenges
            .filter { it.fodmapSubgroup.equals(subgroup, ignoreCase = true) }
            .sortedBy { it.dayNumber }

        if (subgroupDays.isEmpty()) return FodmapTolerance.UNKNOWN

        // The first "not tolerated" decides: on the first dose it is AVOID, later it is LIMIT.
        val stoppedDay = subgroupDays.firstOrNull { ChallengeResult.fromStored(it.status) == ChallengeResult.NOT_TOLERATED }
        if (stoppedDay != null) {
            return if (stoppedDay.dayNumber == 1) FodmapTolerance.AVOID else FodmapTolerance.LIMIT
        }

        val allTolerated = subgroupDays.all { ChallengeResult.fromStored(it.status) == ChallengeResult.TOLERATED }
        return if (allTolerated) FodmapTolerance.TOLERATED else FodmapTolerance.UNKNOWN
    }

    fun deriveAllTolerances(challenges: List<ChallengeSessionEntity>): Map<String, FodmapTolerance> =
        FodmapSubgroupGroups.ALL_SUBGROUPS.associateWith { deriveTolerance(it, challenges) }
}
