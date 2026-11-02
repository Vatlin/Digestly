package com.intolerance.tracker.ui.analysis

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.AnalysisRepository
import com.intolerance.tracker.data.repository.DiaryRepository
import com.intolerance.tracker.domain.analysis.GroupSuspectResult
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.domain.analysis.PairSuspectResult
import com.intolerance.tracker.domain.analysis.SuspectResult
import com.intolerance.tracker.domain.analysis.TrendPoint
import com.intolerance.tracker.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SortMode { STRONGEST, MOST_DATA }

/** Weeks shown in the symptom trend chart; [ALL] shows the whole diary. */
enum class TrendWindow(val weeks: Int?) { FOUR_WEEKS(4), TWELVE_WEEKS(12), ALL(null) }

@Immutable
data class AnalysisData(
    val suspects: List<SuspectResult> = emptyList(),
    val pairSuspects: List<PairSuspectResult> = emptyList(),
    val groupSuspects: List<GroupSuspectResult> = emptyList(),
    val symptomTrend: List<TrendPoint> = emptyList()
)

@Immutable
data class AnalysisUiState(
    val outcomeType: OutcomeAnalysisType = OutcomeAnalysisType.GAS,
    val sortMode: SortMode = SortMode.STRONGEST,
    val trendWindow: TrendWindow = TrendWindow.TWELVE_WEEKS,
    val searchQuery: String = "",
    val data: UiState<AnalysisData> = UiState.Loading
)

@OptIn(FlowPreview::class)
@HiltViewModel
class AnalysisViewModel @Inject constructor(
    private val analysisRepository: AnalysisRepository,
    private val diaryRepository: DiaryRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AnalysisUiState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                combine(
                    diaryRepository.meals,
                    diaryRepository.outcomes,
                    settingsRepository.gasBand,
                    settingsRepository.bristolBands
                ) { _, _, _, _ -> Unit },
                combine(
                    settingsRepository.gasThreshold,
                    settingsRepository.bristolThreshold
                ) { _, _ -> Unit }
            ) { _, _ -> Unit }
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
            val updatedData = when (val data = current.data) {
                is UiState.Content -> UiState.Content(
                    data.value.copy(
                        suspects = sortSuspects(data.value.suspects, mode),
                        pairSuspects = sortPairSuspects(data.value.pairSuspects, mode)
                    )
                )
                else -> data
            }
            current.copy(sortMode = mode, data = updatedData)
        }
    }

    fun setTrendWindow(window: TrendWindow) {
        _state.update { it.copy(trendWindow = window) }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(data = UiState.Loading) }
            val type = _state.value.outcomeType
            val sortMode = _state.value.sortMode
            runCatching {
                val overview = analysisRepository.runOverview(type)
                AnalysisData(
                    suspects = sortSuspects(overview.suspects, sortMode),
                    pairSuspects = sortPairSuspects(overview.pairSuspects, sortMode),
                    groupSuspects = overview.groupSuspects,
                    symptomTrend = overview.symptomTrend
                )
            }.onSuccess { data ->
                _state.update { it.copy(data = UiState.Content(data)) }
            }.onFailure { error ->
                _state.update {
                    it.copy(data = UiState.Error(error.message.orEmpty()))
                }
            }
        }
    }

    private fun sortSuspects(suspects: List<SuspectResult>, mode: SortMode): List<SuspectResult> =
        when (mode) {
            SortMode.STRONGEST -> suspects.sortedByDescending { it.stats.rankScore }
            SortMode.MOST_DATA -> suspects.sortedWith(
                compareByDescending<SuspectResult> { it.totalExposures }
                    .thenByDescending { it.stats.rankScore }
            )
        }

    private fun sortPairSuspects(pairs: List<PairSuspectResult>, mode: SortMode): List<PairSuspectResult> =
        when (mode) {
            SortMode.STRONGEST -> pairs.sortedByDescending { it.stats.rankScore }
            SortMode.MOST_DATA -> pairs.sortedWith(
                compareByDescending<PairSuspectResult> { it.totalExposures }
                    .thenByDescending { it.stats.rankScore }
            )
        }
}
