package com.intolerance.tracker.ui.common

private val SEVERITY_ORDER = listOf("LOW", "MODERATE", "HIGH")

/** Highest FODMAP level among [levels], ignoring blank or unrecognised values; null if none are rated. */
fun worstFodmapLevel(levels: List<String>): String? =
    levels.filter { it in SEVERITY_ORDER }.maxByOrNull { SEVERITY_ORDER.indexOf(it) }

fun isRatedFodmapLevel(level: String): Boolean = level in SEVERITY_ORDER
