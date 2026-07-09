package com.intolerance.tracker.ui.fodmap

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapStep
import com.intolerance.tracker.data.local.entity.FodmapTolerance
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.model.FoodChartCategory
import com.intolerance.tracker.data.model.FoodChartItem
import com.intolerance.tracker.data.repository.FodmapNotificationScheduler
import com.intolerance.tracker.data.repository.FodmapRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import com.intolerance.tracker.domain.fodmap.FodmapPhaseManager
import com.intolerance.tracker.domain.fodmap.FodmapSubgroupGroups
import com.intolerance.tracker.domain.fodmap.FodmapToleranceDeriver
import com.intolerance.tracker.domain.fodmap.ChallengeStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    val daysRemainingInPhase: Int? = null
)

@Immutable
data class ResolvedFoodChartItem(
    val ingredientId: String,
    val displayName: String,
    val isLinked: Boolean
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
    private val notificationScheduler: FodmapNotificationScheduler
) : ViewModel() {
    private val _hubState = MutableStateFlow(FodmapHubState())
    val hubState = _hubState.asStateFlow()

    val progress = fodmapRepository.progress
    val challenges = fodmapRepository.challenges

    val canProceedToStep3 = challenges
        .combine(progress) { challengeList, _ -> FodmapPhaseManager.canProceedToStep3(challengeList) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    init {
        viewModelScope.launch {
            combine(progress, challenges) { p, challengeList ->
                val nextPending =
                    challengeList.firstOrNull { ChallengeStatus.fromStored(it.status) == ChallengeStatus.PENDING }
                val currentStep = FodmapStep.valueOf(p.currentStep)
                val daysInStep = fodmapRepository.daysInCurrentStep(p.stepStartedAt)
                FodmapHubState(
                    currentStep = currentStep,
                    daysInStep = daysInStep,
                    onboardingCompleted = p.onboardingCompleted,
                    firstLineCompleted = p.firstLineCompleted,
                    stepStartedAt = p.stepStartedAt,
                    nextPendingSequenceDay = nextPending?.sequenceDay,
                    daysRemainingInPhase = FodmapPhaseManager.daysRemainingInPhase(
                        currentStep = currentStep,
                        daysInStep = daysInStep,
                        stepStartedAt = p.stepStartedAt,
                        challenges = challengeList
                    )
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

    fun startStep3() {
        viewModelScope.launch { fodmapRepository.startStep3() }
    }

    fun exitFodmap() {
        viewModelScope.launch { fodmapRepository.exitFodmapPath() }
    }

    fun resetFodmapProgram() {
        viewModelScope.launch { fodmapRepository.resetFodmapProgram() }
    }

    fun setTolerance(subgroup: String, tolerance: FodmapTolerance) {
        viewModelScope.launch { fodmapRepository.setTolerance(subgroup, tolerance) }
    }

    fun recomputeTolerancesFromChallenges() {
        viewModelScope.launch { fodmapRepository.recomputeTolerancesFromChallenges() }
    }

    fun completeChallenge(id: Long, gas: Int?, bristol: Int?, notes: String) {
        viewModelScope.launch { fodmapRepository.completeChallenge(id, gas, bristol, notes) }
    }

    fun stopChallenge(id: Long, notes: String) {
        viewModelScope.launch { fodmapRepository.stopChallenge(id, notes) }
    }

    fun resetChallenge(id: Long) {
        viewModelScope.launch { fodmapRepository.resetChallenge(id) }
    }

    fun canScheduleExactAlarms(): Boolean = notificationScheduler.canScheduleExactAlarms()

    suspend fun educationArticles() = fodmapRepository.loadEducationArticles()

    suspend fun loadFoodChart(): List<FoodChartCategory> = fodmapRepository.loadFoodChart()

    fun allSubgroups(): List<String> = fodmapRepository.allSubgroups()

    fun derivedTolerance(subgroup: String, challenges: List<ChallengeSessionEntity>): FodmapTolerance =
        FodmapToleranceDeriver.deriveTolerance(subgroup, challenges)

    fun sequenceDayRange(subgroup: String, challenges: List<ChallengeSessionEntity>): Pair<Int, Int>? =
        FodmapToleranceDeriver.sequenceDayRange(subgroup, challenges)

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
                else -> SubgroupIngredientGuidance(emptyList(), emptyList())
            }
        }
    }

    suspend fun loadResolvedFoodChart(): List<ResolvedFoodChartCategory> {
        val categories = fodmapRepository.loadFoodChart()
        val externalIds = categories
            .flatMap { it.eatFreely + it.avoid }
            .map { it.ingredientId }
            .distinct()

        val entitiesByExternalId = ingredientRepository
            .getByExternalIds(externalIds)
            .associateBy { it.externalId }

        return categories.map { category ->
            ResolvedFoodChartCategory(
                id = category.id,
                label = category.label,
                emoji = category.emoji,
                eatFreely = category.eatFreely.map { resolveItem(it, entitiesByExternalId) },
                avoid = category.avoid.map { resolveItem(it, entitiesByExternalId) }
            )
        }
    }

    private fun resolveItem(
        item: FoodChartItem,
        entitiesByExternalId: Map<String, IngredientEntity>
    ): ResolvedFoodChartItem {
        val entity = entitiesByExternalId[item.ingredientId]
        return ResolvedFoodChartItem(
            ingredientId = item.ingredientId,
            displayName = item.label ?: entity?.name ?: formatIngredientId(item.ingredientId),
            isLinked = entity != null
        )
    }

    private fun formatIngredientId(id: String): String =
        id.replace('_', ' ').replaceFirstChar { it.uppercase() }

    suspend fun lowFodmapIngredients() = ingredientRepository.getByFodmapLevel("LOW")
}
