package com.coban.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RiskyPackageDao {
    @Query("SELECT packageName FROM RiskyPackageEntity")
    fun observeAll(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RiskyPackageEntity)

    @Query("DELETE FROM RiskyPackageEntity WHERE packageName = :packageName")
    suspend fun deleteByPackageName(packageName: String)
}
