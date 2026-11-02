package com.intolerance.tracker.domain.fodmap

import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity

/**
 * The answer recorded for one dose. A dose without one is stored as [UNANSWERED]. The stored values of
 * the two answers are kept from earlier builds, so existing data reads the same.
 */
enum class ChallengeResult(val stored: String) {
    TOLERATED("COMPLETED"),
    NOT_TOLERATED("STOPPED");

    companion object {
        const val UNANSWERED = "UNANSWERED"

        /** Null for [UNANSWERED] and for any value from an older build, which all count as unanswered. */
        fun fromStored(value: String): ChallengeResult? = entries.firstOrNull { it.stored == value }
    }
}

/** What a dose shows right now. Derived from the board, never stored. */
enum class DoseState { TOLERATED, NOT_TOLERATED, DUE, NOT_REACHED }

/**
 * Step 2 as it stands, derived from the recorded answers alone. Nothing here is stored, so no status
 * can fall out of sync with the answers.
 *
 * - A subgroup is open when it has an answer, no "not tolerated", and a dose still unanswered.
 * - Only one subgroup is open at a time. While one is open, its next dose is due and every other
 *   subgroup is locked.
 * - While none is open, the first dose of each untouched subgroup is due, so the user picks where to start.
 * - "Not tolerated" locks the rest of that subgroup only.
 */
class ChallengeBoard private constructor(doses: List<ChallengeSessionEntity>) {

    private val byId = doses.associateBy { it.id }
    private val results: Map<Long, ChallengeResult> = doses.mapNotNull { dose ->
        ChallengeResult.fromStored(dose.status)?.let { dose.id to it }
    }.toMap()
    // Doses arrive in sequence order, so subgroup keys stay in sequence order too.
    private val subgroups: Map<String, List<ChallengeSessionEntity>> = doses
        .groupBy { it.fodmapSubgroup }
        .mapValues { (_, subgroupDoses) -> subgroupDoses.sortedBy { it.dayNumber } }

    /** The one subgroup being challenged. If old data holds two, the one answered last wins. */
    val openSubgroup: String? = subgroups.keys
        .filter { isOpen(it) }
        .maxByOrNull { latestAnswerTime(it) }

    /**
     * Every dose the user can answer now: the next dose of the open subgroup, or the first dose of
     * each untouched subgroup while none is open.
     */
    private val dueDoses: List<ChallengeSessionEntity> = when (val open = openSubgroup) {
        null -> subgroups.keys.filter { !isTouched(it) }.map { subgroups.getValue(it).first() }
        else -> listOfNotNull(nextDose(open))
    }

    /** The first dose the user can answer now, or null when nothing is available. */
    val dueDose: ChallengeSessionEntity? = dueDoses.firstOrNull()

    /** The most recent answer, outlined in green on the timeline. */
    val lastAnsweredId: Long? = doses
        .filter { it.id in results }
        .maxWithOrNull(compareBy<ChallengeSessionEntity>({ it.completedAt ?: 0L }, { it.sequenceDay }))
        ?.id

    /** When the most recent answer was given, or null before any answer. */
    val lastAnsweredAt: Long? = doses
        .filter { it.id in results }
        .mapNotNull { it.completedAt }
        .maxOrNull()

    /** Subgroups nobody has started yet. */
    val untouchedSubgroups: List<String> = subgroups.keys.filter { !isTouched(it) }

    /**
     * Step 2 is complete once every subgroup is finished or stopped: none is open and none is untouched.
     * An empty board (rows missing or not loaded yet) is never complete.
     */
    val isComplete: Boolean = subgroups.isNotEmpty() && openSubgroup == null && untouchedSubgroups.isEmpty()

    /**
     * Rough count for the hub: doses still to answer, plus the rest days between the subgroups
     * still to test.
     */
    val estimatedDaysLeft: Int get() {
        val left = subgroups.keys.filter { !isStopped(it) && nextDose(it) != null }
        val remainingDoses = left.sumOf { subgroup -> subgroups.getValue(subgroup).count { it.id !in results } }
        return remainingDoses + REST_DAYS * (left.size - 1).coerceAtLeast(0)
    }

    fun stateOf(challengeId: Long): DoseState = when {
        results[challengeId] == ChallengeResult.TOLERATED -> DoseState.TOLERATED
        results[challengeId] == ChallengeResult.NOT_TOLERATED -> DoseState.NOT_TOLERATED
        dueDoses.any { it.id == challengeId } -> DoseState.DUE
        else -> DoseState.NOT_REACHED
    }

    /** True when the dose is locked because an earlier dose of its subgroup was not tolerated. */
    fun isBlocked(challengeId: Long): Boolean {
        val dose = byId[challengeId] ?: return false
        return stateOf(challengeId) == DoseState.NOT_REACHED && isStopped(dose.fodmapSubgroup)
    }

    /**
     * A result can be cleared only on the latest answer of its subgroup, and only while that subgroup
     * is the open one or no subgroup is open.
     */
    fun canReset(challengeId: Long): Boolean {
        val dose = byId[challengeId] ?: return false
        if (challengeId !in results) return false
        val latest = subgroups.getValue(dose.fodmapSubgroup).last { it.id in results }
        return latest.id == challengeId && (openSubgroup == null || openSubgroup == dose.fodmapSubgroup)
    }

    private fun isTouched(subgroup: String): Boolean = subgroups.getValue(subgroup).any { it.id in results }

    private fun isStopped(subgroup: String): Boolean =
        subgroups.getValue(subgroup).any { results[it.id] == ChallengeResult.NOT_TOLERATED }

    /** First dose of the subgroup without an answer, or null when every dose is answered. */
    private fun nextDose(subgroup: String): ChallengeSessionEntity? =
        subgroups.getValue(subgroup).firstOrNull { it.id !in results }

    private fun isOpen(subgroup: String): Boolean =
        !isStopped(subgroup) && isTouched(subgroup) && nextDose(subgroup) != null

    private fun latestAnswerTime(subgroup: String): Long =
        subgroups.getValue(subgroup).filter { it.id in results }.maxOfOrNull { it.completedAt ?: 0L } ?: 0L

    companion object {
        /** Rest days between two subgroups, as the protocol asks. */
        const val REST_DAYS = 3

        fun from(challenges: List<ChallengeSessionEntity>): ChallengeBoard =
            ChallengeBoard(challenges.sortedBy { it.sequenceDay })
    }
}
