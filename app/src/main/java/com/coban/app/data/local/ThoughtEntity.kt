package com.coban.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.coban.app.domain.model.ThoughtCategory

@Entity
data class ThoughtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val isBuiltIn: Boolean,
    val categoryId: String = ThoughtCategory.OTHER.id
)
