package com.intolerance.tracker.domain.fodmap

import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapTolerance
import org.junit.Assert.assertEquals
import org.junit.Test

class FodmapToleranceDeriverTest {

    private fun challenge(
        subgroup: String,
        dayNumber: Int,
        sequenceDay: Int,
        status: String
    ) = ChallengeSessionEntity(
        id = sequenceDay.toLong(),
        fodmapSubgroup = subgroup,
        dayNumber = dayNumber,
        sequenceDay = sequenceDay,
        scheduledAt = 0L,
        status = status,
        challengeFood = "food",
        portionText = "portion"
    )

    @Test
    fun allCompleted_derivesTolerated() {
        val challenges = listOf(
            challenge("LACTOSE", 1, 1, "COMPLETED"),
            challenge("LACTOSE", 2, 2, "COMPLETED"),
            challenge("LACTOSE", 3, 3, "COMPLETED")
        )
        assertEquals(FodmapTolerance.TOLERATED, FodmapToleranceDeriver.deriveTolerance("LACTOSE", challenges))
    }

    @Test
    fun stoppedOnDay1_derivesAvoid() {
        val challenges = listOf(
            challenge("LACTOSE", 1, 1, "STOPPED"),
            challenge("LACTOSE", 2, 2, "SKIPPED"),
            challenge("LACTOSE", 3, 3, "SKIPPED")
        )
        assertEquals(FodmapTolerance.AVOID, FodmapToleranceDeriver.deriveTolerance("LACTOSE", challenges))
    }

    @Test
    fun stoppedOnDay2_derivesLimit() {
        val challenges = listOf(
            challenge("LACTOSE", 1, 1, "COMPLETED"),
            challenge("LACTOSE", 2, 2, "STOPPED"),
            challenge("LACTOSE", 3, 3, "SKIPPED")
        )
        assertEquals(FodmapTolerance.LIMIT, FodmapToleranceDeriver.deriveTolerance("LACTOSE", challenges))
    }

    @Test
    fun incompleteSubgroup_derivesUnknown() {
        val challenges = listOf(
            challenge("LACTOSE", 1, 1, "COMPLETED"),
            challenge("LACTOSE", 2, 2, "PENDING"),
            challenge("LACTOSE", 3, 3, "SCHEDULED")
        )
        assertEquals(FodmapTolerance.UNKNOWN, FodmapToleranceDeriver.deriveTolerance("LACTOSE", challenges))
    }

    @Test
    fun sequenceDayRange_returnsFirstAndLast() {
        val challenges = listOf(
            challenge("LACTOSE", 1, 4, "COMPLETED"),
            challenge("LACTOSE", 2, 5, "COMPLETED"),
            challenge("LACTOSE", 3, 6, "COMPLETED")
        )
        assertEquals(4 to 6, FodmapToleranceDeriver.sequenceDayRange("LACTOSE", challenges))
    }
}
