package com.coban.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {
    @Insert
    suspend fun insert(session: FocusSessionEntity): Long

    @Update
    suspend fun update(session: FocusSessionEntity)

    @Query("SELECT * FROM FocusSessionEntity WHERE id = :id")
    suspend fun getById(id: Long): FocusSessionEntity?

    @Query("SELECT * FROM FocusSessionEntity WHERE completed = 0 AND brokenByPackage IS NULL ORDER BY id DESC LIMIT 1")
    fun observeActiveSession(): Flow<FocusSessionEntity?>

    @Query("SELECT COUNT(*) FROM FocusSessionEntity WHERE completed = 1")
    fun observeCompletedCount(): Flow<Int>

    @Query("SELECT DISTINCT startTimeEpochMillis FROM FocusSessionEntity WHERE completed = 1 ORDER BY startTimeEpochMillis DESC")
    fun observeCompletedStartTimes(): Flow<List<Long>>

    @Query(
        "SELECT * FROM FocusSessionEntity WHERE completed = 1 OR brokenByPackage IS NOT NULL " +
            "ORDER BY startTimeEpochMillis DESC"
    )
    fun observeHistory(): Flow<List<FocusSessionEntity>>

    @Query("SELECT COUNT(*) FROM FocusSessionEntity WHERE startTimeEpochMillis >= :sinceEpochMillis")
    suspend fun countSince(sinceEpochMillis: Long): Int
}
