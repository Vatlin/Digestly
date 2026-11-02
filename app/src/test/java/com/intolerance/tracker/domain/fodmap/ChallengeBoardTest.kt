package com.intolerance.tracker.domain.fodmap

import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeBoardTest {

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

    /** Three subgroups of three doses, in asset order: lactose 1-3, fructose 4-6, sorbitol 7-9. */
    private fun fresh(): List<ChallengeSessionEntity> = listOf(
        dose(1, "LACTOSE", 1), dose(2, "LACTOSE", 2), dose(3, "LACTOSE", 3),
        dose(4, "EXCESS_FRUCTOSE", 1), dose(5, "EXCESS_FRUCTOSE", 2), dose(6, "EXCESS_FRUCTOSE", 3),
        dose(7, "SORBITOL", 1), dose(8, "SORBITOL", 2), dose(9, "SORBITOL", 3)
    )

    /** Answers the given doses in order, one minute apart, so the latest answer is the last one given. */
    private fun answered(vararg answers: Pair<Int, String>): List<ChallengeSessionEntity> {
        val byId = answers.associate { it.first.toLong() to it.second }
        return fresh().map { dose ->
            val status = byId[dose.id]
            if (status == null) dose else dose.copy(status = status, completedAt = dose.id * 60_000L)
        }
    }

    private val tolerated = ChallengeResult.TOLERATED.stored
    private val notTolerated = ChallengeResult.NOT_TOLERATED.stored

    @Test
    fun emptyBoard_isNotComplete() {
        assertFalse(ChallengeBoard.from(emptyList()).isComplete)
    }

    @Test
    fun freshBoard_firstDoseOfEverySubgroupIsDueAndNothingIsOpen() {
        val board = ChallengeBoard.from(fresh())
        assertNull(board.openSubgroup)
        assertEquals(DoseState.DUE, board.stateOf(1))
        assertEquals(DoseState.DUE, board.stateOf(4))
        assertEquals(DoseState.DUE, board.stateOf(7))
        assertEquals(DoseState.NOT_REACHED, board.stateOf(2))
        assertFalse(board.isComplete)
    }

    @Test
    fun tolerating_aDoseOpensItsSubgroupAndLocksTheOthers() {
        val board = ChallengeBoard.from(answered(4 to tolerated))
        assertEquals("EXCESS_FRUCTOSE", board.openSubgroup)
        assertEquals(DoseState.TOLERATED, board.stateOf(4))
        assertEquals(DoseState.DUE, board.stateOf(5))
        assertEquals(DoseState.NOT_REACHED, board.stateOf(6))
        assertEquals(DoseState.NOT_REACHED, board.stateOf(1))
        assertEquals(DoseState.NOT_REACHED, board.stateOf(7))
    }

    @Test
    fun notToleratingOneDose_locksOnlyThatSubgroup() {
        // Cow milk on day 3: lactose is closed, so day 4 (the first fructose dose) is answerable.
        val board = ChallengeBoard.from(answered(1 to tolerated, 2 to tolerated, 3 to notTolerated))
        assertNull(board.openSubgroup)
        assertEquals(DoseState.DUE, board.stateOf(4))
        assertEquals(DoseState.DUE, board.stateOf(7))
        assertEquals(DoseState.NOT_TOLERATED, board.stateOf(3))
    }

    @Test
    fun notToleratingFructoseDay5_leavesSorbitolDayOneDue() {
        // Fructose day 5 not tolerated: day 6 is locked, sorbitol day 7 is answerable.
        val board = ChallengeBoard.from(answered(1 to tolerated, 2 to tolerated, 3 to tolerated, 4 to tolerated, 5 to notTolerated))
        assertEquals(DoseState.NOT_REACHED, board.stateOf(6))
        assertTrue(board.isBlocked(6))
        assertEquals(DoseState.DUE, board.stateOf(7))
        assertEquals(7L, board.dueDose?.id)
    }

    @Test
    fun notToleratedDoseIsNotBlockedWhenNothingEarlierStopped() {
        val board = ChallengeBoard.from(answered(4 to tolerated))
        assertFalse(board.isBlocked(6))
    }

    @Test
    fun finishingASubgroup_closesItAndFreesTheChoice() {
        val board = ChallengeBoard.from(answered(1 to tolerated, 2 to tolerated, 3 to tolerated))
        assertNull(board.openSubgroup)
        assertEquals(listOf("EXCESS_FRUCTOSE", "SORBITOL"), board.untouchedSubgroups)
        assertEquals(DoseState.DUE, board.stateOf(4))
    }

    @Test
    fun completeOnlyWhenEverySubgroupIsFinishedOrStopped() {
        // Lactose done, the other two never started: Step 2 is not complete.
        assertFalse(ChallengeBoard.from(answered(1 to tolerated, 2 to tolerated, 3 to tolerated)).isComplete)
        // Fructose stopped on day 4 and sorbitol done: nothing is open or untouched.
        val complete = answered(
            1 to tolerated, 2 to tolerated, 3 to tolerated,
            4 to notTolerated, 7 to tolerated, 8 to tolerated, 9 to tolerated
        )
        assertTrue(ChallengeBoard.from(complete).isComplete)
    }

    @Test
    fun resetOnLatestAnswer_reopensTheSubgroup() {
        val board = ChallengeBoard.from(answered(1 to tolerated, 2 to tolerated, 3 to tolerated))
        assertFalse(board.canReset(2))
        assertTrue(board.canReset(3))

        val afterReset = ChallengeBoard.from(answered(1 to tolerated, 2 to tolerated))
        assertEquals("LACTOSE", afterReset.openSubgroup)
        assertEquals(DoseState.DUE, afterReset.stateOf(3))
        assertTrue(afterReset.canReset(2))
    }

    @Test
    fun resetOfTheOnlyAnswer_returnsTheChoiceAndTheButtons() {
        val board = ChallengeBoard.from(answered(4 to tolerated))
        assertTrue(board.canReset(4))
        val afterReset = ChallengeBoard.from(answered())
        assertEquals(DoseState.DUE, afterReset.stateOf(4))
        assertEquals(DoseState.DUE, afterReset.stateOf(1))
    }

    @Test
    fun resetIsHiddenOnAClosedSubgroupWhileAnotherIsOpen() {
        val board = ChallengeBoard.from(
            answered(1 to tolerated, 2 to tolerated, 3 to tolerated, 4 to tolerated)
        )
        assertEquals("EXCESS_FRUCTOSE", board.openSubgroup)
        assertFalse(board.canReset(3))
        assertTrue(board.canReset(4))
    }

    @Test
    fun legacyStatusesCountAsUnanswered() {
        val legacy = fresh().mapIndexed { index, dose ->
            when (index) {
                0 -> dose.copy(status = "PENDING")
                1 -> dose.copy(status = "SCHEDULED")
                else -> dose.copy(status = "SKIPPED")
            }
        }
        val board = ChallengeBoard.from(legacy)
        assertEquals(DoseState.DUE, board.stateOf(1))
        assertEquals(DoseState.NOT_REACHED, board.stateOf(2))
    }

    @Test
    fun legacyGap_keepsTheAnsweredDoseAndOffersTheMissingOne() {
        // Dose 2 was answered but dose 1 never was: dose 1 is the one still due.
        val board = ChallengeBoard.from(answered(2 to tolerated))
        assertEquals("LACTOSE", board.openSubgroup)
        assertEquals(DoseState.DUE, board.stateOf(1))
        assertEquals(DoseState.TOLERATED, board.stateOf(2))
    }

    @Test
    fun legacyTwoOpenSubgroups_onlyTheLatestAnsweredStaysOpen() {
        val board = ChallengeBoard.from(
            answered(1 to tolerated, 4 to tolerated)
                .map { if (it.id == 1L) it.copy(completedAt = 1_000L) else it }
        )
        assertEquals("EXCESS_FRUCTOSE", board.openSubgroup)
        assertEquals(DoseState.NOT_REACHED, board.stateOf(2))
        assertEquals(DoseState.DUE, board.stateOf(5))
    }

    @Test
    fun lastAnswered_isTheMostRecentOne() {
        val board = ChallengeBoard.from(answered(1 to tolerated, 2 to notTolerated))
        assertEquals(2L, board.lastAnsweredId)
        assertEquals(2 * 60_000L, board.lastAnsweredAt)
    }

    @Test
    fun estimatedDaysLeft_countsDosesAndRestDaysBetweenSubgroups() {
        // Nine doses and two rest periods between the three subgroups.
        assertEquals(9 + 2 * ChallengeBoard.REST_DAYS, ChallengeBoard.from(fresh()).estimatedDaysLeft)
    }

    @Test
    fun estimatedDaysLeft_ignoresStoppedSubgroups() {
        // Lactose stopped on day 1: only fructose and sorbitol remain, with one rest period between them.
        val board = ChallengeBoard.from(answered(1 to notTolerated))
        assertEquals(6 + ChallengeBoard.REST_DAYS, board.estimatedDaysLeft)
        assertNull(ChallengeBoard.from(emptyList()).dueDose)
    }
}
