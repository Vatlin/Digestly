package com.intolerance.tracker.ui.analysis

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.AnalysisRepository
import com.intolerance.tracker.data.repository.DiaryRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import com.intolerance.tracker.domain.analysis.BaselineComparison
import com.intolerance.tracker.domain.analysis.CorrelationEngine
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.domain.analysis.PairSuspectResult
import com.intolerance.tracker.domain.analysis.SuspectClearPoint
import com.intolerance.tracker.domain.analysis.SuspectResult
import com.intolerance.tracker.domain.analysis.TrendPoint
import com.intolerance.tracker.domain.analysis.TrendRange
import com.intolerance.tracker.domain.model.GasSeverity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SortMode { SCORE, RATIO }

@Immutable
data class AnalysisUiState(
    val outcomeType: OutcomeAnalysisType = OutcomeAnalysisType.GAS,
    val suspects: List<SuspectResult> = emptyList(),
    val pairSuspects: List<PairSuspectResult> = emptyList(),
    val sortMode: SortMode = SortMode.SCORE,
    val intensityTrend: List<TrendPoint> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = ""
)

@OptIn(FlowPreview::class)
@HiltViewModel
class AnalysisViewModel @Inject constructor(
    private val analysisRepository: AnalysisRepository,
    private val diaryRepository: DiaryRepository,
    private val correlationEngine: CorrelationEngine
) : ViewModel() {

    private val _state = MutableStateFlow(AnalysisUiState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(diaryRepository.meals, diaryRepository.outcomes) { _, _ -> Unit }
                .debounce(400)
                .collect { refresh() }
        }
    }

    fun setOutcomeType(type: OutcomeAnalysisType) {
        _state.update { it.copy(outcomeType = type) }
        refresh()
    }

    fun setSortMode(mode: SortMode) {
        _state.update { current ->
            current.copy(
                sortMode = mode,
                suspects = sortSuspects(current.suspects, mode),
                pairSuspects = sortPairSuspects(current.pairSuspects, mode)
            )
        }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val type = _state.value.outcomeType
            val sortMode = _state.value.sortMode
            val suspects = analysisRepository.runAnalysis(type)
            val pairSuspects = analysisRepository.runPairAnalysis(type)
            val trend = analysisRepository.getIntensityTrend(type)
            _state.update {
                it.copy(
                    suspects = sortSuspects(suspects, sortMode),
                    pairSuspects = sortPairSuspects(pairSuspects, sortMode),
                    intensityTrend = trend,
                    isLoading = false
                )
            }
        }
    }

    fun scoreLabel(score: Int) = correlationEngine.scoreLabel(score)
    fun confidenceLabel(result: SuspectResult) = correlationEngine.confidenceLabel(result.confidence)
    fun pairConfidenceLabel(result: PairSuspectResult) = correlationEngine.confidenceLabel(result.confidence)

    private fun sortSuspects(suspects: List<SuspectResult>, mode: SortMode): List<SuspectResult> =
        when (mode) {
            SortMode.SCORE -> suspects.sortedByDescending { it.score }
            SortMode.RATIO -> suspects.sortedByDescending { it.suspectRatio }
        }

    private fun sortPairSuspects(pairs: List<PairSuspectResult>, mode: SortMode): List<PairSuspectResult> =
        when (mode) {
            SortMode.SCORE -> pairs.sortedByDescending { it.score }
            SortMode.RATIO -> pairs.sortedByDescending { it.suspectRatio }
        }
}

@OptIn(FlowPreview::class)
@HiltViewModel
class AnalysisDetailViewModel @Inject constructor(
    private val analysisRepository: AnalysisRepository,
    private val diaryRepository: DiaryRepository,
    private val ingredientRepository: IngredientRepository,
    private val settingsRepository: SettingsRepository,
    private val correlationEngine: CorrelationEngine
) : ViewModel() {

    private val _state = MutableStateFlow(AnalysisDetailState())
    val state = _state.asStateFlow()

    private var activeIngredientId: Long? = null
    private var activeOutcomeType: OutcomeAnalysisType = OutcomeAnalysisType.GAS

    init {
        viewModelScope.launch {
            combine(diaryRepository.meals, diaryRepository.outcomes) { _, _ -> Unit }
                .debounce(400)
                .collect {
                    val ingredientId = activeIngredientId ?: return@collect
                    load(ingredientId, activeOutcomeType)
                }
        }
    }

    fun load(ingredientId: Long, outcomeType: OutcomeAnalysisType) {
        activeIngredientId = ingredientId
        activeOutcomeType = outcomeType
        viewModelScope.launch {
            val suspects = analysisRepository.runAnalysis(outcomeType)
            val suspect = suspects.find { it.ingredientId == ingredientId }
            val ingredient = ingredientRepository.getById(ingredientId)
            val trendRange = TrendRange.THREE_MONTHS
            val suspectClearTrend = analysisRepository.getMonthlySuspectClearTrend(
                ingredientId,
                outcomeType,
                trendRange
            )
            val baseline = analysisRepository.getBaselineComparison(ingredientId, outcomeType)
                ?: suspect?.baselineComparison
            val windowHours = analysisRepository.getAnalysisWindowHours()
            val gasThreshold = settingsRepository.gasThreshold.first()
            val bristolThreshold = settingsRepository.bristolThreshold.first()

            val intensityLabel = when (outcomeType) {
                OutcomeAnalysisType.GAS -> GasSeverity.thresholdLabel(gasThreshold)
                OutcomeAnalysisType.BRISTOL -> ">= $bristolThreshold"
            }

            val totalMeals = suspect?.let {
                it.suspectCount + it.clearCount + it.excludedCount
            } ?: 0

            _state.update {
                it.copy(
                    ingredientName = ingredient?.name.orEmpty(),
                    suspect = suspect,
                    baseline = baseline,
                    suspectClearTrend = suspectClearTrend,
                    outcomeType = outcomeType,
                    intensityLabel = intensityLabel,
                    windowHours = windowHours,
                    excludedCount = suspect?.excludedCount ?: 0,
                    totalMealsWithIngredient = totalMeals
                )
            }
        }
    }

    fun scoreLabel(score: Int) = correlationEngine.scoreLabel(score)
    fun confidenceLabel(result: SuspectResult) = correlationEngine.confidenceLabel(result.confidence)
}

@Immutable
data class AnalysisDetailState(
    val ingredientName: String = "",
    val suspect: SuspectResult? = null,
    val baseline: BaselineComparison? = null,
    val suspectClearTrend: List<SuspectClearPoint> = emptyList(),
    val outcomeType: OutcomeAnalysisType = OutcomeAnalysisType.GAS,
    val intensityLabel: String = ">= threshold",
    val windowHours: Int = 24,
    val excludedCount: Int = 0,
    val totalMealsWithIngredient: Int = 0
)
