package com.intolerance.tracker.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.intolerance.tracker.R
import com.intolerance.tracker.data.csv.DiaryCsvFormat
import com.intolerance.tracker.data.local.AppDatabase
import com.intolerance.tracker.data.local.dao.FodmapDao
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.data.local.entity.FodmapTolerance
import com.intolerance.tracker.data.local.entity.MealType
import com.intolerance.tracker.data.local.entity.OutcomeLogMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.Reader
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImportRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val diaryRepository: DiaryRepository,
    private val ingredientRepository: IngredientRepository,
    private val fodmapDao: FodmapDao,
    private val database: AppDatabase
) {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    private companion object {
        const val MAX_IMPORT_CHARS = 20_000_000
    }

    suspend fun importCsv(uri: Uri, replaceExisting: Boolean): ImportResult = withContext(Dispatchers.IO) {
        val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { readCapped(it) }
            ?: throw ImportException(context.getString(R.string.import_err_read_file))

        val parsed = parseCsv(content)
        if (parsed.meals.isEmpty() && parsed.outcomes.isEmpty() && parsed.fodmapProgress == null) {
            throw ImportException(context.getString(R.string.import_err_no_data))
        }

        val warnings = mutableListOf<String>()
        warnings.addAll(parsed.warnings)

        var mealsImported = 0
        var outcomesImported = 0
        var fodmapImported = false

        // A progress-only file must not wipe the diary it does not contain.
        val replaceDiary = replaceExisting && (parsed.meals.isNotEmpty() || parsed.outcomes.isNotEmpty())

        // One transaction: if anything below throws, the delete of existing data is rolled back too.
        database.withTransaction {
            if (replaceDiary) {
                diaryRepository.deleteAllMeals()
                diaryRepository.deleteAllOutcomes()
            }

            mealsImported = importMeals(parsed.meals, warnings)
            outcomesImported = importOutcomes(parsed.outcomes, warnings)
            fodmapImported = importProgress(parsed.fodmapProgress, warnings)

            // Replacing everything with nothing would silently wipe the diary: roll back instead.
            if (replaceDiary && mealsImported == 0 && outcomesImported == 0) {
                throw ImportException(context.getString(R.string.import_err_no_data))
            }
        }

        diaryRepository.migrateGasScaleIfNeeded()

        ImportResult(
            mealsImported = mealsImported,
            outcomesImported = outcomesImported,
            fodmapImported = fodmapImported,
            warnings = warnings
        )
    }

    private suspend fun importMeals(meals: List<ParsedMeal>, warnings: MutableList<String>): Int {
        var imported = 0
        for (meal in meals) {
            runCatching {
                val ingredientIds = mutableListOf<Long>()
                val quantityNotes = mutableMapOf<Long, String>()
                for (entry in meal.ingredients) {
                    val resolved = resolveIngredient(entry, warnings)
                    ingredientIds.add(resolved)
                    if (entry.quantityNote.isNotBlank()) {
                        quantityNotes[resolved] = DiaryCsvFormat.unguardFormula(entry.quantityNote)
                    }
                }
                diaryRepository.importMeal(
                    id = meal.id,
                    occurredAt = meal.occurredAt,
                    mealType = meal.mealType,
                    ingredientIds = ingredientIds,
                    notes = meal.notes,
                    quantityNotes = quantityNotes
                )
                imported++
            }.onFailure { e ->
                if (e is CancellationException) throw e
                warnings.add(context.getString(R.string.import_warn_meal_row, meal.id, failureReason(e)))
            }
        }
        return imported
    }

    private suspend fun importOutcomes(outcomes: List<ParsedOutcome>, warnings: MutableList<String>): Int {
        var imported = 0
        for (outcome in outcomes) {
            runCatching {
                diaryRepository.importOutcome(
                    id = outcome.id,
                    occurredAt = outcome.occurredAt,
                    gasLevel = outcome.gasLevel,
                    bristolType = outcome.bristolType,
                    logMode = outcome.logMode,
                    notes = outcome.notes
                )
                imported++
            }.onFailure { e ->
                if (e is CancellationException) throw e
                warnings.add(context.getString(R.string.import_warn_outcome_row, outcome.id, failureReason(e)))
            }
        }
        return imported
    }

    private suspend fun importProgress(progress: FodmapProgressEntity?, warnings: MutableList<String>): Boolean {
        if (progress == null) return false
        return runCatching { fodmapDao.insertProgress(progress) }
            .onFailure { e ->
                if (e is CancellationException) throw e
                warnings.add(context.getString(R.string.import_warn_progress, failureReason(e)))
            }
            .isSuccess
    }

    private fun failureReason(e: Throwable): String =
        e.message ?: context.getString(R.string.import_warn_failed)

    /** Reads at most [MAX_IMPORT_CHARS] characters; fails instead of buffering an oversized file. */
    private fun readCapped(reader: Reader): String {
        val out = StringBuilder()
        val buffer = CharArray(8192)
        while (true) {
            val n = reader.read(buffer)
            if (n < 0) break
            out.append(buffer, 0, n)
            if (out.length > MAX_IMPORT_CHARS) {
                throw ImportException(context.getString(R.string.import_err_read_file))
            }
        }
        return out.toString()
    }

    private suspend fun resolveIngredient(
        entry: DiaryCsvFormat.IngredientEntry,
        warnings: MutableList<String>
    ): Long {
        val name = DiaryCsvFormat.unguardFormula(entry.name.trim())
        require(name.isNotBlank()) { context.getString(R.string.import_err_blank_ingredient) }

        if (entry.externalId.isNotBlank()) {
            ingredientRepository.getByExternalId(entry.externalId)?.let { return it.id }
        }

        val exactMatch = ingredientRepository.search(name, limit = 20)
            .firstOrNull { it.name.equals(name, ignoreCase = true) }
        if (exactMatch != null) return exactMatch.id

        val externalId = ingredientRepository.addCustomIngredient(name, "condiment", "MODERATE")
        val created = ingredientRepository.getByExternalId(externalId)
            ?: throw ImportException(context.getString(R.string.import_err_create_ingredient, name))
        warnings.add(context.getString(R.string.import_warn_created_ingredient, name))
        return created.id
    }

    private data class ParsedMeal(
        val id: Long,
        val occurredAt: Long,
        val mealType: MealType,
        val notes: String,
        val ingredients: List<DiaryCsvFormat.IngredientEntry>
    )

    private data class ParsedOutcome(
        val id: Long,
        val occurredAt: Long,
        val gasLevel: Int?,
        val bristolType: Int?,
        val logMode: OutcomeLogMode,
        val notes: String
    )

    private data class ParsedCsv(
        val meals: List<ParsedMeal>,
        val outcomes: List<ParsedOutcome>,
        val fodmapProgress: FodmapProgressEntity?,
        val warnings: List<String>
    )

    private fun parseCsv(content: String): ParsedCsv {
        val meals = mutableListOf<ParsedMeal>()
        val outcomes = mutableListOf<ParsedOutcome>()
        val warnings = mutableListOf<String>()
        var fodmapProgress: FodmapProgressEntity? = null

        var currentSection: DiaryCsvFormat.Section? = null
        var currentHeaders: List<String> = emptyList()

        DiaryCsvFormat.splitRecords(content).forEach { rawLine ->
            if (DiaryCsvFormat.shouldSkipLine(rawLine)) return@forEach

            val line = rawLine.trimEnd('\r')
            DiaryCsvFormat.detectSection(line)?.let { section ->
                currentSection = section
                currentHeaders = emptyList()
                return@forEach
            }

            if (DiaryCsvFormat.isHeaderRow(line)) {
                currentHeaders = DiaryCsvFormat.parseCsvLine(line).map { it.trim() }
                return@forEach
            }

            val fields = DiaryCsvFormat.parseCsvLine(line)
            when (currentSection) {
                DiaryCsvFormat.Section.MEALS -> parseMealRow(fields, currentHeaders, warnings)?.let { meals.add(it) }
                DiaryCsvFormat.Section.OUTCOMES -> parseOutcomeRow(fields, currentHeaders, warnings)?.let { outcomes.add(it) }
                DiaryCsvFormat.Section.FODMAP_PROGRESS -> {
                    fodmapProgress = parseFodmapRow(fields, currentHeaders, warnings)
                }
                null -> Unit
            }
        }

        return ParsedCsv(meals, outcomes, fodmapProgress, warnings)
    }

    private fun parseMealRow(
        fields: List<String>,
        headers: List<String>,
        warnings: MutableList<String>
    ): ParsedMeal? {
        if (headers.isEmpty()) return null
        val map = headers.mapIndexed { index, header -> header.lowercase() to fields.getOrNull(index).orEmpty() }.toMap()

        val id = map["id"]?.toLongOrNull() ?: run {
            warnings.add(context.getString(R.string.import_warn_meal_bad_id))
            return null
        }
        val occurredAt = parseTimestamp(map) ?: run {
            warnings.add(context.getString(R.string.import_warn_meal_bad_time, id))
            return null
        }
        val mealType = MealType.fromStored(map["meal_type"].orEmpty())
        val notes = DiaryCsvFormat.unguardFormula(map["notes"].orEmpty())
        val ingredients = DiaryCsvFormat.parseIngredientEntries(map["ingredients"].orEmpty())

        return ParsedMeal(id, occurredAt, mealType, notes, ingredients)
    }

    private fun parseOutcomeRow(
        fields: List<String>,
        headers: List<String>,
        warnings: MutableList<String>
    ): ParsedOutcome? {
        if (headers.isEmpty()) return null
        val map = headers.mapIndexed { index, header -> header.lowercase() to fields.getOrNull(index).orEmpty() }.toMap()

        val id = map["id"]?.toLongOrNull() ?: run {
            warnings.add(context.getString(R.string.import_warn_outcome_bad_id))
            return null
        }
        val occurredAt = parseTimestamp(map) ?: run {
            warnings.add(context.getString(R.string.import_warn_outcome_bad_time, id))
            return null
        }
        val gasLevel = map["gas"]?.toIntOrNull()?.takeIf { it >= 1 }
        val bristolType = map["bristol"]?.toIntOrNull()?.takeIf { it in 1..7 }
        val logMode = runCatching {
            OutcomeLogMode.valueOf(map["mode"].orEmpty().ifBlank { OutcomeLogMode.COMBINED.name })
        }.getOrElse {
            warnings.add(context.getString(R.string.import_warn_outcome_mode, id))
            OutcomeLogMode.COMBINED
        }
        val notes = DiaryCsvFormat.unguardFormula(map["notes"].orEmpty())

        return ParsedOutcome(id, occurredAt, gasLevel, bristolType, logMode, notes)
    }

    private fun parseFodmapRow(
        fields: List<String>,
        headers: List<String>,
        warnings: MutableList<String>
    ): FodmapProgressEntity? {
        if (headers.isEmpty() || fields.isEmpty()) return null
        val map = headers.mapIndexed { index, header -> header.lowercase() to fields.getOrNull(index).orEmpty() }.toMap()

        return runCatching {
            val step = runCatching { FodmapStep.valueOf(map["step"].orEmpty()).name }
                .getOrDefault(FodmapStep.NOT_STARTED.name)
            FodmapProgressEntity(
                currentStep = step,
                stepStartedAt = map["started_at"]?.toLongOrNull(),
                onboardingCompleted = map["onboarding_completed"]?.toBooleanStrictOrNull() ?: false,
                eligibilityPassed = map["eligibility_passed"]?.toBooleanStrictOrNull() ?: false,
                firstLineCompleted = map["first_line_completed"]?.toBooleanStrictOrNull() ?: false,
                lactoseTolerance = parseTolerance(map["lactose_tolerance"]),
                excessFructoseTolerance = parseTolerance(map["excess_fructose_tolerance"]),
                sorbitolTolerance = parseTolerance(map["sorbitol_tolerance"]),
                mannitolTolerance = parseTolerance(map["mannitol_tolerance"]),
                gosTolerance = parseTolerance(map["gos_tolerance"]),
                fructansTolerance = parseTolerance(map["fructans_tolerance"]),
                lastRetestReminderAt = map["last_retest_reminder_at"]?.toLongOrNull()
            )
        }.onFailure { e ->
            warnings.add(context.getString(R.string.import_warn_progress_parse, e.message.orEmpty()))
        }.getOrNull()
    }

    private fun parseTolerance(value: String?): String {
        if (value.isNullOrBlank()) return FodmapTolerance.UNKNOWN.name
        return runCatching { FodmapTolerance.valueOf(value).name }.getOrElse { FodmapTolerance.UNKNOWN.name }
    }

    private fun parseTimestamp(map: Map<String, String>): Long? {
        map["timestamp_epoch"]?.toLongOrNull()?.let { return it }
        val formatted = map["timestamp"] ?: return null
        return runCatching { dateFormat.parse(formatted)?.time }.getOrNull()
    }
}
