package com.intolerance.tracker.ui.diary

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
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
    val form: UiState<LogOutcomeFormState> = UiState.Content(LogOutcomeFormState()),
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val saveFailed: Boolean = false
) {
    val isEditing: Boolean get() = outcomeId != null
}

@HiltViewModel
class LogOutcomeViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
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
        if (editOutcomeId != null) loadExistingOutcome(editOutcomeId) else restoreDraft()
    }

    /** Survives process death for a new entry; an edit is reloaded from the database instead. */
    private fun persistDraft(form: LogOutcomeFormState) {
        if (editOutcomeId != null) return
        savedStateHandle[KEY_AT] = form.occurredAt
        savedStateHandle[KEY_MODE] = form.logMode.name
        savedStateHandle[KEY_GAS] = form.gasLevel
        savedStateHandle[KEY_BRISTOL] = form.bristolType
        savedStateHandle[KEY_NOTES] = form.notes
    }

    private fun restoreDraft() {
        val occurredAt = savedStateHandle.get<Long>(KEY_AT) ?: return
        updateForm {
            it.copy(
                occurredAt = occurredAt,
                logMode = runCatching { OutcomeLogMode.valueOf(savedStateHandle.get<String>(KEY_MODE).orEmpty()) }
                    .getOrDefault(OutcomeLogMode.COMBINED),
                gasLevel = (savedStateHandle.get<Int>(KEY_GAS) ?: GasSeverity.DEFAULT_LEVEL)
                    .coerceIn(GasSeverity.MIN, GasSeverity.MAX),
                bristolType = (savedStateHandle.get<Int>(KEY_BRISTOL) ?: 4).coerceIn(1, 7),
                notes = savedStateHandle.get<String>(KEY_NOTES).orEmpty()
            )
        }
    }

    fun retry() {
        editOutcomeId?.let { loadExistingOutcome(it) }
    }

    private fun updateForm(block: (LogOutcomeFormState) -> LogOutcomeFormState) {
        _state.update { current ->
            when (val form = current.form) {
                is UiState.Content -> {
                    val updated = block(form.value)
                    persistDraft(updated)
                    current.copy(form = UiState.Content(updated))
                }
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

    /** Ignored while a save is running or done, so a double tap cannot log the outcome twice. */
    fun save() {
        val current = _state.value
        if (current.isSaving || current.saved) return
        val form = (current.form as? UiState.Content)?.value ?: return
        _state.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                val gas = when (form.logMode) {
                    OutcomeLogMode.BRISTOL_ONLY -> null
                    else -> form.gasLevel
                }
                val bristol = when (form.logMode) {
                    OutcomeLogMode.GAS_ONLY -> null
                    else -> form.bristolType
                }
                if (current.isEditing) {
                    val outcomeId = current.outcomeId ?: error("Editing without an outcome id")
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
                _state.update { it.copy(isSaving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    fun saveFailureShown() = _state.update { it.copy(saveFailed = false) }

    private companion object {
        const val KEY_AT = "draft_outcome_at"
        const val KEY_MODE = "draft_outcome_mode"
        const val KEY_GAS = "draft_outcome_gas"
        const val KEY_BRISTOL = "draft_outcome_bristol"
        const val KEY_NOTES = "draft_outcome_notes"
    }
}
