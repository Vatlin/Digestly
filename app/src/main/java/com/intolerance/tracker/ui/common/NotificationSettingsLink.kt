package com.intolerance.tracker.ui.common

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.NotificationManagerCompat
import com.intolerance.tracker.R

/**
 * Shows a hint and a button to the system notification settings, but only when
 * notifications are turned off for this app. Shows nothing otherwise.
 */
@Composable
fun NotificationSettingsLink() {
    val context = LocalContext.current
    if (NotificationManagerCompat.from(context).areNotificationsEnabled()) return

    Column {
        Text(stringResource(R.string.notifications_disabled_hint))
        TextButton(onClick = {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            context.startActivity(intent)
        }) {
            Text(stringResource(R.string.open_notification_settings))
        }
    }
}
