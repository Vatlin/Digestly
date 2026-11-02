package com.intolerance.tracker.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.intolerance.tracker.data.local.AppDatabase
import com.intolerance.tracker.data.local.dao.FodmapDao
import com.intolerance.tracker.domain.model.GasSeverity
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.data.model.ChallengeAsset
import com.intolerance.tracker.data.model.FoodChartCategory
import com.intolerance.tracker.data.preferences.AppLanguage
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.domain.fodmap.ChallengeBoard
import com.intolerance.tracker.domain.fodmap.ChallengeResult
import com.intolerance.tracker.domain.fodmap.DoseState
import com.intolerance.tracker.domain.fodmap.FodmapSubgroupGroups
import com.intolerance.tracker.domain.fodmap.FodmapToleranceDeriver
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FodmapRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val fodmapDao: FodmapDao,
    private val notificationScheduler: FodmapNotificationScheduler,
    private val settingsRepository: SettingsRepository,
    private val database: AppDatabase
) {
    private var cachedChallenges: List<ChallengeAsset>? = null
    private var cachedEducation: List<Pair<String, String>>? = null
    private var cachedFoodChart: List<FoodChartCategory>? = null
    private var cachedLanguage: AppLanguage? = null
    val progress: Flow<FodmapProgressEntity> = fodmapDao.observeProgress().map { it ?: FodmapProgressEntity() }
    val challenges: Flow<List<ChallengeSessionEntity>> = fodmapDao.observeChallenges()

    suspend fun ensureInitialized() {
        if (fodmapDao.getProgress() == null) {
            fodmapDao.insertProgress(FodmapProgressEntity())
        }
    }

    suspend fun updateProgress(block: (FodmapProgressEntity) -> FodmapProgressEntity) {
        val current = fodmapDao.getProgress() ?: FodmapProgressEntity()
        fodmapDao.insertProgress(block(current))
    }

    private suspend fun currentStep(): FodmapStep? =
        fodmapDao.getProgress()?.let { runCatching { FodmapStep.valueOf(it.currentStep) }.getOrNull() }

    suspend fun completeOnboarding(eligibilityPassed: Boolean) {
        updateProgress {
            it.copy(
                onboardingCompleted = true,
                eligibilityPassed = eligibilityPassed,
                currentStep = if (eligibilityPassed) FodmapStep.FIRST_LINE.name else FodmapStep.EXITED.name
            )
        }
    }

    suspend fun completeFirstLine() {
        updateProgress {
            it.copy(
                firstLineCompleted = true,
                currentStep = FodmapStep.STEP1_RESTRICTION.name,
                stepStartedAt = null
            )
        }
    }

    suspend fun startStep1Elimination() {
        val step = currentStep()
        if (step != FodmapStep.FIRST_LINE && step != FodmapStep.STEP1_RESTRICTION) return
        val startedAt = System.currentTimeMillis()
        updateProgress {
            it.copy(
                currentStep = FodmapStep.STEP1_RESTRICTION.name,
                stepStartedAt = startedAt
            )
        }
        notificationScheduler.schedulePhaseReminders(startedAt)
    }

    suspend fun resetStep1() {
        // Once Step 2 has started, Step 1's start date belongs to Step 2 and must not be cleared.
        if (currentStep() != FodmapStep.STEP1_RESTRICTION) return
        notificationScheduler.cancelPhaseReminders()
        updateProgress {
            it.copy(stepStartedAt = null)
        }
    }

    /** Starts Step 2 from Step 1 only. Already running, it does nothing, so no recorded result is lost. */
    suspend fun startStep2() {
        if (currentStep() != FodmapStep.STEP1_RESTRICTION) return
        notificationScheduler.cancelPhaseReminders()
        // Reminders are read from the rows, so they are cleared before the rows are replaced.
        notificationScheduler.cancelChallengeReminders()
        database.withTransaction {
            fodmapDao.deleteAllChallenges()
            fodmapDao.insertChallenges(buildChallengeRows(baseTime = System.currentTimeMillis()))
            updateProgress {
                it.copy(
                    currentStep = FodmapStep.STEP2_REINTRODUCTION.name,
                    stepStartedAt = System.currentTimeMillis()
                )
            }
        }
        notificationScheduler.syncChallengeReminders()
    }

    /**
     * Moves from Step 2 to Step 3 once every subgroup is finished or stopped. Later calls do nothing,
     * so the step timer is kept. Returns true when the program is in Step 3 afterwards.
     */
    suspend fun startStep3(): Boolean {
        val step = currentStep()
        if (step == FodmapStep.STEP3_PERSONALIZATION) return true
        if (step != FodmapStep.STEP2_REINTRODUCTION) return false
        if (!ChallengeBoard.from(fodmapDao.getAllChallengesOrdered()).isComplete) return false
        notificationScheduler.cancelChallengeReminders()
        updateProgress {
            it.copy(
                currentStep = FodmapStep.STEP3_PERSONALIZATION.name,
                stepStartedAt = System.currentTimeMillis()
            )
        }
        return true
    }

    /** Keeps every stored subgroup tolerance equal to what the challenge results say. */
    private suspend fun syncTolerancesFromChallenges() {
        val derived = FodmapToleranceDeriver.deriveAllTolerances(fodmapDao.getAllChallengesOrdered())
        updateProgress { progress ->
            derived.entries.fold(progress) { updated, (subgroup, tolerance) ->
                copyTolerance(updated, subgroup, tolerance)
            }
        }
    }

    suspend fun exitFodmapPath() {
        notificationScheduler.cancelPhaseReminders()
        notificationScheduler.cancelChallengeReminders()
        updateProgress { it.copy(currentStep = FodmapStep.EXITED.name) }
    }

    suspend fun resetFodmapProgram() {
        notificationScheduler.cancelPhaseReminders()
        notificationScheduler.cancelChallengeReminders()
        fodmapDao.deleteAllChallenges()
        fodmapDao.insertProgress(FodmapProgressEntity())
    }

    /** Records how a dose went. Only the dose the board says is due can be answered. */
    suspend fun answerChallenge(challengeId: Long, result: ChallengeResult) =
        updateChallengeResult(challengeId, result)

    /** Clears a dose's result. Only the latest answer of a subgroup can be cleared, see [ChallengeBoard.canReset]. */
    suspend fun resetChallenge(challengeId: Long) =
        updateChallengeResult(challengeId, result = null)

    /**
     * Stores one answer, or clears it with null, after checking the board allows it. No gas or stool
     * values are invented: only the result the user chose is saved.
     */
    private suspend fun updateChallengeResult(challengeId: Long, result: ChallengeResult?) {
        if (currentStep() != FodmapStep.STEP2_REINTRODUCTION) return
        val changed = database.withTransaction {
            val rows = fodmapDao.getAllChallengesOrdered()
            val board = ChallengeBoard.from(rows)
            val allowed = if (result == null) {
                board.canReset(challengeId)
            } else {
                board.stateOf(challengeId) == DoseState.DUE
            }
            if (!allowed) return@withTransaction false
            val challenge = rows.firstOrNull { it.id == challengeId } ?: return@withTransaction false
            fodmapDao.updateChallenge(
                challenge.copy(
                    status = result?.stored ?: ChallengeResult.UNANSWERED,
                    completedAt = result?.let { System.currentTimeMillis() },
                    gasLevel = null,
                    bristolType = null,
                    symptomNotes = ""
                )
            )
            syncTolerancesFromChallenges()
            true
        }
        if (changed) notificationScheduler.syncChallengeReminders()
    }

    /**
     * Brings rows saved by older builds into the current layout: default day order, and only the
     * recorded results kept. Safe to run on every start.
     */
    suspend fun normalizeChallengeLayout() {
        if (currentStep() != FodmapStep.STEP2_REINTRODUCTION) return
        val sequenceByDose = buildChallengeRows(baseTime = 0L)
            .associate { (it.fodmapSubgroup to it.dayNumber) to it.sequenceDay }
        val fixed = fodmapDao.getAllChallengesOrdered().mapNotNull { row ->
            val sequenceDay = sequenceByDose[row.fodmapSubgroup to row.dayNumber] ?: return@mapNotNull null
            val result = ChallengeResult.fromStored(row.status)
            row.copy(
                sequenceDay = sequenceDay,
                status = result?.stored ?: ChallengeResult.UNANSWERED,
                completedAt = if (result == null) null else row.completedAt
            ).takeIf { it != row }
        }
        if (fixed.isNotEmpty()) fodmapDao.insertChallenges(fixed)
    }

    /** Challenge food/portion text is copied into Room when the schedule is built; re-sync it to the current language. */
    suspend fun refreshChallengeLocale() {
        val days = loadChallengeAssets()
            .flatMap { asset -> asset.days.map { (asset.subgroup to it.dayNumber) to it } }
            .toMap()
        fodmapDao.observeChallenges().first().forEach { challenge ->
            val day = days[challenge.fodmapSubgroup to challenge.dayNumber] ?: return@forEach
            if (day.food != challenge.challengeFood || day.portion != challenge.portionText) {
                fodmapDao.updateChallenge(
                    challenge.copy(challengeFood = day.food, portionText = day.portion)
                )
            }
        }
    }

    fun clearLocaleCache() {
        cachedChallenges = null
        cachedEducation = null
        cachedFoodChart = null
        cachedLanguage = null
    }

    private fun assetPrefix(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> "fodmap"
        AppLanguage.FRENCH -> "locales/fr/fodmap"
    }

    private suspend fun openAsset(language: AppLanguage, relativePath: String): String =
        withContext(Dispatchers.IO) {
            val localized = "${assetPrefix(language)}/$relativePath"
            try {
                context.assets.open(localized).bufferedReader().use { it.readText() }
            } catch (_: Exception) {
                context.assets.open("fodmap/$relativePath").bufferedReader().use { it.readText() }
            }
        }

    private suspend fun currentLanguage(): AppLanguage = settingsRepository.getAppLanguage()

    private suspend fun loadChallengeAssets(): List<ChallengeAsset> {
        val language = currentLanguage()
        cachedChallenges?.let { if (cachedLanguage == language) return it }
        val json = openAsset(language, "challenges.json")
        val array = JSONObject(json).getJSONArray("challenges")
        val result = (0 until array.length()).map { ChallengeAsset.fromJson(array.getJSONObject(it)) }
        cachedChallenges = result
        cachedLanguage = language
        return result
    }

    suspend fun loadEducationArticles(): List<Pair<String, String>> {
        val language = currentLanguage()
        cachedEducation?.let { if (cachedLanguage == language) return it }
        val articleIds = listOf(
            "first_line_advice",
            "what_are_fodmaps",
            "why_three_steps",
            "substitution_vs_elimination",
            "portion_size",
            "when_to_stop"
        )
        val result = articleIds.map { id ->
            val title = context.getString(educationTitleRes(id))
            val content = openAsset(language, "education/$id.md")
            title to content
        }
        cachedEducation = result
        cachedLanguage = language
        return result
    }

    /**
     * Every dose in the fixed order from the asset file, unanswered. Days are numbered across all
     * subgroups, with a rest period after each subgroup.
     */
    private suspend fun buildChallengeRows(baseTime: Long): List<ChallengeSessionEntity> {
        val rows = mutableListOf<ChallengeSessionEntity>()
        var dayOffset = 0L
        loadChallengeAssets().forEach { asset ->
            asset.days.forEach { day ->
                rows.add(
                    ChallengeSessionEntity(
                        fodmapSubgroup = asset.subgroup,
                        dayNumber = day.dayNumber,
                        sequenceDay = rows.size + 1,
                        scheduledAt = baseTime + TimeUnit.DAYS.toMillis(dayOffset),
                        status = ChallengeResult.UNANSWERED,
                        challengeFood = day.food,
                        portionText = day.portion
                    )
                )
                dayOffset++
            }
            dayOffset += ChallengeBoard.REST_DAYS
        }
        return rows
    }

    fun daysInCurrentStep(startedAt: Long?): Int {
        if (startedAt == null) return 0
        return TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - startedAt).toInt() + 1
    }

    suspend fun loadFoodChart(): List<FoodChartCategory> {
        val language = currentLanguage()
        cachedFoodChart?.let { if (cachedLanguage == language) return it }
        val json = openAsset(language, "food_chart.json")
        val array = JSONObject(json).getJSONArray("categories")
        val result = (0 until array.length()).map { i ->
            FoodChartCategory.fromJson(array.getJSONObject(i))
        }
        cachedFoodChart = result
        cachedLanguage = language
        return result
    }

    suspend fun migrateGasScaleIfNeeded() {
        fodmapDao.getLegacyGasChallenges().forEach { challenge ->
            val gas = challenge.gasLevel ?: return@forEach
            fodmapDao.updateChallenge(
                challenge.copy(gasLevel = GasSeverity.migrateFromLegacy10(gas))
            )
        }
    }

    fun allSubgroups(): List<String> = FodmapSubgroupGroups.ALL_SUBGROUPS
}
