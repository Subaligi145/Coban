package com.coban.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTimeEpochMillis: Long,
    val plannedDurationMinutes: Int,
    val completed: Boolean = false,
    val brokenByPackage: String? = null,
    val isDeepFocus: Boolean = false
)
