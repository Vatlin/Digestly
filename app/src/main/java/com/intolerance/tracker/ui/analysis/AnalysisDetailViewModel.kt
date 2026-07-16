package com.intolerance.tracker.ui.analysis

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.AnalysisRepository
import com.intolerance.tracker.data.repository.DiaryRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import com.intolerance.tracker.domain.analysis.CorrelationEngine
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.domain.analysis.SuspectClearPoint
import com.intolerance.tracker.domain.analysis.SuspectResult
import com.intolerance.tracker.domain.analysis.TrendRange
import com.intolerance.tracker.domain.analysis.TimeBand
import com.intolerance.tracker.domain.model.GasSeverity
import com.intolerance.tracker.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class AnalysisDetailViewModel @Inject constructor(
    private val analysisRepository: AnalysisRepository,
    private val diaryRepository: DiaryRepository,
    private val ingredientRepository: IngredientRepository,
    private val settingsRepository: SettingsRepository,
    private val correlationEngine: CorrelationEngine
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<AnalysisDetailContent>>(UiState.Loading)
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
            _state.value = UiState.Loading
            runCatching {
                val suspects = analysisRepository.runAnalysis(outcomeType)
                val suspect = suspects.find { it.ingredientId == ingredientId }
                val ingredient = ingredientRepository.getById(ingredientId)
                val suspectClearTrend = analysisRepository.getMonthlySuspectClearTrend(
                    ingredientId,
                    outcomeType,
                    TrendRange.THREE_MONTHS
                )
                val baseline = analysisRepository.getBaselineComparison(ingredientId, outcomeType)
                    ?: suspect?.baselineComparison
                val gasBand = analysisRepository.getGasBand()
                val gasThreshold = settingsRepository.gasThreshold.first()
                val bristolThreshold = settingsRepository.bristolThreshold.first()

                val intensityLabel = when (outcomeType) {
                    OutcomeAnalysisType.GAS -> GasSeverity.thresholdLabel(gasThreshold)
                    OutcomeAnalysisType.BRISTOL -> ">= $bristolThreshold"
                }

                val windowLabel = when (outcomeType) {
                    OutcomeAnalysisType.GAS -> formatBand(gasBand)
                    OutcomeAnalysisType.BRISTOL -> "Varies by Bristol type"
                }

                val totalMeals = suspect?.let {
                    it.suspectCount + it.clearCount + it.excludedCount + it.confoundingCount
                } ?: 0

                AnalysisDetailContent(
                    ingredientName = ingredient?.name.orEmpty(),
                    suspect = suspect,
                    baseline = baseline,
                    suspectClearTrend = suspectClearTrend,
                    outcomeType = outcomeType,
                    intensityLabel = intensityLabel,
                    windowLabel = windowLabel,
                    gasBand = gasBand,
                    excludedCount = suspect?.excludedCount ?: 0,
                    totalMealsWithIngredient = totalMeals
                )
            }.onSuccess { content ->
                _state.value = UiState.Content(content)
            }.onFailure { error ->
                _state.value = UiState.Error(error.message.orEmpty())
            }
        }
    }

    fun scoreLabel(score: Int) = correlationEngine.scoreLabel(score)
    fun confidenceLabel(result: SuspectResult) = correlationEngine.confidenceLabel(result.confidence)

    private fun formatBand(band: TimeBand): String = "${band.minHours}–${band.maxHours}h"
}

@Immutable
data class AnalysisDetailContent(
    val ingredientName: String = "",
    val suspect: SuspectResult? = null,
    val baseline: com.intolerance.tracker.domain.analysis.BaselineComparison? = null,
    val suspectClearTrend: List<SuspectClearPoint> = emptyList(),
    val outcomeType: OutcomeAnalysisType = OutcomeAnalysisType.GAS,
    val intensityLabel: String = ">= threshold",
    val windowLabel: String = "",
    val gasBand: TimeBand? = null,
    val excludedCount: Int = 0,
    val totalMealsWithIngredient: Int = 0
)
