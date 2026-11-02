package com.intolerance.tracker.ui.fodmap

import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity

internal sealed class Step2TimelineItem {
    abstract val key: String

    data class Challenge(val challenge: ChallengeSessionEntity) : Step2TimelineItem() {
        override val key: String = "challenge_${challenge.id}"
    }

    /** The rest period shown before [beforeSubgroup]'s first dose. */
    data class Washout(val beforeSubgroup: String) : Step2TimelineItem() {
        override val key: String = "washout_$beforeSubgroup"
    }
}

internal fun buildStep2Timeline(
    challenges: List<ChallengeSessionEntity>
): List<Step2TimelineItem> {
    val items = mutableListOf<Step2TimelineItem>()
    var previousSubgroup: String? = null
    challenges.sortedBy { it.sequenceDay }.forEach { challenge ->
        if (previousSubgroup != null && challenge.fodmapSubgroup != previousSubgroup) {
            items.add(Step2TimelineItem.Washout(challenge.fodmapSubgroup))
        }
        previousSubgroup = challenge.fodmapSubgroup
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
