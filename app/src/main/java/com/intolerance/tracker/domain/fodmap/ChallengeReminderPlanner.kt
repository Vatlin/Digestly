package com.intolerance.tracker.domain.fodmap

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * When Step 2 should remind the user, and which dose the reminder is about. Pure: the caller supplies
 * the board and the clock.
 *
 * - A subgroup is open: its due dose is reminded on the morning after the latest answer. If that
 *   morning has passed, the next 08:00 is used instead.
 * - No subgroup is open: the next subgroup is reminded on the fourth morning after the latest answer,
 *   which leaves the three rest days. Before any answer, the reminder is the morning after the step
 *   started. If that morning has passed (alarm already fired, phone off, app opened later), the
 *   next 08:00 is used so the reminder keeps coming until the user answers.
 */
object ChallengeReminderPlanner {

    data class Reminder(val challengeId: Long, val triggerAt: Long)

    private val MORNING: LocalTime = LocalTime.of(8, 0)

    fun plan(
        board: ChallengeBoard,
        stepStartedAt: Long?,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Reminder? {
        val due = board.dueDose ?: return null
        val triggerAt = if (board.openSubgroup != null) {
            val morning = morningAfter(board.lastAnsweredAt ?: now, 1, zone)
            if (morning > now) morning else nextMorning(now, zone)
        } else {
            val restOver = board.lastAnsweredAt
                ?.let { morningAfter(it, ChallengeBoard.REST_DAYS + 1, zone) }
                ?: morningAfter(stepStartedAt ?: now, 1, zone)
            if (restOver > now) restOver else nextMorning(now, zone)
        }
        return Reminder(due.id, triggerAt)
    }

    /** 08:00 on the day [days] after the day of [anchor]. */
    private fun morningAfter(anchor: Long, days: Int, zone: ZoneId): Long =
        Instant.ofEpochMilli(anchor).atZone(zone).toLocalDate()
            .plusDays(days.toLong())
            .atTime(MORNING)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

    /** The first 08:00 strictly after [now]. */
    private fun nextMorning(now: Long, zone: ZoneId): Long {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val todayMorning = today.atTime(MORNING).atZone(zone).toInstant().toEpochMilli()
        return if (todayMorning > now) todayMorning else morningAfter(now, 1, zone)
    }
}
