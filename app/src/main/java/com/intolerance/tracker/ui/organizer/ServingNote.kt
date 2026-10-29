package com.intolerance.tracker.ui.organizer

data class ServingPortion(
    val amount: String,
    val level: String?,
    val groups: List<String>
)

private val LEVELS = setOf("LOW", "MODERATE", "HIGH")
private val KNOWN_GROUPS = setOf(
    "lactose", "excess_fructose", "sorbitol", "mannitol", "gos", "fructans", "polyols"
)

// Longest phrases first so "seeds from" wins over "seeds"; whole words only.
private val FR_AMOUNT_WORDS = listOf(
    "seeds from" to "graines de",
    "up to" to "jusqu'à",
    "tablespoon" to "c. à soupe",
    "tablespoons" to "c. à soupe",
    "cups" to "tasses",
    "cup" to "tasse",
    "stalk" to "branche",
    "spears" to "pointes",
    "pods" to "cosses",
    "fresh" to "frais",
    "whole" to "entiers",
    "small" to "petit",
    "seeds" to "graines",
    "cob" to "épi"
).map { (en, fr) -> Regex("\\b${Regex.escape(en)}\\b") to fr }

/** Best-effort French rendering of the English serving amounts bundled in the data; unknown words are left as-is. */
fun localizeAmountFr(amount: String): String =
    FR_AMOUNT_WORDS.fold(amount) { acc, (pattern, fr) -> pattern.replace(acc, fr) }

/**
 * Parses notes such as `1/2 cup (MODERATE fructans); up to 1/2 cup (MODERATE gos)` into portions.
 * Returns null for plain notes (`1 cup`) and for anything that does not fit the format,
 * so the caller can fall back to showing the raw text.
 */
fun parseServingPortions(note: String): List<ServingPortion>? {
    if (note.isBlank() || !note.contains('(')) return null
    val parsed = note.split(';').map { part ->
        val trimmed = part.trim()
        val open = trimmed.indexOf('(')
        if (open <= 0 || !trimmed.endsWith(")")) return null
        val amount = trimmed.substring(0, open).trim()
        val tokens = trimmed.substring(open + 1, trimmed.length - 1).trim().split(Regex("\\s+"))
        if (amount.isEmpty() || tokens.size > 2 || tokens.first().isEmpty()) return null
        val first = tokens.first()
        val level = first.uppercase().takeIf { it in LEVELS }
        val context = (if (level != null) tokens.getOrNull(1) else first)?.lowercase()
        if (level == null && tokens.size > 1) return null
        ServingPortion(
            amount = amount,
            level = level,
            groups = listOfNotNull(context?.takeIf { it in KNOWN_GROUPS })
        )
    }
    // Same amount and level listed once per FODMAP group: show one row with all groups.
    return parsed
        .groupBy { it.amount to it.level }
        .map { (key, items) ->
            ServingPortion(key.first, key.second, items.flatMap { it.groups }.distinct())
        }
}
