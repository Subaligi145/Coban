package com.coban.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mind_map_regions")
data class MindMapRegionEntity(
    @PrimaryKey val categoryId: String,
    val selectionCount: Int = 0,
    val manualShareOverride: Float? = null,
    val positionX: Float? = null,
    val positionY: Float? = null
)
