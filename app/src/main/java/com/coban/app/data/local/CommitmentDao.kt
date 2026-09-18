package com.coban.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CommitmentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CommitmentEntity)

    @Query("SELECT * FROM CommitmentEntity WHERE sessionId = :sessionId")
    suspend fun getBySessionId(sessionId: Long): CommitmentEntity?

    @Query("SELECT * FROM CommitmentEntity")
    fun observeAll(): Flow<List<CommitmentEntity>>
}
