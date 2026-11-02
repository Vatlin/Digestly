package com.intolerance.tracker.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.intolerance.tracker.data.repository.FodmapNotificationScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class FodmapChallengeAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var notificationScheduler: FodmapNotificationScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_CHALLENGE_REMINDER) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                notificationScheduler.onChallengeAlarm()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_CHALLENGE_REMINDER = "com.intolerance.tracker.CHALLENGE_REMINDER"
    }
}
