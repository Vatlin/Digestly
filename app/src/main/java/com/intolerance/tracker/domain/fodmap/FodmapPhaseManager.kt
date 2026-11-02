package com.intolerance.tracker.domain.fodmap

import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.FodmapStep

object FodmapPhaseManager {

    const val STEP1_MIN_DAYS = 14

    fun canStartStep1(progress: FodmapProgressEntity): Boolean =
        progress.onboardingCompleted && progress.eligibilityPassed && progress.firstLineCompleted

    fun canProceedToStep2(progress: FodmapProgressEntity, daysInStep: Int, symptomsImproved: Boolean): Boolean =
        progress.currentStep == FodmapStep.STEP1_RESTRICTION.name &&
            progress.stepStartedAt != null &&
            daysInStep >= STEP1_MIN_DAYS && symptomsImproved

    fun shouldWarnBeforeProceedToStep2(
        progress: FodmapProgressEntity,
        daysInStep: Int,
        symptomsImproved: Boolean
    ): Boolean =
        progress.currentStep == FodmapStep.STEP1_RESTRICTION.name &&
            (progress.stepStartedAt == null || daysInStep < STEP1_MIN_DAYS || !symptomsImproved)

    fun shouldExitStep1(progress: FodmapProgressEntity, daysInStep: Int, symptomsImproved: Boolean): Boolean =
        progress.currentStep == FodmapStep.STEP1_RESTRICTION.name &&
            progress.stepStartedAt != null &&
            daysInStep >= 42 && !symptomsImproved

    /** Step 3 can start once every subgroup has been finished or stopped. */
    fun canProceedToStep3(challenges: List<ChallengeSessionEntity>): Boolean =
        ChallengeBoard.from(challenges).isComplete

    fun daysRemainingInPhase(
        currentStep: FodmapStep,
        daysInStep: Int,
        stepStartedAt: Long?,
        challenges: List<ChallengeSessionEntity>
    ): Int? = when (currentStep) {
        FodmapStep.STEP1_RESTRICTION -> if (stepStartedAt == null) {
            null
        } else {
            (STEP1_MIN_DAYS - daysInStep).coerceAtLeast(0)
        }
        // An estimate: no calendar dates drive Step 2, so this counts the doses and rest days still ahead.
        FodmapStep.STEP2_REINTRODUCTION -> ChallengeBoard.from(challenges).estimatedDaysLeft
        else -> null
    }

    fun stepProgressStatus(currentStep: FodmapStep, targetStep: FodmapStep): StepChipStatus {
        val order = listOf(
            FodmapStep.NOT_STARTED,
            FodmapStep.FIRST_LINE,
            FodmapStep.STEP1_RESTRICTION,
            FodmapStep.STEP2_REINTRODUCTION,
            FodmapStep.STEP3_PERSONALIZATION
        )
        val currentIndex = order.indexOf(currentStep).coerceAtLeast(0)
        val targetIndex = order.indexOf(targetStep)
        return when {
            currentStep == FodmapStep.EXITED -> StepChipStatus.UPCOMING
            targetIndex < currentIndex -> StepChipStatus.DONE
            targetIndex == currentIndex -> StepChipStatus.ACTIVE
            else -> StepChipStatus.UPCOMING
        }
    }

    enum class StepChipStatus { UPCOMING, ACTIVE, DONE }
}
