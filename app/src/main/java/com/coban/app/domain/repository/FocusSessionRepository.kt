package com.coban.app.domain.repository

import com.coban.app.domain.model.FocusSession
import kotlinx.coroutines.flow.Flow

interface FocusSessionRepository {
    fun observeActiveSession(): Flow<FocusSession?>
    fun observeCompletedCount(): Flow<Int>

    /** Bugünden (veya bugün henüz tamamlanmış oturum yoksa dünden) geriye, aralıksız kaç gün en az bir oturum tamamlandığı. */
    fun observeCurrentStreakDays(): Flow<Int>
    fun observeHistory(): Flow<List<FocusSession>>
    suspend fun startSession(plannedDurationMinutes: Int, isDeepFocus: Boolean = false): Long
    suspend fun completeSession(sessionId: Long)
    suspend fun breakSession(sessionId: Long, brokenByPackage: String)
    suspend fun hasSessionSince(sinceEpochMillis: Long): Boolean
}
