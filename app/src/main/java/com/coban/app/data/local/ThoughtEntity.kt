package com.coban.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class ThoughtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val isBuiltIn: Boolean
)
