package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.domain.fodmap.FodmapPhaseManager

/** One row of the hub's vertical stepper. */
data class StepperItem(
    val step: FodmapStep,
    val status: FodmapPhaseManager.StepChipStatus,
    /** Whether tapping the row should open that step's screen. */
    val isOpenable: Boolean
)

private val PROGRAM_STEPS = listOf(
    FodmapStep.STEP1_RESTRICTION,
    FodmapStep.STEP2_REINTRODUCTION,
    FodmapStep.STEP3_PERSONALIZATION
)

/**
 * Maps the current program state to the three stepper rows. Done and active steps can be
 * opened; while Step 1 is running its later steps can be previewed too, as the hub always allowed.
 */
fun stepperItems(currentStep: FodmapStep, stepStartedAt: Long?): List<StepperItem> =
    PROGRAM_STEPS.map { step ->
        val status = FodmapPhaseManager.stepProgressStatus(currentStep, step)
        val previewable = currentStep == FodmapStep.STEP1_RESTRICTION && stepStartedAt != null
        StepperItem(
            step = step,
            status = status,
            isOpenable = status != FodmapPhaseManager.StepChipStatus.UPCOMING || previewable
        )
    }
