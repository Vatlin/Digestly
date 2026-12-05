package com.intolerance.tracker.ui.diary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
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

@HiltViewModel
class LogMealViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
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
        // The draft is read first: every later form update writes the saved one over.
        if (editMealId != null) loadExistingMeal(editMealId) else restoreDraft()
        search("")
        loadFavoriteLow()
        loadRecents()
    }

    /** Survives process death for a new meal; an edit is reloaded from the database instead. */
    private fun persistDraft(form: LogMealFormState) {
        if (editMealId != null) return
        savedStateHandle[KEY_TYPE] = form.mealType.name
        savedStateHandle[KEY_AT] = form.occurredAt
        savedStateHandle[KEY_NOTES] = form.notes
        savedStateHandle[KEY_INGREDIENTS] = form.selectedIngredients.map { it.id }.toLongArray()
    }

    private fun restoreDraft() {
        val occurredAt = savedStateHandle.get<Long>(KEY_AT) ?: return
        val ids = savedStateHandle.get<LongArray>(KEY_INGREDIENTS)?.toList().orEmpty()
        updateForm {
            it.copy(
                mealType = MealType.fromStored(savedStateHandle.get<String>(KEY_TYPE).orEmpty()),
                occurredAt = occurredAt,
                notes = savedStateHandle.get<String>(KEY_NOTES).orEmpty()
            )
        }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val byId = ingredientRepository.getByIds(ids).associateBy { it.id }
            // Merged, so an ingredient added while the draft was loading is not overwritten.
            updateForm { form ->
                val restored = ids.mapNotNull(byId::get)
                form.copy(selectedIngredients = (restored + form.selectedIngredients).distinctBy { it.id })
            }
        }
    }

    fun retry() {
        editMealId?.let { loadExistingMeal(it) }
    }

    private fun updateForm(block: (LogMealFormState) -> LogMealFormState) {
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

    /** Selects an ingredient created from this form, identified by its external id. */
    fun addByExternalId(externalId: String) {
        viewModelScope.launch {
            ingredientRepository.getByExternalId(externalId)?.let(::addIngredient)
        }
    }

    fun removeIngredient(ingredientId: Long) {
        updateForm { current ->
            current.copy(
                selectedIngredients = current.selectedIngredients.filter { it.id != ingredientId }
            )
        }
    }

    /** Ignored while a save is running or done, so a double tap cannot log the meal twice. */
    fun save() {
        val current = _state.value
        if (current.isSaving || current.saved) return
        val form = (current.form as? UiState.Content)?.value ?: return
        _state.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                val ingredientIds = form.selectedIngredients.map { it.id }
                if (current.isEditing) {
                    val mealId = current.mealId ?: error("Editing without a meal id")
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
                _state.update { it.copy(isSaving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    fun saveFailureShown() = _state.update { it.copy(saveFailed = false) }

    fun discardDuplicate() {
        val mealId = _state.value.mealId ?: return
        if (_state.value.isSaving || _state.value.saved) return
        _state.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                diaryRepository.deleteMeal(mealId)
                _state.update { it.copy(isSaving = false, saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    private companion object {
        const val KEY_TYPE = "draft_meal_type"
        const val KEY_AT = "draft_meal_at"
        const val KEY_NOTES = "draft_meal_notes"
        const val KEY_INGREDIENTS = "draft_meal_ingredients"
    }
}
