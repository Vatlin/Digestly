package com.intolerance.tracker.domain.model

object BristolScale {
    const val TYPE_MIN = 1
    const val TYPE_MAX = 7

    /** Types 1–2 (hard, constipated stool) always count as a symptom, whatever the loose-stool threshold. */
    const val CONSTIPATION_MAX = 2

    /** A stool is a symptom when it is hard (types 1–2) or at/above the user's loose-stool [threshold]. */
    fun isSymptom(type: Int, threshold: Int): Boolean =
        type in TYPE_MIN..CONSTIPATION_MAX || type >= threshold
}
