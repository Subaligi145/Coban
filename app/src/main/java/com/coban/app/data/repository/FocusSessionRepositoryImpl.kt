package com.coban.app.data.repository

import com.coban.app.data.local.FocusSessionDao
import com.coban.app.data.local.FocusSessionEntity
import com.coban.app.domain.model.FocusSession
import com.coban.app.domain.repository.FocusSessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject

class FocusSessionRepositoryImpl @Inject constructor(
    private val dao: FocusSessionDao
) : FocusSessionRepository {

    override fun observeActiveSession(): Flow<FocusSession?> =
        dao.observeActiveSession().map { it?.toDomain() }

    override fun observeCompletedCount(): Flow<Int> = dao.observeCompletedCount()

    override fun observeHistory(): Flow<List<FocusSession>> =
        dao.observeHistory().map { list -> list.map { it.toDomain() } }

    override suspend fun startSession(plannedDurationMinutes: Int, isDeepFocus: Boolean): Long =
        dao.insert(
            FocusSessionEntity(
                startTimeEpochMillis = System.currentTimeMillis(),
                plannedDurationMinutes = plannedDurationMinutes,
                isDeepFocus = isDeepFocus
            )
        )

    override suspend fun completeSession(sessionId: Long) {
        val entity = dao.getById(sessionId) ?: return
        dao.update(entity.copy(completed = true))
    }

    override suspend fun breakSession(sessionId: Long, brokenByPackage: String) {
        val entity = dao.getById(sessionId) ?: return
        dao.update(entity.copy(brokenByPackage = brokenByPackage))
    }

    override suspend fun hasSessionSince(sinceEpochMillis: Long): Boolean =
        dao.countSince(sinceEpochMillis) > 0

    private fun FocusSessionEntity.toDomain() = FocusSession(
        id = id,
        startTime = Instant.ofEpochMilli(startTimeEpochMillis),
        plannedDurationMinutes = plannedDurationMinutes,
        completed = completed,
        brokenByPackage = brokenByPackage,
        isDeepFocus = isDeepFocus
    )
}
