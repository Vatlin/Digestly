package com.intolerance.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ingredients",
    indices = [Index(value = ["externalId"], unique = true)]
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val externalId: String,
    val name: String,
    val synonyms: String = "",
    val category: String,
    val fodmapLevel: String,
    val fodmapGroups: String = "",
    val servingNote: String = "",
    val sources: String = "",
    val confidence: String = "moderate",
    val ratingAgreement: String = "",
    val classificationsJson: String = "",
    val isCustom: Boolean = false,
    val isFavorite: Boolean = false
)
