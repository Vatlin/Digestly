package com.intolerance.tracker.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.intolerance.tracker.MainActivity
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.ui.navigation.Routes
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FodmapNotificationHelper @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private val notificationManager = NotificationManagerCompat.from(context)

    fun ensureChannelsCreated() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Re-creating an existing channel only refreshes its name/description, so these follow the language.
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_CHALLENGE,
                context.getString(R.string.channel_challenge_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_challenge_description)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_PHASE,
                context.getString(R.string.channel_phase_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_phase_description)
            }
        )
    }

    fun showChallengeReminder(challenge: ChallengeSessionEntity) {
        ensureChannelsCreated()
        val body = context.getString(
            R.string.notif_challenge_body,
            formatSubgroup(challenge.fodmapSubgroup),
            challenge.dayNumber,
            challenge.challengeFood,
            challenge.portionText
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_CHALLENGE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_challenge_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                // The lock screen shows the title only: the food and portion are health details.
                NotificationCompat.Builder(context, CHANNEL_CHALLENGE)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(context.getString(R.string.notif_challenge_title))
                    .build()
            )
            .setAutoCancel(true)
            .setContentIntent(createChallengePendingIntent(challenge.id))
            .build()
        notificationManager.notify(challenge.id.toInt(), notification)
    }

    fun showPhaseReminder(day: Int) {
        ensureChannelsCreated()
        val body = context.getString(R.string.notif_phase_body, day)
        val notification = NotificationCompat.Builder(context, CHANNEL_PHASE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.notif_phase_title))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(createPhasePendingIntent())
            .build()
        notificationManager.notify(PHASE_NOTIFICATION_ID_BASE + day, notification)
    }

    private fun createChallengePendingIntent(challengeId: Long): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_NAV_ROUTE, Routes.FODMAP_STEP2)
            putExtra(MainActivity.EXTRA_CHALLENGE_ID, challengeId)
        }
        return PendingIntent.getActivity(
            context,
            challengeId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createPhasePendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_NAV_ROUTE, Routes.FODMAP_STEP1)
        }
        return PendingIntent.getActivity(
            context,
            PHASE_PENDING_INTENT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun formatSubgroup(subgroup: String): String = when (subgroup.uppercase()) {
        "LACTOSE" -> context.getString(R.string.subgroup_lactose)
        "EXCESS_FRUCTOSE" -> context.getString(R.string.subgroup_excess_fructose)
        "SORBITOL" -> context.getString(R.string.subgroup_sorbitol)
        "MANNITOL" -> context.getString(R.string.subgroup_mannitol)
        "GOS" -> context.getString(R.string.subgroup_gos)
        "FRUCTANS" -> context.getString(R.string.subgroup_fructans)
        "POLYOLS" -> context.getString(R.string.subgroup_polyols)
        else -> subgroup.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
    }

    companion object {
        const val CHANNEL_CHALLENGE = "fodmap_challenge_reminders"
        const val CHANNEL_PHASE = "fodmap_phase_reminders"
        private const val PHASE_NOTIFICATION_ID_BASE = 1000
        private const val PHASE_PENDING_INTENT_REQUEST_CODE = 9001
    }
}
