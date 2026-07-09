package com.intolerance.tracker.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import com.intolerance.tracker.data.local.dao.FodmapDao
import com.intolerance.tracker.domain.fodmap.ChallengeStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class FodmapChallengeAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var fodmapDao: FodmapDao
    @Inject lateinit var notificationHelper: FodmapNotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        val challengeId = intent.getLongExtra(EXTRA_CHALLENGE_ID, -1L)
        if (challengeId < 0) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val challenge = fodmapDao.getChallengeById(challengeId) ?: return@launch
                val status = ChallengeStatus.fromStored(challenge.status) ?: return@launch
                if (status in ACTIVE_STATUSES && challenge.completedAt == null) {
                    notificationHelper.showChallengeReminder(challenge)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_CHALLENGE_ID = "challenge_id"
        const val EXTRA_SUBGROUP = "subgroup"
        const val EXTRA_DAY_NUMBER = "day_number"
        const val ACTION_CHALLENGE_REMINDER = "com.intolerance.tracker.CHALLENGE_REMINDER"

        private val ACTIVE_STATUSES = setOf(ChallengeStatus.PENDING, ChallengeStatus.SCHEDULED)
    }
}
