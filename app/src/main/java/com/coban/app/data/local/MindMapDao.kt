package com.coban.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MindMapDao {
    @Query("SELECT * FROM mind_map_regions")
    fun observeAll(): Flow<List<MindMapRegionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MindMapRegionEntity)

    @Query(
        "INSERT INTO mind_map_regions (categoryId, selectionCount) VALUES (:categoryId, 1) " +
            "ON CONFLICT(categoryId) DO UPDATE SET selectionCount = selectionCount + 1"
    )
    suspend fun incrementOccurrence(categoryId: String)

    @Query("SELECT * FROM mind_map_regions WHERE categoryId = :categoryId")
    suspend fun get(categoryId: String): MindMapRegionEntity?

    @Query(
        "UPDATE mind_map_regions SET manualShareOverride = NULL, positionX = NULL, positionY = NULL " +
            "WHERE categoryId = :categoryId"
    )
    suspend fun clearManualAdjustments(categoryId: String)
}
