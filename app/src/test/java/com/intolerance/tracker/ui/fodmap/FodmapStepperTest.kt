package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.domain.fodmap.FodmapPhaseManager.StepChipStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FodmapStepperTest {
    private fun statuses(step: FodmapStep, startedAt: Long? = null) =
        stepperItems(step, startedAt).map { it.status }

    @Test
    fun alwaysReturnsThreeRowsInOrder() {
        val items = stepperItems(FodmapStep.NOT_STARTED, null)
        assertEquals(
            listOf(
                FodmapStep.STEP1_RESTRICTION,
                FodmapStep.STEP2_REINTRODUCTION,
                FodmapStep.STEP3_PERSONALIZATION
            ),
            items.map { it.step }
        )
    }

    @Test
    fun notStartedHasEverythingUpcomingAndNothingOpenable() {
        val items = stepperItems(FodmapStep.NOT_STARTED, null)
        assertTrue(items.all { it.status == StepChipStatus.UPCOMING })
        assertTrue(items.none { it.isOpenable })
    }

    @Test
    fun step1ActiveMarksLaterStepsUpcoming() {
        assertEquals(
            listOf(StepChipStatus.ACTIVE, StepChipStatus.UPCOMING, StepChipStatus.UPCOMING),
            statuses(FodmapStep.STEP1_RESTRICTION, startedAt = 1L)
        )
    }

    @Test
    fun runningStep1AllowsPreviewingLaterSteps() {
        assertTrue(stepperItems(FodmapStep.STEP1_RESTRICTION, 1L).all { it.isOpenable })
    }

    @Test
    fun step1NotYetStartedDoesNotAllowPreview() {
        val items = stepperItems(FodmapStep.STEP1_RESTRICTION, null)
        assertTrue(items[0].isOpenable)
        assertFalse(items[1].isOpenable)
        assertFalse(items[2].isOpenable)
    }

    @Test
    fun step2MarksStep1DoneAndStep3Upcoming() {
        val items = stepperItems(FodmapStep.STEP2_REINTRODUCTION, 1L)
        assertEquals(
            listOf(StepChipStatus.DONE, StepChipStatus.ACTIVE, StepChipStatus.UPCOMING),
            items.map { it.status }
        )
        // Step 1 is closed once Step 2 starts: reopening it could restart or wipe the challenges.
        assertFalse(items[0].isOpenable)
        assertTrue(items[1].isOpenable)
        assertFalse(items[2].isOpenable)
    }

    @Test
    fun exitedLeavesEverythingUpcoming() {
        assertTrue(statuses(FodmapStep.EXITED, 1L).all { it == StepChipStatus.UPCOMING })
    }
}
