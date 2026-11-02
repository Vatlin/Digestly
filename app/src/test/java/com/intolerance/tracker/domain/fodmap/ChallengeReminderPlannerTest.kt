package com.intolerance.tracker.domain.fodmap

import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ChallengeReminderPlannerTest {

    private val zone = ZoneId.of("America/New_York")

    private fun at(day: Int, hour: Int, minute: Int = 0): Long =
        ZonedDateTime.of(2026, 7, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    private fun dose(
        id: Long,
        subgroup: String,
        day: Int,
        status: String = ChallengeResult.UNANSWERED,
        answeredAt: Long? = null
    ) = ChallengeSessionEntity(
        id = id,
        fodmapSubgroup = subgroup,
        dayNumber = day,
        sequenceDay = id.toInt(),
        scheduledAt = 0L,
        completedAt = answeredAt,
        status = status,
        challengeFood = "food",
        portionText = "portion"
    )

    /** Lactose 1-3, fructose 4-6, sorbitol 7-9. Answers are given as id to (status, time). */
    private fun board(vararg answers: Triple<Int, String, Long>): ChallengeBoard {
        val byId = answers.associate { it.first.toLong() to (it.second to it.third) }
        val layout = listOf(
            dose(1, "LACTOSE", 1), dose(2, "LACTOSE", 2), dose(3, "LACTOSE", 3),
            dose(4, "EXCESS_FRUCTOSE", 1), dose(5, "EXCESS_FRUCTOSE", 2), dose(6, "EXCESS_FRUCTOSE", 3),
            dose(7, "SORBITOL", 1), dose(8, "SORBITOL", 2), dose(9, "SORBITOL", 3)
        ).map { dose ->
            byId[dose.id]?.let { (status, at) -> dose.copy(status = status, completedAt = at) } ?: dose
        }
        return ChallengeBoard.from(layout)
    }

    private val tolerated = ChallengeResult.TOLERATED.stored
    private val notTolerated = ChallengeResult.NOT_TOLERATED.stored

    @Test
    fun openSubgroup_remindsTheMorningAfterTheLatestAnswer() {
        val reminder = ChallengeReminderPlanner.plan(
            board(Triple(1, tolerated, at(6, 20))),
            stepStartedAt = at(1, 9),
            now = at(6, 21),
            zone = zone
        )
        assertEquals(2L, reminder?.challengeId)
        assertEquals(at(7, 8), reminder?.triggerAt)
    }

    @Test
    fun openSubgroup_earlyAnswerStillGetsTheSameMorning() {
        val reminder = ChallengeReminderPlanner.plan(
            board(Triple(1, tolerated, at(6, 6))),
            stepStartedAt = null,
            now = at(6, 7),
            zone = zone
        )
        assertEquals(at(7, 8), reminder?.triggerAt)
    }

    @Test
    fun openSubgroup_whenTheMorningHasPassed_remindsAtTheNextEightAm() {
        val reminder = ChallengeReminderPlanner.plan(
            board(Triple(1, tolerated, at(6, 20))),
            stepStartedAt = null,
            now = at(7, 9),
            zone = zone
        )
        assertEquals(at(8, 8), reminder?.triggerAt)
    }

    @Test
    fun openSubgroup_beforeEightAmOnTheDay_remindsAtEight() {
        val reminder = ChallengeReminderPlanner.plan(
            board(Triple(1, tolerated, at(6, 20))),
            stepStartedAt = null,
            now = at(7, 7),
            zone = zone
        )
        assertEquals(at(7, 8), reminder?.triggerAt)
    }

    @Test
    fun noSubgroupOpen_remindsOnTheFourthMorningAfterTheLastAnswer() {
        // Lactose closed on Monday evening: three rest days, then the next subgroup on Friday morning.
        val reminder = ChallengeReminderPlanner.plan(
            board(
                Triple(1, tolerated, at(6, 9)),
                Triple(2, tolerated, at(6, 10)),
                Triple(3, tolerated, at(6, 20))
            ),
            stepStartedAt = at(1, 9),
            now = at(7, 9),
            zone = zone
        )
        assertEquals(4L, reminder?.challengeId)
        assertEquals(at(10, 8), reminder?.triggerAt)
    }

    @Test
    fun noSubgroupOpen_afterTheRestPeriodHasPassed_remindsAtTheNextEightAm() {
        val reminder = ChallengeReminderPlanner.plan(
            board(Triple(1, tolerated, at(6, 9)), Triple(2, tolerated, at(6, 10)), Triple(3, tolerated, at(6, 20))),
            stepStartedAt = at(1, 9),
            now = at(11, 9),
            zone = zone
        )
        assertEquals(4L, reminder?.challengeId)
        assertEquals(at(12, 8), reminder?.triggerAt)
    }

    @Test
    fun beforeAnyAnswer_remindsTheMorningAfterTheStepStarted() {
        val reminder = ChallengeReminderPlanner.plan(
            board(),
            stepStartedAt = at(6, 10),
            now = at(6, 12),
            zone = zone
        )
        assertEquals(1L, reminder?.challengeId)
        assertEquals(at(7, 8), reminder?.triggerAt)
    }

    @Test
    fun beforeAnyAnswer_onceTheMorningHasPassed_remindsAtTheNextEightAm() {
        val reminder = ChallengeReminderPlanner.plan(
            board(),
            stepStartedAt = at(6, 10),
            now = at(8, 9),
            zone = zone
        )
        assertEquals(1L, reminder?.challengeId)
        assertEquals(at(9, 8), reminder?.triggerAt)
    }

    @Test
    fun nothingLeftToAnswer_hasNoReminder() {
        val reminder = ChallengeReminderPlanner.plan(
            board(Triple(1, notTolerated, at(6, 9)), Triple(4, notTolerated, at(6, 10)), Triple(7, notTolerated, at(6, 11))),
            stepStartedAt = at(1, 9),
            now = at(7, 9),
            zone = zone
        )
        assertNull(reminder)
    }
}
