package com.intolerance.tracker.ui.diary

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.local.entity.OutcomeLogMode
import com.intolerance.tracker.data.repository.DiaryRepository
import com.intolerance.tracker.domain.model.GasSeverity
import com.intolerance.tracker.ui.common.UiState
import com.intolerance.tracker.ui.common.snapBristolSliderValue
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class LogOutcomeFormState(
    val occurredAt: Long = System.currentTimeMillis(),
    val logMode: OutcomeLogMode = OutcomeLogMode.COMBINED,
    val gasLevel: Int = GasSeverity.DEFAULT_LEVEL,
    val bristolType: Int = 4,
    val notes: String = ""
)

@Immutable
data class LogOutcomeState(
    val outcomeId: Long? = null,
    val form: UiState<LogOutcomeFormState> = UiState.Content(LogOutcomeFormState())
) {
    val isEditing: Boolean get() = outcomeId != null
}

@HiltViewModel
class LogOutcomeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val diaryRepository: DiaryRepository
) : ViewModel() {
    private val editOutcomeId: Long? = savedStateHandle.get<Long>("outcomeId")?.takeIf { it > 0L }

    private val _state = MutableStateFlow(
        LogOutcomeState(
            outcomeId = editOutcomeId,
            form = if (editOutcomeId != null) UiState.Loading else UiState.Content(LogOutcomeFormState())
        )
    )
    val state = _state.asStateFlow()

    init {
        editOutcomeId?.let { loadExistingOutcome(it) }
    }

    fun retry() {
        editOutcomeId?.let { loadExistingOutcome(it) }
    }

    private fun updateForm(block: (LogOutcomeFormState) -> LogOutcomeFormState) {
        _state.update { current ->
            when (val form = current.form) {
                is UiState.Content -> current.copy(form = UiState.Content(block(form.value)))
                else -> current
            }
        }
    }

    private fun loadExistingOutcome(outcomeId: Long) {
        viewModelScope.launch {
            _state.update { it.copy(form = UiState.Loading) }
            runCatching {
                diaryRepository.getOutcomeForEdit(outcomeId)
            }.onSuccess { outcome ->
                val mode = runCatching { OutcomeLogMode.valueOf(outcome.logMode) }
                    .getOrDefault(OutcomeLogMode.COMBINED)
                _state.update {
                    it.copy(
                        outcomeId = outcomeId,
                        form = UiState.Content(
                            LogOutcomeFormState(
                                occurredAt = outcome.occurredAt,
                                logMode = mode,
                                gasLevel = outcome.gasLevel ?: GasSeverity.DEFAULT_LEVEL,
                                bristolType = outcome.bristolType ?: 4,
                                notes = outcome.notes
                            )
                        )
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(form = UiState.Error(error.message.orEmpty()))
                }
            }
        }
    }

    fun setMode(mode: OutcomeLogMode) = updateForm { it.copy(logMode = mode) }
    fun setOccurredAt(timestamp: Long) = updateForm { it.copy(occurredAt = timestamp) }
    fun setGas(level: Int) = updateForm { it.copy(gasLevel = level.coerceIn(GasSeverity.MIN, GasSeverity.MAX)) }
    fun setBristol(value: Float) = updateForm { it.copy(bristolType = snapBristolSliderValue(value)) }
    fun setNotes(notes: String) = updateForm { it.copy(notes = notes) }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            val current = _state.value
            val form = (current.form as? UiState.Content)?.value ?: return@launch
            val gas = when (form.logMode) {
                OutcomeLogMode.BRISTOL_ONLY -> null
                else -> form.gasLevel
            }
            val bristol = when (form.logMode) {
                OutcomeLogMode.GAS_ONLY -> null
                else -> form.bristolType
            }
            if (current.isEditing) {
                val outcomeId = current.outcomeId ?: return@launch
                diaryRepository.updateOutcome(
                    outcomeId = outcomeId,
                    occurredAt = form.occurredAt,
                    gasLevel = gas,
                    bristolType = bristol,
                    logMode = form.logMode,
                    notes = form.notes
                )
            } else {
                diaryRepository.logOutcome(
                    occurredAt = form.occurredAt,
                    gasLevel = gas,
                    bristolType = bristol,
                    logMode = form.logMode,
                    notes = form.notes
                )
            }
            onDone()
        }
    }
}
