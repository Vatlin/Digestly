package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity

internal sealed class Step2TimelineItem {
    abstract val key: String

    data class Challenge(val challenge: ChallengeSessionEntity) : Step2TimelineItem() {
        override val key: String = "challenge_${challenge.id}"
    }

    data class Washout(val fromDay: Int, val toDay: Int) : Step2TimelineItem() {
        override val key: String = "washout_${fromDay}_$toDay"
    }
}

internal fun buildStep2Timeline(
    challenges: List<ChallengeSessionEntity>
): List<Step2TimelineItem> {
    if (challenges.isEmpty()) return emptyList()
    val sorted = challenges.sortedBy { it.sequenceDay }
    val items = mutableListOf<Step2TimelineItem>()
    var previousSubgroup = sorted.first().fodmapSubgroup
    sorted.forEach { challenge ->
        if (challenge.fodmapSubgroup != previousSubgroup) {
            val gapStart = (challenge.sequenceDay - 3).coerceAtLeast(1)
            val gapEnd = challenge.sequenceDay - 1
            if (gapEnd >= gapStart) {
                items.add(Step2TimelineItem.Washout(gapStart, gapEnd))
            }
            previousSubgroup = challenge.fodmapSubgroup
        }
        items.add(Step2TimelineItem.Challenge(challenge))
    }
    return items
}

internal fun step2TimelineScrollIndex(
    timelineItems: List<Step2TimelineItem>,
    challengeId: Long,
    headerItemCount: Int
): Int? {
    val timelineIndex = timelineItems.indexOfFirst { item ->
        item is Step2TimelineItem.Challenge && item.challenge.id == challengeId
    }
    return if (timelineIndex >= 0) headerItemCount + timelineIndex else null
}
