package com.intolerance.tracker.ui.diary

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.local.entity.MealType
import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.DiaryRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import com.intolerance.tracker.domain.model.GasSeverity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.combineTransform
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class MealIngredientDisplay(
    val name: String,
    val fodmapLevel: String,
    val fodmapGroups: List<String> = emptyList()
)

@Immutable
data class TimelineItem(
    val id: Long,
    val timestamp: Long,
    val isMeal: Boolean,
    val mealType: MealType? = null,
    val ingredients: List<MealIngredientDisplay> = emptyList(),
    val outcomeGasLevel: Int? = null,
    val outcomeBristolType: Int? = null,
    val notes: String = ""
) {
    val key: TimelineKey get() = TimelineKey(isMeal, id)
}

@Immutable
data class TimelineKey(val isMeal: Boolean, val id: Long)

@Immutable
data class DiaryUiState(
    val items: List<TimelineItem> = emptyList(),
    val gasThreshold: Int = GasSeverity.DEFAULT_THRESHOLD,
    val bristolThreshold: Int = 5,
    /** False until the first timeline is built, so "no entries" is not shown while loading. */
    val loaded: Boolean = false
)

@HiltViewModel
class DiaryViewModel @Inject constructor(
    private val diaryRepository: DiaryRepository,
    private val ingredientRepository: IngredientRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    private val _state = MutableStateFlow(DiaryUiState())
    private val pendingDeletes = MutableStateFlow<Set<TimelineKey>>(emptySet())
    private val deleteJobs = mutableMapOf<TimelineKey, Job>()

    /** Items awaiting their undo window are hidden here but not yet removed from the database. */
    val state = combine(_state, pendingDeletes) { base, pending ->
        if (pending.isEmpty()) base else base.copy(items = base.items.filterNot { it.key in pending })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DiaryUiState())

    init {
        viewModelScope.launch {
            combineTransform(
                diaryRepository.meals,
                diaryRepository.outcomes,
                settingsRepository.gasThreshold,
                settingsRepository.bristolThreshold,
                ingredientRepository.allIngredients
            ) { meals, outcomes, gasThreshold, bristolThreshold, allIngredients ->
                val ingredientsById = allIngredients.associateBy { it.id }
                emit(
                    DiaryUiState(
                        items = buildTimeline(meals, outcomes, ingredientsById),
                        gasThreshold = gasThreshold,
                        bristolThreshold = bristolThreshold,
                        loaded = true
                    )
                )
            }.collect { uiState ->
                _state.value = uiState
            }
        }
    }

    private suspend fun buildTimeline(
        meals: List<MealEventEntity>,
        outcomes: List<OutcomeEventEntity>,
        ingredientsById: Map<Long, IngredientEntity>
    ): List<TimelineItem> {
        val mealIds = meals.map { it.id }
        val mealIngredients = diaryRepository.getMealIngredientsForMeals(mealIds)
        val linksByMealId = mealIngredients.groupBy { it.mealId }

        val mealItems = meals.map { meal ->
            val mealType = MealType.fromStored(meal.mealType)
            val links = linksByMealId[meal.id].orEmpty()
            val ingredients = links.mapNotNull { link ->
                ingredientsById[link.ingredientId]?.let { ingredient ->
                    MealIngredientDisplay(
                        name = ingredient.name,
                        fodmapLevel = ingredient.fodmapLevel,
                        fodmapGroups = ingredient.fodmapGroups.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    )
                }
            }
            TimelineItem(
                id = meal.id,
                timestamp = meal.occurredAt,
                isMeal = true,
                mealType = mealType,
                ingredients = ingredients,
                notes = meal.notes
            )
        }
        val outcomeItems = outcomes.map { outcome ->
            TimelineItem(
                id = outcome.id,
                timestamp = outcome.occurredAt,
                isMeal = false,
                outcomeGasLevel = outcome.gasLevel,
                outcomeBristolType = outcome.bristolType,
                notes = outcome.notes
            )
        }
        return (mealItems + outcomeItems).sortedByDescending { it.timestamp }
    }

    fun copyMeal(mealId: Long, onCopied: (Long) -> Unit) {
        viewModelScope.launch {
            val (meal, ingredients) = diaryRepository.getMealForEdit(mealId)
            val newMealId = diaryRepository.logMeal(
                occurredAt = System.currentTimeMillis(),
                mealType = MealType.fromStored(meal.mealType),
                ingredientIds = ingredients.map { it.id },
                notes = meal.notes
            )
            onCopied(newMealId)
        }
    }

    /** Hides [item] immediately and deletes it after [UNDO_WINDOW_MS] unless [undoDelete] is called. */
    fun deleteItem(item: TimelineItem) {
        val key = item.key
        pendingDeletes.update { it + key }
        deleteJobs.remove(key)?.cancel()
        deleteJobs[key] = viewModelScope.launch {
            delay(UNDO_WINDOW_MS)
            if (item.isMeal) diaryRepository.deleteMeal(item.id)
            else diaryRepository.deleteOutcome(item.id)
            deleteJobs.remove(key)
            pendingDeletes.update { it - key }
        }
    }

    fun undoDelete(item: TimelineItem) {
        val key = item.key
        deleteJobs.remove(key)?.cancel()
        pendingDeletes.update { it - key }
    }

    private companion object {
        const val UNDO_WINDOW_MS = 4_000L
    }
}
