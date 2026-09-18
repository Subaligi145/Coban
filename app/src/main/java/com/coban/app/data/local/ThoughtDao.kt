package com.coban.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ThoughtDao {
    @Insert
    suspend fun insert(entity: ThoughtEntity): Long

    @Insert
    suspend fun insertAll(entities: List<ThoughtEntity>)

    @Delete
    suspend fun delete(entity: ThoughtEntity)

    @Query("SELECT * FROM ThoughtEntity ORDER BY id")
    fun observeAll(): Flow<List<ThoughtEntity>>

    @Query("SELECT COUNT(*) FROM ThoughtEntity")
    suspend fun count(): Int
}
