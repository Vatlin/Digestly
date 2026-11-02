package com.intolerance.tracker.ui.diary

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.local.entity.MealType
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.repository.DiaryRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import com.intolerance.tracker.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class LogMealFormState(
    val mealType: MealType = MealType.LUNCH,
    val occurredAt: Long = System.currentTimeMillis(),
    val searchQuery: String = "",
    val searchResults: List<IngredientEntity> = emptyList(),
    val selectedIngredients: List<IngredientEntity> = emptyList(),
    val notes: String = "",
    val favoriteLowIngredients: List<IngredientEntity> = emptyList(),
    val recentIngredients: List<IngredientEntity> = emptyList()
)

@Immutable
data class LogMealState(
    val mealId: Long? = null,
    val form: UiState<LogMealFormState> = UiState.Content(LogMealFormState())
) {
    val isEditing: Boolean get() = mealId != null
}

@HiltViewModel
class LogMealViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val diaryRepository: DiaryRepository,
    private val ingredientRepository: IngredientRepository
) : ViewModel() {
    private val editMealId: Long? = savedStateHandle.get<Long>("mealId")?.takeIf { it > 0L }

    private val _state = MutableStateFlow(
        LogMealState(
            mealId = editMealId,
            form = if (editMealId != null) UiState.Loading else UiState.Content(LogMealFormState())
        )
    )
    val state = _state.asStateFlow()

    init {
        search("")
        loadFavoriteLow()
        loadRecents()
        editMealId?.let { loadExistingMeal(it) }
    }

    fun retry() {
        editMealId?.let { loadExistingMeal(it) }
    }

    private fun updateForm(block: (LogMealFormState) -> LogMealFormState) {
        _state.update { current ->
            when (val form = current.form) {
                is UiState.Content -> current.copy(form = UiState.Content(block(form.value)))
                else -> current
            }
        }
    }

    private fun loadFavoriteLow() {
        viewModelScope.launch {
            val favorites = ingredientRepository.getLowFavorites()
            updateForm { it.copy(favoriteLowIngredients = favorites) }
        }
    }

    private fun loadRecents() {
        viewModelScope.launch {
            val recents = ingredientRepository.getRecentIngredients()
            updateForm { it.copy(recentIngredients = recents) }
        }
    }

    private fun loadExistingMeal(mealId: Long) {
        viewModelScope.launch {
            _state.update { it.copy(form = UiState.Loading) }
            runCatching {
                diaryRepository.getMealForEdit(mealId)
            }.onSuccess { (meal, ingredients) ->
                _state.update {
                    it.copy(
                        mealId = mealId,
                        form = UiState.Content(
                            LogMealFormState(
                                mealType = MealType.fromStored(meal.mealType),
                                occurredAt = meal.occurredAt,
                                notes = meal.notes,
                                selectedIngredients = ingredients,
                                favoriteLowIngredients = (it.form as? UiState.Content)?.value
                                    ?.favoriteLowIngredients.orEmpty(),
                                recentIngredients = (it.form as? UiState.Content)?.value
                                    ?.recentIngredients.orEmpty()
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

    fun setMealType(type: MealType) = updateForm { it.copy(mealType = type) }
    fun setNotes(notes: String) = updateForm { it.copy(notes = notes) }
    fun setOccurredAt(timestamp: Long) = updateForm { it.copy(occurredAt = timestamp) }

    fun search(query: String) {
        updateForm { it.copy(searchQuery = query) }
        viewModelScope.launch {
            val results = ingredientRepository.searchFiltered(
                query = query,
                category = null,
                lowOnly = false,
                limit = 100
            )
            _state.update { current ->
                val form = current.form as? UiState.Content ?: return@update current
                if (form.value.searchQuery == query) {
                    current.copy(form = UiState.Content(form.value.copy(searchResults = results)))
                } else {
                    current
                }
            }
        }
    }

    fun addIngredient(ingredient: IngredientEntity) {
        val form = (_state.value.form as? UiState.Content)?.value ?: return
        val added = form.selectedIngredients.none { it.id == ingredient.id }
        if (!added) return
        updateForm { it.copy(selectedIngredients = it.selectedIngredients + ingredient) }
        search("")
    }

    fun removeIngredient(ingredientId: Long) {
        updateForm { current ->
            current.copy(
                selectedIngredients = current.selectedIngredients.filter { it.id != ingredientId }
            )
        }
    }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            val current = _state.value
            val form = (current.form as? UiState.Content)?.value ?: return@launch
            val ingredientIds = form.selectedIngredients.map { it.id }
            if (current.isEditing) {
                val mealId = current.mealId ?: return@launch
                diaryRepository.updateMeal(
                    mealId = mealId,
                    occurredAt = form.occurredAt,
                    mealType = form.mealType,
                    ingredientIds = ingredientIds,
                    notes = form.notes
                )
            } else {
                diaryRepository.logMeal(
                    occurredAt = form.occurredAt,
                    mealType = form.mealType,
                    ingredientIds = ingredientIds,
                    notes = form.notes
                )
            }
            onDone()
        }
    }

    fun discardDuplicate(onDone: () -> Unit) {
        viewModelScope.launch {
            val mealId = _state.value.mealId ?: return@launch
            diaryRepository.deleteMeal(mealId)
            onDone()
        }
    }
}
