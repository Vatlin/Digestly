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
}
