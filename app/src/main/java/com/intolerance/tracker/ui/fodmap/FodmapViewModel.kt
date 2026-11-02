package com.intolerance.tracker.ui.fodmap

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.data.local.entity.FodmapTolerance
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.model.FoodChartCategory
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.FodmapNotificationScheduler
import com.intolerance.tracker.data.repository.FodmapRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import com.intolerance.tracker.domain.fodmap.ChallengeBoard
import com.intolerance.tracker.domain.fodmap.ChallengeResult
import com.intolerance.tracker.domain.fodmap.FodmapPhaseManager
import com.intolerance.tracker.domain.fodmap.FodmapSubgroupGroups
import com.intolerance.tracker.domain.fodmap.FodmapToleranceDeriver
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class FodmapHubState(
    val currentStep: FodmapStep = FodmapStep.NOT_STARTED,
    val daysInStep: Int = 0,
    val onboardingCompleted: Boolean = false,
    val firstLineCompleted: Boolean = false,
    val stepStartedAt: Long? = null,
    val nextPendingSequenceDay: Int? = null,
    /** True once every reintroduction dose has a final result, so Step 3 is ready. */
    val step2Complete: Boolean = false,
    val daysRemainingInPhase: Int? = null,
    /** False until the first emission from the database, so the hub never flashes "not started". */
    val isLoaded: Boolean = false
)

@Immutable
data class ResolvedFoodChartItem(
    val ingredientId: String,
    val displayName: String,
    val isLinked: Boolean,
    val fodmapLevel: String? = null
)

@Immutable
data class ResolvedFoodChartCategory(
    val id: String,
    val label: String,
    val emoji: String,
    val eatFreely: List<ResolvedFoodChartItem>,
    val avoid: List<ResolvedFoodChartItem>
)

@Immutable
data class SubgroupIngredientGuidance(
    val avoid: List<IngredientEntity>,
    val limit: List<IngredientEntity>
)

@HiltViewModel
class FodmapViewModel @Inject constructor(
    private val fodmapRepository: FodmapRepository,
    private val ingredientRepository: IngredientRepository,
    private val notificationScheduler: FodmapNotificationScheduler,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    private val _hubState = MutableStateFlow(FodmapHubState())
    val hubState = _hubState.asStateFlow()

    val progress = fodmapRepository.progress
    val challenges = fodmapRepository.challenges
    val remindersEnabled = settingsRepository.fodmapRemindersEnabled

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setFodmapRemindersEnabled(enabled)
            notificationScheduler.syncChallengeReminders()
        }
    }

    init {
        viewModelScope.launch {
            combine(progress, challenges) { p, challengeList ->
                val nextDue = ChallengeBoard.from(challengeList).dueDose
                val currentStep = runCatching { FodmapStep.valueOf(p.currentStep) }
                    .getOrDefault(FodmapStep.NOT_STARTED)
                val daysInStep = fodmapRepository.daysInCurrentStep(p.stepStartedAt)
                FodmapHubState(
                    currentStep = currentStep,
                    daysInStep = daysInStep,
                    onboardingCompleted = p.onboardingCompleted,
                    firstLineCompleted = p.firstLineCompleted,
                    stepStartedAt = p.stepStartedAt,
                    nextPendingSequenceDay = nextDue?.sequenceDay,
                    step2Complete = FodmapPhaseManager.canProceedToStep3(challengeList),
                    daysRemainingInPhase = FodmapPhaseManager.daysRemainingInPhase(
                        currentStep = currentStep,
                        daysInStep = daysInStep,
                        stepStartedAt = p.stepStartedAt,
                        challenges = challengeList
                    ),
                    isLoaded = true
                )
            }.collect { state ->
                _hubState.value = state
            }
        }
    }

    fun completeOnboarding(eligibilityPassed: Boolean) {
        viewModelScope.launch { fodmapRepository.completeOnboarding(eligibilityPassed) }
    }

    fun completeFirstLine() {
        viewModelScope.launch { fodmapRepository.completeFirstLine() }
    }

    fun startStep1Elimination() {
        viewModelScope.launch { fodmapRepository.startStep1Elimination() }
    }

    fun resetStep1() {
        viewModelScope.launch { fodmapRepository.resetStep1() }
    }

    fun startStep2() {
        viewModelScope.launch { fodmapRepository.startStep2() }
    }

    /** Reports whether Step 3 was actually started, so callers navigate only on success. */
    fun startStep3(onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(fodmapRepository.startStep3()) }
    }

    fun exitFodmap() {
        viewModelScope.launch { fodmapRepository.exitFodmapPath() }
    }

    fun resetFodmapProgram() {
        viewModelScope.launch { fodmapRepository.resetFodmapProgram() }
    }

    fun answerChallenge(id: Long, result: ChallengeResult) {
        viewModelScope.launch { fodmapRepository.answerChallenge(id, result) }
    }

    fun resetChallenge(id: Long) {
        viewModelScope.launch { fodmapRepository.resetChallenge(id) }
    }

    suspend fun educationArticles() = fodmapRepository.loadEducationArticles()

    suspend fun loadFoodChart(): List<FoodChartCategory> = fodmapRepository.loadFoodChart()

    fun allSubgroups(): List<String> = fodmapRepository.allSubgroups()

    fun derivedTolerance(subgroup: String, challenges: List<ChallengeSessionEntity>): FodmapTolerance =
        FodmapToleranceDeriver.deriveTolerance(subgroup, challenges)

    suspend fun loadSubgroupIngredientGuidance(
        subgroup: String,
        tolerance: FodmapTolerance
    ): SubgroupIngredientGuidance {
        if (tolerance == FodmapTolerance.TOLERATED || tolerance == FodmapTolerance.UNKNOWN) {
            return SubgroupIngredientGuidance(emptyList(), emptyList())
        }
        val groupTag = FodmapSubgroupGroups.ingredientGroupTag(subgroup)
        val ingredients = ingredientRepository.getByFodmapGroup(groupTag)
        return SubgroupIngredientGuidance(
            avoid = ingredients.filter { it.fodmapLevel == "HIGH" },
            limit = ingredients.filter { it.fodmapLevel == "MODERATE" }
        ).let { guidance ->
            when (tolerance) {
                FodmapTolerance.AVOID -> guidance
                FodmapTolerance.LIMIT -> guidance.copy(avoid = emptyList())
                FodmapTolerance.TOLERATED, FodmapTolerance.UNKNOWN ->
                    SubgroupIngredientGuidance(emptyList(), emptyList())
            }
        }
    }

    suspend fun lowFodmapIngredients() = ingredientRepository.getByFodmapLevel("LOW")
}
