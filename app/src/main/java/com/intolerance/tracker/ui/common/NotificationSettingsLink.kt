package com.intolerance.tracker.ui.common

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.intolerance.tracker.R

/**
 * Shows a hint and a button to the system notification settings, but only when
 * notifications are turned off for this app. Shows nothing otherwise. The state is re-read every
 * time the screen resumes, so turning notifications on in Settings hides the hint on return.
 */
@Composable
fun NotificationSettingsLink() {
    val context = LocalContext.current
    var enabled by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    LifecycleResumeEffect(Unit) {
        enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }
    if (enabled) return

    Column {
        Text(stringResource(R.string.notifications_disabled_hint))
        TextButton(onClick = {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                // Unusual ROM without the settings screen: nothing sensible to open.
            }
        }) {
            Text(stringResource(R.string.open_notification_settings))
        }
    }
}
