package com.intolerance.tracker.ui.diary

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intolerance.tracker.data.local.entity.MealType
import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.DiaryRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import com.intolerance.tracker.domain.model.GasSeverity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class MealIngredientDisplay(
    val name: String,
    val fodmapLevel: String
)

@Immutable
data class TimelineItem(
    val id: Long,
    val timestamp: Long,
    val isMeal: Boolean,
    val mealType: MealType? = null,
    val ingredients: List<MealIngredientDisplay> = emptyList(),
    val outcomeGasLevel: Int? = null,
    val outcomeBristolType: Int? = null
)

@Immutable
data class DiaryUiState(
    val items: List<TimelineItem> = emptyList(),
    val gasThreshold: Int = GasSeverity.DEFAULT_THRESHOLD,
    val bristolThreshold: Int = 5
)

@HiltViewModel
class DiaryViewModel @Inject constructor(
    private val diaryRepository: DiaryRepository,
    private val ingredientRepository: IngredientRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    private val _state = MutableStateFlow(DiaryUiState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                diaryRepository.meals,
                diaryRepository.outcomes,
                settingsRepository.gasThreshold,
                settingsRepository.bristolThreshold
            ) { meals, outcomes, gasThreshold, bristolThreshold ->
                DiaryUiState(
                    items = buildTimeline(meals, outcomes),
                    gasThreshold = gasThreshold,
                    bristolThreshold = bristolThreshold
                )
            }.collect { uiState ->
                _state.value = uiState
            }
        }
    }

    private suspend fun buildTimeline(
        meals: List<MealEventEntity>,
        outcomes: List<OutcomeEventEntity>
    ): List<TimelineItem> {
        val mealIds = meals.map { it.id }
        val mealIngredients = diaryRepository.getMealIngredientsForMeals(mealIds)
        val ingredientIds = mealIngredients.map { it.ingredientId }.distinct()
        val ingredientsById = ingredientRepository.getByIds(ingredientIds)
            .associateBy { it.id }
        val linksByMealId = mealIngredients.groupBy { it.mealId }

        val mealItems = meals.map { meal ->
            val mealType = MealType.fromStored(meal.mealType)
            val links = linksByMealId[meal.id].orEmpty()
            val ingredients = links.mapNotNull { link ->
                ingredientsById[link.ingredientId]?.let { ingredient ->
                    MealIngredientDisplay(name = ingredient.name, fodmapLevel = ingredient.fodmapLevel)
                }
            }
            TimelineItem(
                id = meal.id,
                timestamp = meal.occurredAt,
                isMeal = true,
                mealType = mealType,
                ingredients = ingredients
            )
        }
        val outcomeItems = outcomes.map { outcome ->
            TimelineItem(
                id = outcome.id,
                timestamp = outcome.occurredAt,
                isMeal = false,
                outcomeGasLevel = outcome.gasLevel,
                outcomeBristolType = outcome.bristolType
            )
        }
        return (mealItems + outcomeItems).sortedByDescending { it.timestamp }
    }

    fun deleteItem(item: TimelineItem) {
        viewModelScope.launch {
            if (item.isMeal) diaryRepository.deleteMeal(item.id)
            else diaryRepository.deleteOutcome(item.id)
        }
    }
}
