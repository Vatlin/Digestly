package com.intolerance.tracker.domain.fodmap

import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.FodmapStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FodmapPhaseManagerTest {

    @Test
    fun canStartStep1_whenEligibleAndFirstLineDone() {
        val progress = FodmapProgressEntity(
            onboardingCompleted = true,
            eligibilityPassed = true,
            firstLineCompleted = true
        )
        assertTrue(FodmapPhaseManager.canStartStep1(progress))
    }

    @Test
    fun shouldExitStep1_afterSixWeeksWithoutImprovement() {
        val progress = FodmapProgressEntity(
            currentStep = FodmapStep.STEP1_RESTRICTION.name,
            stepStartedAt = 1L
        )
        assertTrue(FodmapPhaseManager.shouldExitStep1(progress, daysInStep = 42, symptomsImproved = false))
    }

    @Test
    fun cannotProceedToStep2_beforeTwoWeeks() {
        val progress = FodmapProgressEntity(
            currentStep = FodmapStep.STEP1_RESTRICTION.name,
            stepStartedAt = 1L
        )
        assertFalse(FodmapPhaseManager.canProceedToStep2(progress, daysInStep = 10, symptomsImproved = true))
    }

    @Test
    fun shouldWarnBeforeProceed_whenNotStarted() {
        val progress = FodmapProgressEntity(
            currentStep = FodmapStep.STEP1_RESTRICTION.name,
            stepStartedAt = null
        )
        assertTrue(FodmapPhaseManager.shouldWarnBeforeProceedToStep2(progress, daysInStep = 0, symptomsImproved = false))
    }

    @Test
    fun canProceedToStep3_whenNoSubgroupIsOpen() {
        val challenges = listOf(
            challenge(1, "COMPLETED"),
            challenge(2, "STOPPED"),
            challenge(3, "UNANSWERED")
        )
        assertTrue(FodmapPhaseManager.canProceedToStep3(challenges))
    }

    @Test
    fun cannotProceedToStep3_whileASubgroupIsOpen() {
        val challenges = listOf(
            challenge(1, "COMPLETED"),
            challenge(2, "UNANSWERED")
        )
        assertFalse(FodmapPhaseManager.canProceedToStep3(challenges))
    }

    @Test
    fun cannotProceedToStep3_withoutAnyAnswer() {
        val challenges = listOf(challenge(1, "UNANSWERED"), challenge(2, "UNANSWERED"))
        assertFalse(FodmapPhaseManager.canProceedToStep3(challenges))
    }

    @Test
    fun daysRemainingInPhase_step1_midway() {
        val remaining = FodmapPhaseManager.daysRemainingInPhase(
            currentStep = FodmapStep.STEP1_RESTRICTION,
            daysInStep = 5,
            stepStartedAt = 1L,
            challenges = emptyList()
        )
        assertEquals(9, remaining)
    }

    @Test
    fun daysRemainingInPhase_step1_afterMinimum() {
        val remaining = FodmapPhaseManager.daysRemainingInPhase(
            currentStep = FodmapStep.STEP1_RESTRICTION,
            daysInStep = 14,
            stepStartedAt = 1L,
            challenges = emptyList()
        )
        assertEquals(0, remaining)
    }

    @Test
    fun daysRemainingInPhase_step1_notStarted_returnsNull() {
        val remaining = FodmapPhaseManager.daysRemainingInPhase(
            currentStep = FodmapStep.STEP1_RESTRICTION,
            daysInStep = 0,
            stepStartedAt = null,
            challenges = emptyList()
        )
        assertNull(remaining)
    }

    @Test
    fun daysRemainingInPhase_step2_countsDosesAndRestDaysStillAhead() {
        val challenges = listOf(
            challenge(1, "UNANSWERED", dayNumber = 1),
            challenge(2, "UNANSWERED", dayNumber = 2),
            challenge(3, "UNANSWERED", dayNumber = 3),
            challenge(4, "UNANSWERED", subgroup = "FRUCTANS", dayNumber = 1),
            challenge(5, "UNANSWERED", subgroup = "FRUCTANS", dayNumber = 2),
            challenge(6, "UNANSWERED", subgroup = "FRUCTANS", dayNumber = 3)
        )
        val remaining = FodmapPhaseManager.daysRemainingInPhase(
            currentStep = FodmapStep.STEP2_REINTRODUCTION,
            daysInStep = 5,
            stepStartedAt = 1L,
            challenges = challenges
        )
        assertEquals(6 + 3, remaining)
    }

    private fun challenge(
        sequenceDay: Int,
        status: String,
        subgroup: String = "LACTOSE",
        dayNumber: Int = sequenceDay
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
}
