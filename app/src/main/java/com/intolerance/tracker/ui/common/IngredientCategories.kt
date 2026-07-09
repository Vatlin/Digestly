package com.intolerance.tracker.ui.common

import androidx.compose.runtime.Composable

data class IngredientCategoryInfo(
    val id: String,
    val emoji: String
)

object IngredientCategories {
    val all: List<IngredientCategoryInfo> = listOf(
        IngredientCategoryInfo("vegetable", "🥬"),
        IngredientCategoryInfo("fruit", "🍎"),
        IngredientCategoryInfo("legume", "🫘"),
        IngredientCategoryInfo("grain", "🌾"),
        IngredientCategoryInfo("nut_seed", "🥜"),
        IngredientCategoryInfo("condiment", "🧂"),
        IngredientCategoryInfo("animal", "🥩"),
        IngredientCategoryInfo("dairy", "🥛"),
        IngredientCategoryInfo("beverage", "🥤")
    )

    @Composable
    fun labelFor(category: String): String = LocalizedLabels.categoryLabel(category)

    fun emojiFor(category: String): String =
        all.find { it.id == category }?.emoji ?: "🍽️"
}
