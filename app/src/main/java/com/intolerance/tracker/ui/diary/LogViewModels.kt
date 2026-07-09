package com.intolerance.tracker.ui.diary

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.local.entity.MealType
import com.intolerance.tracker.data.local.entity.OutcomeLogMode
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.repository.DiaryRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import com.intolerance.tracker.domain.model.GasSeverity
import com.intolerance.tracker.ui.common.snapBristolSliderValue
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class LogMealState(
    val mealId: Long? = null,
    val isLoading: Boolean = false,
    val mealType: MealType = MealType.LUNCH,
    val occurredAt: Long = System.currentTimeMillis(),
    val searchQuery: String = "",
    val searchResults: List<IngredientEntity> = emptyList(),
    val selectedIngredients: List<IngredientEntity> = emptyList(),
    val notes: String = "",
    val favoriteLowIngredients: List<IngredientEntity> = emptyList()
) {
    val isEditing: Boolean get() = mealId != null
}

@Immutable
data class LogOutcomeState(
    val outcomeId: Long? = null,
    val occurredAt: Long = System.currentTimeMillis(),
    val logMode: OutcomeLogMode = OutcomeLogMode.COMBINED,
    val gasLevel: Int = GasSeverity.DEFAULT_LEVEL,
    val bristolType: Int = 4,
    val notes: String = ""
) {
    val isEditing: Boolean get() = outcomeId != null
}

@HiltViewModel
class LogMealViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val diaryRepository: DiaryRepository,
    private val ingredientRepository: IngredientRepository
) : ViewModel() {
    private val editMealId: Long? = savedStateHandle.get<Long>("mealId")?.takeIf { it > 0L }

    private val _state = MutableStateFlow(LogMealState(mealId = editMealId))
    val state = _state.asStateFlow()

    init {
        search("")
        loadFavoriteLow()
        editMealId?.let { loadExistingMeal(it) }
    }

    private fun loadFavoriteLow() {
        viewModelScope.launch {
            val favorites = ingredientRepository.getLowFavorites()
            _state.update { it.copy(favoriteLowIngredients = favorites) }
        }
    }

    private fun loadExistingMeal(mealId: Long) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val (meal, ingredients) = diaryRepository.getMealForEdit(mealId)
            _state.update {
                it.copy(
                    isLoading = false,
                    mealId = mealId,
                    mealType = MealType.fromStored(meal.mealType),
                    occurredAt = meal.occurredAt,
                    notes = meal.notes,
                    selectedIngredients = ingredients
                )
            }
        }
    }

    fun setMealType(type: MealType) = _state.update { it.copy(mealType = type) }
    fun setNotes(notes: String) = _state.update { it.copy(notes = notes) }
    fun setOccurredAt(timestamp: Long) = _state.update { it.copy(occurredAt = timestamp) }

    fun search(query: String) {
        _state.update { it.copy(searchQuery = query) }
        viewModelScope.launch {
            val results = ingredientRepository.searchFiltered(
                query = query,
                category = null,
                lowOnly = false,
                limit = 100
            )
            _state.update { current ->
                if (current.searchQuery == query) {
                    current.copy(searchResults = results)
                } else {
                    current
                }
            }
        }
    }

    fun addIngredient(ingredient: IngredientEntity) {
        val added = _state.value.selectedIngredients.none { it.id == ingredient.id }
        _state.update { current ->
            if (!added) return@update current
            current.copy(selectedIngredients = current.selectedIngredients + ingredient)
        }
        if (added) {
            search("")
        }
    }

    fun removeIngredient(ingredientId: Long) {
        _state.update { current ->
            current.copy(
                selectedIngredients = current.selectedIngredients.filter { it.id != ingredientId }
            )
        }
    }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            val current = _state.value
            val ingredientIds = current.selectedIngredients.map { it.id }
            if (current.isEditing) {
                diaryRepository.updateMeal(
                    mealId = current.mealId!!,
                    occurredAt = current.occurredAt,
                    mealType = current.mealType,
                    ingredientIds = ingredientIds,
                    notes = current.notes
                )
            } else {
                diaryRepository.logMeal(
                    occurredAt = current.occurredAt,
                    mealType = current.mealType,
                    ingredientIds = ingredientIds,
                    notes = current.notes
                )
            }
            onDone()
        }
    }
}

@HiltViewModel
class LogOutcomeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val diaryRepository: DiaryRepository
) : ViewModel() {
    private val editOutcomeId: Long? = savedStateHandle.get<Long>("outcomeId")?.takeIf { it > 0L }

    private val _state = MutableStateFlow(LogOutcomeState(outcomeId = editOutcomeId))
    val state = _state.asStateFlow()

    init {
        editOutcomeId?.let { loadExistingOutcome(it) }
    }

    private fun loadExistingOutcome(outcomeId: Long) {
        viewModelScope.launch {
            val outcome = diaryRepository.getOutcomeForEdit(outcomeId)
            val mode = OutcomeLogMode.valueOf(outcome.logMode)
            _state.update {
                it.copy(
                    outcomeId = outcomeId,
                    occurredAt = outcome.occurredAt,
                    logMode = mode,
                    gasLevel = outcome.gasLevel ?: GasSeverity.DEFAULT_LEVEL,
                    bristolType = outcome.bristolType ?: 4,
                    notes = outcome.notes
                )
            }
        }
    }

    fun setMode(mode: OutcomeLogMode) = _state.update { it.copy(logMode = mode) }
    fun setOccurredAt(timestamp: Long) = _state.update { it.copy(occurredAt = timestamp) }
    fun setGas(level: Int) = _state.update { it.copy(gasLevel = level.coerceIn(GasSeverity.MIN, GasSeverity.MAX)) }
    fun setBristol(value: Float) = _state.update { it.copy(bristolType = snapBristolSliderValue(value)) }
    fun setNotes(notes: String) = _state.update { it.copy(notes = notes) }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            val current = _state.value
            val gas = when (current.logMode) {
                OutcomeLogMode.BRISTOL_ONLY -> null
                else -> current.gasLevel
            }
            val bristol = when (current.logMode) {
                OutcomeLogMode.GAS_ONLY -> null
                else -> current.bristolType
            }
            if (current.isEditing) {
                diaryRepository.updateOutcome(
                    outcomeId = current.outcomeId!!,
                    occurredAt = current.occurredAt,
                    gasLevel = gas,
                    bristolType = bristol,
                    logMode = current.logMode,
                    notes = current.notes
                )
            } else {
                diaryRepository.logOutcome(
                    occurredAt = current.occurredAt,
                    gasLevel = gas,
                    bristolType = bristol,
                    logMode = current.logMode,
                    notes = current.notes
                )
            }
            onDone()
        }
    }
}
