package com.intolerance.tracker.data.repository

import android.content.Context
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import com.intolerance.tracker.data.local.entity.MealEventEntity
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.intolerance.tracker.R
import com.intolerance.tracker.data.csv.DiaryCsvFormat
import com.intolerance.tracker.data.local.dao.FodmapDao
import com.intolerance.tracker.data.local.dao.IngredientDao
import com.intolerance.tracker.data.local.dao.MealDao
import com.intolerance.tracker.data.local.dao.OutcomeDao
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.domain.analysis.EvidenceLevel
import com.intolerance.tracker.domain.analysis.SuspectResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExportRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val mealDao: MealDao,
    private val outcomeDao: OutcomeDao,
    private val ingredientDao: IngredientDao,
    private val fodmapDao: FodmapDao,
    private val analysisRepository: AnalysisRepository
) {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    suspend fun exportCsv(): CsvExportResult = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        clearOldExports(dir)
        val file = File(dir, "fodmap_guide_${System.currentTimeMillis()}.csv")
        val meals = mealDao.getMealsInRange(0, Long.MAX_VALUE)
        val outcomes = outcomeDao.getInRange(0, Long.MAX_VALUE)
        val progress = fodmapDao.getProgress()

        FileWriter(file).use { writer ->
            writer.appendLine(DiaryCsvFormat.VERSION_HEADER)
            writer.appendLine()
            writeMealSection(writer, meals)
            writer.appendLine()
            writeOutcomeSection(writer, outcomes)
            writer.appendLine()
            writeProgressSection(writer, progress)
        }

        CsvExportResult(
            file = file,
            mealsExported = meals.size,
            outcomesExported = outcomes.size,
            fodmapExported = progress != null
        )
    }

    private suspend fun writeMealSection(writer: FileWriter, meals: List<MealEventEntity>) {
        writer.appendLine(DiaryCsvFormat.SECTION_MEALS)
        writer.appendLine(DiaryCsvFormat.formatCsvRow(DiaryCsvFormat.MEAL_HEADERS_V2))
        for (meal in meals) {
            val ingredientEntries = mealDao.getIngredientsForMeal(meal.id).mapNotNull { link ->
                val ingredient = ingredientDao.getById(link.ingredientId) ?: return@mapNotNull null
                DiaryCsvFormat.encodeIngredientEntry(
                    externalId = ingredient.externalId,
                    name = DiaryCsvFormat.guardFormula(ingredient.name),
                    quantityNote = DiaryCsvFormat.guardFormula(link.quantityNote)
                )
            }.joinToString(";")
            writer.appendLine(
                DiaryCsvFormat.formatCsvRow(
                    listOf(
                        meal.id.toString(),
                        meal.occurredAt.toString(),
                        dateFormat.format(Date(meal.occurredAt)),
                        meal.mealType,
                        DiaryCsvFormat.guardFormula(meal.notes),
                        ingredientEntries
                    )
                )
            )
        }
    }

    private fun writeOutcomeSection(writer: FileWriter, outcomes: List<OutcomeEventEntity>) {
        writer.appendLine(DiaryCsvFormat.SECTION_OUTCOMES)
        writer.appendLine(DiaryCsvFormat.formatCsvRow(DiaryCsvFormat.OUTCOME_HEADERS_V2))
        for (outcome in outcomes) {
            writer.appendLine(
                DiaryCsvFormat.formatCsvRow(
                    listOf(
                        outcome.id.toString(),
                        outcome.occurredAt.toString(),
                        dateFormat.format(Date(outcome.occurredAt)),
                        outcome.gasLevel?.toString().orEmpty(),
                        outcome.bristolType?.toString().orEmpty(),
                        outcome.logMode,
                        DiaryCsvFormat.guardFormula(outcome.notes)
                    )
                )
            )
        }
    }

    private fun writeProgressSection(writer: FileWriter, progress: FodmapProgressEntity?) {
        writer.appendLine(DiaryCsvFormat.SECTION_FODMAP)
        writer.appendLine(DiaryCsvFormat.formatCsvRow(DiaryCsvFormat.FODMAP_HEADERS))
        if (progress == null) return
        writer.appendLine(
            DiaryCsvFormat.formatCsvRow(
                listOf(
                    progress.currentStep,
                    progress.stepStartedAt?.toString().orEmpty(),
                    progress.onboardingCompleted.toString(),
                    progress.eligibilityPassed.toString(),
                    progress.firstLineCompleted.toString(),
                    progress.lactoseTolerance,
                    progress.excessFructoseTolerance,
                    progress.sorbitolTolerance,
                    progress.mannitolTolerance,
                    progress.gosTolerance,
                    progress.fructansTolerance,
                    progress.lastRetestReminderAt?.toString().orEmpty()
                )
            )
        )
    }

    /** Removes stale exports only, so a file that is still being shared is not deleted underneath its recipient. */
    private fun clearOldExports(dir: File) {
        val cutoff = System.currentTimeMillis() - EXPORT_RETENTION_MS
        dir.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
    }

    suspend fun exportPdf(): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        clearOldExports(dir)
        val file = File(dir, "fodmap_guide_${System.currentTimeMillis()}.pdf")
        val gasSuspects = analysisRepository.runAnalysis(OutcomeAnalysisType.GAS).take(10)
        val bristolSuspects = analysisRepository.runAnalysis(OutcomeAnalysisType.BRISTOL).take(10)
        val progress = fodmapDao.getProgress()

        val document = PdfDocument()
        try {
            val pdf = PdfTextWriter(document)
            pdf.newLine(context.getString(R.string.export_pdf_title), pdf.titlePaint, 24f)
            pdf.newLine(context.getString(R.string.export_generated, dateFormat.format(Date())), pdf.smallPaint)
            pdf.space(8f)

            val phaseLabel = progress?.currentStep?.let(::fodmapStepLabel)
                ?: context.getString(R.string.export_not_started)
            pdf.newLine(context.getString(R.string.export_fodmap_phase, phaseLabel), pdf.bodyPaint)
            pdf.space(12f)

            pdf.newLine(context.getString(R.string.export_top_gas), pdf.titlePaint, 20f)
            writeSuspects(gasSuspects, pdf::newLine)
            pdf.space(12f)

            pdf.newLine(context.getString(R.string.export_top_bristol), pdf.titlePaint, 20f)
            writeSuspects(bristolSuspects, pdf::newLine)
            pdf.space(20f)

            pdf.newLine(context.getString(R.string.export_disclaimer_1), pdf.smallPaint)
            pdf.newLine(context.getString(R.string.export_disclaimer_2), pdf.smallPaint)
            pdf.newLine(context.getString(R.string.export_disclaimer_3), pdf.smallPaint)

            pdf.finish()
            file.outputStream().use { document.writeTo(it) }
        } finally {
            document.close()
        }
        file
    }

    private fun writeSuspects(
        suspects: List<SuspectResult>,
        newLine: (String, Paint, Float) -> Unit
    ) {
        val body = Paint().apply { textSize = 11f }
        if (suspects.isEmpty()) {
            newLine(context.getString(R.string.export_no_data), body, 16f)
            return
        }
        suspects.forEachIndexed { index, suspect ->
            newLine(
                context.resources.getQuantityString(
                    R.plurals.export_suspect_line,
                    suspect.totalExposures,
                    index + 1,
                    suspect.ingredientName,
                    suspect.symptomCount,
                    suspect.totalExposures,
                    evidenceLabel(suspect.stats.evidence)
                ),
                body,
                16f
            )
        }
    }

    private fun fodmapStepLabel(stepName: String): String {
        val step = runCatching { FodmapStep.valueOf(stepName) }.getOrNull() ?: return stepName
        return when (step) {
            FodmapStep.NOT_STARTED -> context.getString(R.string.fodmap_step_not_started)
            FodmapStep.FIRST_LINE -> context.getString(R.string.fodmap_step_first_line)
            FodmapStep.STEP1_RESTRICTION -> context.getString(R.string.fodmap_step1)
            FodmapStep.STEP2_REINTRODUCTION -> context.getString(R.string.fodmap_step2)
            FodmapStep.STEP3_PERSONALIZATION -> context.getString(R.string.fodmap_step3)
            FodmapStep.EXITED -> context.getString(R.string.fodmap_step_exited)
        }
    }

    private fun evidenceLabel(level: EvidenceLevel): String = when (level) {
        EvidenceLevel.STRONG -> context.getString(R.string.evidence_strong)
        EvidenceLevel.EMERGING -> context.getString(R.string.evidence_emerging)
        EvidenceLevel.EARLY -> context.getString(R.string.evidence_early)
        EvidenceLevel.INSUFFICIENT -> context.getString(R.string.evidence_insufficient)
        EvidenceLevel.NO_LINK -> context.getString(R.string.evidence_no_link)
    }

    private companion object {
        const val EXPORT_RETENTION_MS = 60 * 60 * 1000L
    }
}
