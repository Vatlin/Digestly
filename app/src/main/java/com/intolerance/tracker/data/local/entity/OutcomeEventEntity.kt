package com.intolerance.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class OutcomeLogMode {
    COMBINED, GAS_ONLY, BRISTOL_ONLY
}

@Entity(tableName = "outcome_events")
data class OutcomeEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val occurredAt: Long,
    val gasLevel: Int? = null,
    val bristolType: Int? = null,
    val logMode: String = OutcomeLogMode.COMBINED.name,
    val notes: String = ""
)
