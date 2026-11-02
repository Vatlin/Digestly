package com.intolerance.tracker.ui.fodmap

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.intolerance.tracker.R

private const val UI_PREFS_NAME = "fodmap_ui"
private const val KEY_NOTIFICATION_PERMISSION_ASKED = "notification_permission_asked"

/**
 * Explains the notification permission that challenge reminders need (Android 13+), and asks once.
 * The "asked" flag is stored, so reopening a Step screen does not show the explanation again.
 */
@Composable
internal fun NotificationPermissionPrompt(rationale: Int = R.string.permission_notifications_rationale) {
    val context = LocalContext.current
    var showPermissionRationale by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val prefs = context.getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            val asked = prefs.getBoolean(KEY_NOTIFICATION_PERMISSION_ASKED, false)
            if (!granted && !asked) {
                prefs.edit().putBoolean(KEY_NOTIFICATION_PERMISSION_ASKED, true).apply()
                showPermissionRationale = true
            }
        }
    }

    if (showPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showPermissionRationale = false },
            title = { Text(stringResource(R.string.permission_notifications_title)) },
            text = { Text(stringResource(rationale)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionRationale = false
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                ) {
                    Text(stringResource(R.string.permission_notifications_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionRationale = false }) {
                    Text(stringResource(R.string.permission_notifications_dismiss))
                }
            }
        )
    }
}
