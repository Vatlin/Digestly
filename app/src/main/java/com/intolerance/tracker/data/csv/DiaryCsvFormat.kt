package com.intolerance.tracker.data.csv

object DiaryCsvFormat {
    const val VERSION = 2
    const val VERSION_HEADER = "# fodmap_guide_export version=$VERSION"

    const val SECTION_MEALS = "[MEALS]"
    const val SECTION_OUTCOMES = "[OUTCOMES]"
    const val SECTION_FODMAP = "[FODMAP_PROGRESS]"

    private val LEGACY_MEALS_MARKERS = setOf("=== MEALS ===", "=== REPAS ===")
    private val LEGACY_OUTCOMES_MARKERS = setOf("=== OUTCOMES ===", "=== SYMPTÔMES ===", "=== SYMPTOMES ===")
    private val LEGACY_FODMAP_MARKERS = setOf("=== FODMAP PROGRESS ===", "=== PROGRESSION FODMAP ===")

    val MEAL_HEADERS_V2 = listOf(
        "id", "timestamp_epoch", "timestamp", "meal_type", "notes", "ingredients"
    )
    val MEAL_HEADERS_V1 = listOf("id", "timestamp", "meal_type", "notes", "ingredients")

    val OUTCOME_HEADERS_V2 = listOf(
        "id", "timestamp_epoch", "timestamp", "gas", "bristol", "mode", "notes"
    )
    val OUTCOME_HEADERS_V1 = listOf("id", "timestamp", "gas", "bristol", "mode", "notes")

    val FODMAP_HEADERS = listOf(
        "step", "started_at", "onboarding_completed", "eligibility_passed", "first_line_completed",
        "lactose_tolerance", "excess_fructose_tolerance", "sorbitol_tolerance", "mannitol_tolerance",
        "gos_tolerance", "fructans_tolerance", "last_retest_reminder_at"
    )

    enum class Section {
        MEALS, OUTCOMES, FODMAP_PROGRESS
    }

    fun detectSection(line: String): Section? {
        val trimmed = line.trim()
        return when {
            trimmed == SECTION_MEALS || trimmed in LEGACY_MEALS_MARKERS -> Section.MEALS
            trimmed == SECTION_OUTCOMES || trimmed in LEGACY_OUTCOMES_MARKERS -> Section.OUTCOMES
            trimmed == SECTION_FODMAP || trimmed in LEGACY_FODMAP_MARKERS -> Section.FODMAP_PROGRESS
            else -> null
        }
    }

    fun isHeaderRow(line: String): Boolean {
        val trimmed = line.trim()
        if (trimmed.equals("id,timestamp_epoch,timestamp,meal_type,notes,ingredients", ignoreCase = true)) {
            return true
        }
        if (trimmed.equals("id,timestamp,meal_type,notes,ingredients", ignoreCase = true)) {
            return true
        }
        if (trimmed.equals("id,timestamp_epoch,timestamp,gas,bristol,mode,notes", ignoreCase = true)) {
            return true
        }
        if (trimmed.equals("id,timestamp,gas,bristol,mode,notes", ignoreCase = true)) {
            return true
        }
        if (trimmed.equals("step,started_at", ignoreCase = true)) {
            return true
        }
        if (trimmed.startsWith("step,started_at,", ignoreCase = true)) {
            return true
        }
        return false
    }

    fun shouldSkipLine(line: String): Boolean {
        val trimmed = line.trim()
        return trimmed.isEmpty() || trimmed.startsWith("#")
    }

    fun escapeCsvField(value: String): String {
        val needsQuotes = value.any { it == '"' || it == ',' || it == '\n' || it == '\r' }
        if (!needsQuotes) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }

    fun formatCsvRow(fields: List<String>): String =
        fields.joinToString(",") { escapeCsvField(it) }

    fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                inQuotes -> when {
                    ch == '"' && i + 1 < line.length && line[i + 1] == '"' -> {
                        current.append('"')
                        i += 2
                        continue
                    }
                    ch == '"' -> inQuotes = false
                    else -> current.append(ch)
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    data class IngredientEntry(
        val externalId: String = "",
        val name: String,
        val quantityNote: String = ""
    )

    fun encodeIngredientEntry(externalId: String, name: String, quantityNote: String): String =
        listOf(externalId, name, quantityNote).joinToString("|")

    fun parseIngredientEntries(raw: String): List<IngredientEntry> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val trimmed = entry.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            val parts = trimmed.split("|", limit = 3)
            when (parts.size) {
                1 -> IngredientEntry(name = parts[0].trim())
                2 -> IngredientEntry(
                    externalId = parts[0].trim(),
                    name = parts[1].trim()
                )
                else -> IngredientEntry(
                    externalId = parts[0].trim(),
                    name = parts[1].trim(),
                    quantityNote = parts[2].trim()
                )
            }
        }
    }

    fun isMealRowV2(headers: List<String>): Boolean =
        headers.any { it.equals("timestamp_epoch", ignoreCase = true) } &&
            headers.any { it.equals("ingredients", ignoreCase = true) }

    fun isOutcomeRowV2(headers: List<String>): Boolean =
        headers.any { it.equals("timestamp_epoch", ignoreCase = true) } &&
            headers.any { it.equals("mode", ignoreCase = true) }
}
