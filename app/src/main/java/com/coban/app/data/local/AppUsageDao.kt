package com.coban.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AppUsageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AppUsageEntity>)

    @Query("SELECT * FROM AppUsageEntity WHERE date >= :sinceDate")
    suspend fun getSince(sinceDate: String): List<AppUsageEntity>
}
