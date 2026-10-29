package com.intolerance.tracker.data.model

import org.json.JSONArray
import org.json.JSONObject

data class ListClassificationAsset(
    val list: String,
    val level: String,
    val fodmapTags: List<String> = emptyList()
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("list", list)
        put("level", level)
        put("fodmapTags", JSONArray(fodmapTags))
    }

    companion object {
        fun fromJson(obj: JSONObject): ListClassificationAsset = ListClassificationAsset(
            list = obj.getString("list"),
            level = obj.getString("level"),
            fodmapTags = obj.optJSONArray("fodmapTags")?.toStringList().orEmpty()
        )

        fun parseJsonArray(json: String): List<ListClassificationAsset> {
            if (json.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).map { i -> fromJson(arr.getJSONObject(i)) }
            }.getOrDefault(emptyList())
        }
    }
}

data class IngredientAsset(
    val id: String,
    val name: String,
    val synonyms: List<String>,
    val category: String,
    val fodmapLevel: String,
    val fodmapGroups: List<String>,
    val servingNote: String,
    val sources: List<String>,
    val confidence: String,
    val ratingAgreement: String = "",
    val listClassifications: List<ListClassificationAsset> = emptyList()
) {
    fun classificationsJson(): String {
        if (listClassifications.isEmpty()) return ""
        return JSONArray().apply {
            listClassifications.forEach { put(it.toJsonObject()) }
        }.toString()
    }

    companion object {
        fun fromJson(obj: JSONObject): IngredientAsset = IngredientAsset(
            id = obj.getString("id"),
            name = obj.getString("name"),
            synonyms = obj.optJSONArray("synonyms")?.toStringList().orEmpty(),
            category = obj.getString("category"),
            fodmapLevel = obj.getString("fodmapLevel"),
            fodmapGroups = obj.optJSONArray("fodmapGroups")?.toStringList().orEmpty(),
            servingNote = obj.optString("servingNote", ""),
            sources = obj.optJSONArray("sources")?.toStringList().orEmpty(),
            confidence = obj.optString("confidence", "moderate"),
            ratingAgreement = obj.optString("ratingAgreement", ""),
            listClassifications = obj.optJSONArray("listClassifications")?.let { arr ->
                (0 until arr.length()).map { i ->
                    ListClassificationAsset.fromJson(arr.getJSONObject(i))
                }
            }.orEmpty()
        )
    }
}

data class ChallengeAsset(
    val subgroup: String,
    val displayName: String,
    val days: List<ChallengeDayAsset>
) {
    companion object {
        fun fromJson(obj: JSONObject): ChallengeAsset = ChallengeAsset(
            subgroup = obj.getString("subgroup"),
            displayName = obj.getString("displayName"),
            days = obj.getJSONArray("days").let { arr ->
                (0 until arr.length()).map { i ->
                    val day = arr.getJSONObject(i)
                    ChallengeDayAsset(
                        dayNumber = day.getInt("dayNumber"),
                        food = day.getString("food"),
                        portion = day.getString("portion")
                    )
                }
            }
        )
    }
}

data class ChallengeDayAsset(
    val dayNumber: Int,
    val food: String,
    val portion: String
)

data class FoodChartItem(
    val ingredientId: String,
    val label: String? = null
) {
    companion object {
        fun fromJson(value: Any): FoodChartItem = when (value) {
            is String -> FoodChartItem(ingredientId = value)
            is JSONObject -> FoodChartItem(
                ingredientId = value.getString("id"),
                label = value.optString("label").takeIf { it.isNotBlank() }
            )
            else -> error("Invalid food chart item")
        }
    }
}

data class FoodChartCategory(
    val id: String,
    val label: String,
    val emoji: String,
    val eatFreely: List<FoodChartItem>,
    val avoid: List<FoodChartItem>
) {
    companion object {
        fun fromJson(obj: JSONObject): FoodChartCategory = FoodChartCategory(
            id = obj.getString("id"),
            label = obj.getString("label"),
            emoji = obj.optString("emoji", ""),
            eatFreely = obj.getJSONArray("eatFreely").toChartItems(),
            avoid = obj.getJSONArray("avoid").toChartItems()
        )

        private fun JSONArray.toChartItems(): List<FoodChartItem> =
            (0 until length()).map { i ->
                FoodChartItem.fromJson(get(i))
            }
    }
}

private fun JSONArray.toStringList(): List<String> =
    (0 until length()).map { getString(it) }
