package com.intolerance.tracker.domain.fodmap

object FodmapSubgroupGroups {
    val ALL_SUBGROUPS = listOf(
        "LACTOSE",
        "EXCESS_FRUCTOSE",
        "SORBITOL",
        "MANNITOL",
        "GOS",
        "FRUCTANS"
    )

    fun ingredientGroupTag(subgroup: String): String = when (subgroup.uppercase()) {
        "LACTOSE" -> "lactose"
        "EXCESS_FRUCTOSE" -> "fructose"
        "SORBITOL" -> "sorbitol"
        "MANNITOL" -> "mannitol"
        "GOS" -> "GOS"
        "FRUCTANS" -> "fructans"
        else -> subgroup.lowercase()
    }

    /** Groups the diary analysis reports on. Sorbitol and mannitol pool into POLYOLS so each group gathers more meals. */
    val ANALYSIS_GROUPS = listOf("FRUCTANS", "GOS", "LACTOSE", "EXCESS_FRUCTOSE", "POLYOLS")

    /** Maps an ingredient's `fodmapGroups` tag to one of [ANALYSIS_GROUPS], or null when unknown. */
    fun analysisGroupForTag(tag: String): String? = when (tag.trim().lowercase()) {
        "fructans" -> "FRUCTANS"
        "gos" -> "GOS"
        "lactose" -> "LACTOSE"
        "fructose", "excess_fructose" -> "EXCESS_FRUCTOSE"
        "sorbitol", "mannitol", "polyols" -> "POLYOLS"
        else -> null
    }
}
