package com.intolerance.tracker.domain.fodmap

import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.FodmapStep
import java.util.concurrent.TimeUnit
import com.intolerance.tracker.domain.fodmap.ChallengeStatus

object FodmapPhaseManager {

    const val STEP1_MIN_DAYS = 14

    private val CHALLENGE_TERMINAL_STATUSES = setOf(
        ChallengeStatus.COMPLETED,
        ChallengeStatus.STOPPED,
        ChallengeStatus.SKIPPED
    )

    fun canStartStep1(progress: FodmapProgressEntity): Boolean =
        progress.onboardingCompleted && progress.eligibilityPassed && progress.firstLineCompleted

    fun canProceedToStep2(progress: FodmapProgressEntity, daysInStep: Int, symptomsImproved: Boolean): Boolean =
        progress.currentStep == FodmapStep.STEP1_RESTRICTION.name &&
            progress.stepStartedAt != null &&
            daysInStep >= 14 && symptomsImproved

    fun shouldWarnBeforeProceedToStep2(
        progress: FodmapProgressEntity,
        daysInStep: Int,
        symptomsImproved: Boolean
    ): Boolean =
        progress.currentStep == FodmapStep.STEP1_RESTRICTION.name &&
            (progress.stepStartedAt == null || daysInStep < 14 || !symptomsImproved)

    fun shouldExitStep1(progress: FodmapProgressEntity, daysInStep: Int, symptomsImproved: Boolean): Boolean =
        progress.currentStep == FodmapStep.STEP1_RESTRICTION.name &&
            progress.stepStartedAt != null &&
            daysInStep >= 42 && !symptomsImproved

    fun canProceedToStep3(challenges: List<ChallengeSessionEntity>): Boolean =
        challenges.isNotEmpty() && challenges.all { ChallengeStatus.fromStored(it.status) in CHALLENGE_TERMINAL_STATUSES }

    fun daysRemainingInPhase(
        currentStep: FodmapStep,
        daysInStep: Int,
        stepStartedAt: Long?,
        challenges: List<ChallengeSessionEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): Int? = when (currentStep) {
        FodmapStep.STEP1_RESTRICTION -> if (stepStartedAt == null) {
            null
        } else {
            (STEP1_MIN_DAYS - daysInStep).coerceAtLeast(0)
        }
        FodmapStep.STEP2_REINTRODUCTION -> challenges.maxOfOrNull { it.scheduledAt }
            ?.let { maxAt ->
                TimeUnit.MILLISECONDS.toDays(maxAt - nowMillis).toInt().coerceAtLeast(0)
            }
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
