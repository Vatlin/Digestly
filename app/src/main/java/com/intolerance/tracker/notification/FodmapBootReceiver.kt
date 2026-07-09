package com.intolerance.tracker.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.intolerance.tracker.data.repository.FodmapNotificationScheduler
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FodmapBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        val scheduler = EntryPointAccessors.fromApplication(
            context.applicationContext,
            FodmapBootReceiverEntryPoint::class.java
        ).notificationScheduler()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                scheduler.rescheduleAll()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
