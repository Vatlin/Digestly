package com.intolerance.tracker.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.ui.graphics.vector.ImageVector
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType

sealed class TopLevelRoute(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Diary : TopLevelRoute("diary", "Diary", Icons.AutoMirrored.Filled.List)
    data object Analysis : TopLevelRoute("analysis", "Analysis", Icons.Default.BarChart)
    data object Add : TopLevelRoute("add", "Add", Icons.Default.Add)
    data object Ingredients : TopLevelRoute("ingredients", "Ingredients", Icons.Default.Inventory2)
    data object Fodmap : TopLevelRoute("fodmap", "FODMAP", Icons.AutoMirrored.Filled.MenuBook)
    data object More : TopLevelRoute("more", "More", Icons.Default.MoreHoriz)
}

object Routes {
    const val DIARY = "diary"
    const val ANALYSIS = "analysis"
    const val ANALYSIS_DETAIL = "analysis/{ingredientId}/{outcomeType}"
    const val ADD = "add"
    const val LOG_MEAL = "log_meal"
    const val EDIT_MEAL = "edit_meal/{mealId}?duplicate={duplicate}"
    const val LOG_OUTCOME = "log_outcome"
    const val EDIT_OUTCOME = "edit_outcome/{outcomeId}"
    const val INGREDIENTS = "ingredients"
    const val FODMAP = "fodmap"
    const val FODMAP_ONBOARDING = "fodmap/onboarding"
    const val FODMAP_EDUCATION = "fodmap/education"
    const val FODMAP_STEP1 = "fodmap/step1"
    const val FODMAP_STEP2 = "fodmap/step2"
    const val FODMAP_STEP3 = "fodmap/step3"
    const val FODMAP_FOOD_CHART = "fodmap/food_chart"
    const val MORE = "more"
    const val SETTINGS = "settings"
    const val EXPORT = "export"
    const val INGREDIENT_DETAIL = "ingredients/detail/{externalId}"
    const val ADD_CUSTOM_INGREDIENT = "ingredients/add_custom?externalId={externalId}"

    fun analysisDetail(ingredientId: Long, outcomeType: OutcomeAnalysisType) =
        "analysis/$ingredientId/${outcomeType.name}"

    fun editMeal(mealId: Long, duplicate: Boolean = false) =
        "edit_meal/$mealId?duplicate=$duplicate"

    fun editOutcome(outcomeId: Long) = "edit_outcome/$outcomeId"

    fun ingredientDetail(externalId: String) = "ingredients/detail/$externalId"

    const val NEW_CUSTOM_INGREDIENT = "ingredients/add_custom"

    fun editCustomIngredient(externalId: String) = "ingredients/add_custom?externalId=$externalId"
}
