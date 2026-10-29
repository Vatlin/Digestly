package com.intolerance.tracker.data.repository

import android.content.Context
import com.intolerance.tracker.R
import com.intolerance.tracker.data.local.dao.FodmapDao
import com.intolerance.tracker.domain.model.GasSeverity
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.data.local.entity.FodmapTolerance
import com.intolerance.tracker.data.model.ChallengeAsset
import com.intolerance.tracker.data.model.FoodChartCategory
import com.intolerance.tracker.data.preferences.AppLanguage
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.domain.fodmap.ChallengeStatus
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
    private val settingsRepository: SettingsRepository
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
        notificationScheduler.cancelPhaseReminders()
        updateProgress {
            it.copy(stepStartedAt = null)
        }
    }

    suspend fun startStep2() {
        notificationScheduler.cancelPhaseReminders()
        updateProgress {
            it.copy(
                currentStep = FodmapStep.STEP2_REINTRODUCTION.name,
                stepStartedAt = System.currentTimeMillis()
            )
        }
        val sessions = generateChallengeSchedule()
        notificationScheduler.scheduleChallengeReminders(sessions)
    }

    suspend fun startStep3() {
        notificationScheduler.cancelAllActiveChallengeReminders()
        applyDerivedTolerances(onlyUnknown = true)
        updateProgress {
            it.copy(
                currentStep = FodmapStep.STEP3_PERSONALIZATION.name,
                stepStartedAt = System.currentTimeMillis()
            )
        }
    }

    suspend fun recomputeTolerancesFromChallenges() {
        applyDerivedTolerances(onlyUnknown = false)
    }

    private suspend fun applyDerivedTolerances(onlyUnknown: Boolean) {
        val challenges = fodmapDao.getAllChallengesOrdered()
        val derived = FodmapToleranceDeriver.deriveAllTolerances(challenges)
        updateProgress { progress ->
            var updated = progress
            derived.forEach { (subgroup, tolerance) ->
                if (!onlyUnknown || toleranceForSubgroup(updated, subgroup) == FodmapTolerance.UNKNOWN) {
                    updated = copyTolerance(updated, subgroup, tolerance)
                }
            }
            updated
        }
    }

    suspend fun exitFodmapPath() {
        notificationScheduler.cancelPhaseReminders()
        notificationScheduler.cancelAllActiveChallengeReminders()
        updateProgress { it.copy(currentStep = FodmapStep.EXITED.name) }
    }

    suspend fun resetFodmapProgram() {
        notificationScheduler.cancelPhaseReminders()
        notificationScheduler.cancelAllChallengeReminders()
        fodmapDao.deleteAllChallenges()
        fodmapDao.insertProgress(FodmapProgressEntity())
    }

    suspend fun setTolerance(subgroup: String, tolerance: FodmapTolerance) {
        updateProgress { progress -> copyTolerance(progress, subgroup, tolerance) }
    }

    private fun copyTolerance(
        progress: FodmapProgressEntity,
        subgroup: String,
        tolerance: FodmapTolerance
    ): FodmapProgressEntity = when (subgroup.uppercase()) {
        "LACTOSE" -> progress.copy(lactoseTolerance = tolerance.name)
        "EXCESS_FRUCTOSE" -> progress.copy(excessFructoseTolerance = tolerance.name)
        "SORBITOL" -> progress.copy(sorbitolTolerance = tolerance.name)
        "MANNITOL" -> progress.copy(mannitolTolerance = tolerance.name)
        "GOS" -> progress.copy(gosTolerance = tolerance.name)
        "FRUCTANS" -> progress.copy(fructansTolerance = tolerance.name)
        else -> progress
    }

    private fun toleranceForSubgroup(progress: FodmapProgressEntity, subgroup: String): FodmapTolerance {
        val value = when (subgroup.uppercase()) {
            "LACTOSE" -> progress.lactoseTolerance
            "EXCESS_FRUCTOSE" -> progress.excessFructoseTolerance
            "SORBITOL" -> progress.sorbitolTolerance
            "MANNITOL" -> progress.mannitolTolerance
            "GOS" -> progress.gosTolerance
            "FRUCTANS" -> progress.fructansTolerance
            else -> FodmapTolerance.UNKNOWN.name
        }
        return runCatching { FodmapTolerance.valueOf(value) }.getOrDefault(FodmapTolerance.UNKNOWN)
    }

    suspend fun getNextPendingChallenge(): ChallengeSessionEntity? =
        fodmapDao.getNextPendingChallenge()

    suspend fun completeChallenge(
        challengeId: Long,
        gasLevel: Int?,
        bristolType: Int?,
        notes: String
    ) {
        val challenge = fodmapDao.getChallengeById(challengeId) ?: return
        fodmapDao.updateChallenge(
            challenge.copy(
                completedAt = System.currentTimeMillis(),
                status = ChallengeStatus.COMPLETED.name,
                gasLevel = gasLevel,
                bristolType = bristolType,
                symptomNotes = notes
            )
        )
        notificationScheduler.cancelChallengeReminder(challengeId)
        advanceChallengeQueue(wasStopped = false, stoppedChallenge = challenge)
    }

    suspend fun stopChallenge(challengeId: Long, notes: String) {
        val challenge = fodmapDao.getChallengeById(challengeId) ?: return
        fodmapDao.updateChallenge(
            challenge.copy(
                completedAt = System.currentTimeMillis(),
                status = ChallengeStatus.STOPPED.name,
                gasLevel = GasSeverity.MAX,
                symptomNotes = notes
            )
        )
        notificationScheduler.cancelChallengeReminder(challengeId)
        advanceChallengeQueue(wasStopped = true, stoppedChallenge = challenge)
    }

    private suspend fun advanceChallengeQueue(wasStopped: Boolean, stoppedChallenge: ChallengeSessionEntity) {
        if (wasStopped) {
            val remaining = fodmapDao.getRemainingSubgroupChallenges(
                stoppedChallenge.fodmapSubgroup,
                stoppedChallenge.dayNumber
            )
            remaining.forEach { session ->
                fodmapDao.updateChallenge(session.copy(status = ChallengeStatus.SKIPPED.name))
                notificationScheduler.cancelChallengeReminder(session.id)
            }
        }
        val next = fodmapDao.getNextScheduledChallenge() ?: return
        fodmapDao.updateChallenge(next.copy(status = ChallengeStatus.PENDING.name))
        notificationScheduler.scheduleChallengeReminder(next.copy(status = ChallengeStatus.PENDING.name))
    }

    suspend fun resetChallenge(challengeId: Long) {
        val challenge = fodmapDao.getChallengeById(challengeId) ?: return
        fodmapDao.updateChallenge(
            challenge.copy(
                completedAt = null,
                status = ChallengeStatus.PENDING.name,
                gasLevel = null,
                bristolType = null,
                symptomNotes = ""
            )
        )
        notificationScheduler.scheduleChallengeReminder(
            challenge.copy(status = ChallengeStatus.PENDING.name, completedAt = null)
        )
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

    private fun educationTitleRes(articleId: String): Int = when (articleId) {
        "first_line_advice" -> R.string.edu_first_line_advice
        "what_are_fodmaps" -> R.string.edu_what_are_fodmaps
        "why_three_steps" -> R.string.edu_why_three_steps
        "substitution_vs_elimination" -> R.string.edu_substitution_vs_elimination
        "portion_size" -> R.string.edu_portion_size
        "when_to_stop" -> R.string.edu_when_to_stop
        else -> R.string.edu_first_line_advice
    }

    private suspend fun generateChallengeSchedule(): List<ChallengeSessionEntity> {
        fodmapDao.deleteAllChallenges()
        val assets = loadChallengeAssets()
        var dayOffset = 0L
        var sequenceDay = 0
        val baseTime = System.currentTimeMillis()
        val sessions = mutableListOf<ChallengeSessionEntity>()

        assets.forEach { asset ->
            asset.days.forEach { day ->
                sequenceDay++
                sessions.add(
                    ChallengeSessionEntity(
                        fodmapSubgroup = asset.subgroup,
                        dayNumber = day.dayNumber,
                        sequenceDay = sequenceDay,
                        scheduledAt = baseTime + TimeUnit.DAYS.toMillis(dayOffset),
                        status = if (sessions.isEmpty()) ChallengeStatus.PENDING.name else ChallengeStatus.SCHEDULED.name,
                        challengeFood = day.food,
                        portionText = day.portion
                    )
                )
                dayOffset++
            }
            dayOffset += 3
        }
        fodmapDao.insertChallenges(sessions)
        return fodmapDao.getActiveChallenges()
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
