package com.intolerance.tracker.ui.analysis

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.AnalysisRepository
import com.intolerance.tracker.data.repository.DiaryRepository
import com.intolerance.tracker.data.repository.IngredientRepository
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
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<AnalysisDetailContent>>(UiState.Loading)
    val state = _state.asStateFlow()

    private var activeIngredientId: Long? = null
    private var activeOutcomeType: OutcomeAnalysisType = OutcomeAnalysisType.GAS
    private var trendRange: TrendRange = TrendRange.SIX_MONTHS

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

    fun retry() {
        val ingredientId = activeIngredientId ?: return
        load(ingredientId, activeOutcomeType)
    }

    fun setTrendRange(range: TrendRange) {
        if (range == trendRange) return
        trendRange = range
        val current = (_state.value as? UiState.Content)?.value ?: return
        _state.value = UiState.Content(current.copy(trendRange = range))
        val ingredientId = activeIngredientId ?: return
        val outcomeType = activeOutcomeType
        viewModelScope.launch {
            runCatching {
                analysisRepository.getMonthlyExposureTrend(ingredientId, outcomeType, range)
            }.onSuccess { trend ->
                // Ignore a stale result if the user already picked another range or ingredient.
                if (trendRange != range || activeIngredientId != ingredientId) return@onSuccess
                val latest = (_state.value as? UiState.Content)?.value ?: return@onSuccess
                _state.value = UiState.Content(latest.copy(exposureTrend = trend, trendRange = range))
            }
        }
    }

    fun load(ingredientId: Long, outcomeType: OutcomeAnalysisType) {
        val isSameTarget = activeIngredientId == ingredientId && activeOutcomeType == outcomeType
        activeIngredientId = ingredientId
        activeOutcomeType = outcomeType
        viewModelScope.launch {
            // Keep showing current content on refreshes of the same target to avoid a loading flash.
            if (!(isSameTarget && _state.value is UiState.Content)) {
                _state.value = UiState.Loading
            }
            runCatching {
                val suspects = analysisRepository.runAnalysis(outcomeType)
                val suspect = suspects.find { it.ingredientId == ingredientId }
                val ingredient = ingredientRepository.getById(ingredientId)
                val exposureTrend = analysisRepository.getMonthlyExposureTrend(
                    ingredientId,
                    outcomeType,
                    trendRange
                )
                val gasBand = analysisRepository.getGasBand()
                val gasThreshold = settingsRepository.gasThreshold.first()
                val bristolThreshold = settingsRepository.bristolThreshold.first()

                val totalMeals = suspect?.let { it.totalExposures + it.excludedCount } ?: 0

                AnalysisDetailContent(
                    ingredientName = ingredient?.name.orEmpty(),
                    suspect = suspect,
                    exposureTrend = exposureTrend,
                    trendRange = trendRange,
                    outcomeType = outcomeType,
                    gasThreshold = gasThreshold,
                    bristolThreshold = bristolThreshold,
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

}

@Immutable
data class AnalysisDetailContent(
    val ingredientName: String = "",
    val suspect: SuspectResult? = null,
    val exposureTrend: List<SuspectClearPoint> = emptyList(),
    val trendRange: TrendRange = TrendRange.SIX_MONTHS,
    val outcomeType: OutcomeAnalysisType = OutcomeAnalysisType.GAS,
    val gasThreshold: Int = GasSeverity.DEFAULT_THRESHOLD,
    val bristolThreshold: Int = 0,
    val gasBand: TimeBand? = null,
    val excludedCount: Int = 0,
    val totalMealsWithIngredient: Int = 0
)
