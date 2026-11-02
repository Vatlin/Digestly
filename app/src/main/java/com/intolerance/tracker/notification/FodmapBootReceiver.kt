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
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            intent.action != Intent.ACTION_TIMEZONE_CHANGED &&
            intent.action != Intent.ACTION_TIME_CHANGED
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
                // Saved state we cannot read must not crash the boot or update path.
                runCatching { scheduler.rescheduleAll() }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
