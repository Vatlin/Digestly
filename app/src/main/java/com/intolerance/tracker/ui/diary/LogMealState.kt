package com.intolerance.tracker.ui.diary

import androidx.compose.runtime.Immutable
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.local.entity.MealType
import com.intolerance.tracker.ui.common.UiState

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
    val form: UiState<LogMealFormState> = UiState.Content(LogMealFormState()),
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val saveFailed: Boolean = false
) {
    val isEditing: Boolean get() = mealId != null
}
