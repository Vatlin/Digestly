package com.intolerance.tracker

import android.app.PendingIntent
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.domain.fodmap.ChallengeBoard
import com.intolerance.tracker.domain.fodmap.ChallengeResult
import com.intolerance.tracker.notification.FodmapChallengeAlarmReceiver
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/** Step 2 hand-over rules and the single Step 2 reminder alarm, on a real database and AlarmManager. */
@RunWith(AndroidJUnit4::class)
class FodmapProgramTest {
    private lateinit var env: TestEnvironment

    @Before
    fun setUp() {
        env = TestEnvironment()
        runBlocking { env.settings.setFodmapRemindersEnabled(true) }
    }

    @After
    fun tearDown() = env.close()

    private fun startStep2(startedDaysAgo: Long = 0) = runBlocking {
        val started = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(startedDaysAgo)
        env.db.fodmapDao().insertProgress(
            FodmapProgressEntity(currentStep = FodmapStep.STEP1_RESTRICTION.name, stepStartedAt = started)
        )
        env.fodmap.startStep2()
        // startStep2 stamps "now"; move the start back to model an older program.
        val progress = env.db.fodmapDao().getProgress()!!
        env.db.fodmapDao().updateProgress(progress.copy(stepStartedAt = started))
        env.scheduler.syncChallengeReminders()
    }

    private fun alarmIsArmed(): Boolean {
        val intent = Intent(env.context, FodmapChallengeAlarmReceiver::class.java)
            .setAction(FodmapChallengeAlarmReceiver.ACTION_CHALLENGE_REMINDER)
        // Request code of the single Step 2 reminder (FodmapNotificationScheduler.REMINDER_REQUEST_CODE).
        return PendingIntent.getBroadcast(
            env.context, 7101, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) != null
    }

    @Test
    fun startStep3_isRefusedOutsideStep2() {
        runBlocking { env.fodmap.ensureInitialized() }
        assertFalse(runBlocking { env.fodmap.startStep3() })
    }

    @Test
    fun startStep3_isRefusedWhileDosesAreOpenAndAcceptedOnceAllAreAnswered() {
        startStep2()
        assertFalse(runBlocking { env.fodmap.startStep3() })

        runBlocking {
            while (true) {
                val due = ChallengeBoard.from(env.db.fodmapDao().getAllChallengesOrdered()).dueDose ?: break
                env.fodmap.answerChallenge(due.id, ChallengeResult.TOLERATED)
            }
        }

        assertTrue(runBlocking { env.fodmap.startStep3() })
        assertEquals(FodmapStep.STEP3_PERSONALIZATION.name, runBlocking { env.db.fodmapDao().getProgress() }?.currentStep)
        assertFalse("Step 3 clears the reminder", alarmIsArmed())
    }

    @Test
    fun reminder_isArmedDuringStep2() {
        startStep2()
        assertTrue(alarmIsArmed())
    }

    @Test
    fun reminder_isStillArmedWhenTheFirstMorningWasMissed() {
        // Step 2 began ten days ago and nothing was answered: the planned morning is long past.
        startStep2(startedDaysAgo = 10)
        assertNotNull(runBlocking { env.db.fodmapDao().getProgress() })
        assertTrue(alarmIsArmed())
    }

    @Test
    fun reminder_isCancelledWhenRemindersAreTurnedOff() {
        startStep2()
        runBlocking {
            env.settings.setFodmapRemindersEnabled(false)
            env.scheduler.syncChallengeReminders()
        }
        assertFalse(alarmIsArmed())
    }
}
