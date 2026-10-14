package com.coban.app.data.repository

import com.coban.app.data.local.FocusSessionDao
import com.coban.app.data.local.FocusSessionEntity
import com.coban.app.domain.model.FocusSession
import com.coban.app.domain.repository.FocusSessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

class FocusSessionRepositoryImpl @Inject constructor(
    private val dao: FocusSessionDao
) : FocusSessionRepository {

    override fun observeActiveSession(): Flow<FocusSession?> =
        dao.observeActiveSession().map { it?.toDomain() }

    override fun observeCompletedCount(): Flow<Int> = dao.observeCompletedCount()

    override fun observeCurrentStreakDays(): Flow<Int> =
        dao.observeCompletedStartTimes().map { timestamps -> currentStreakDays(timestamps) }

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

    private fun currentStreakDays(completedStartTimesMillis: List<Long>): Int {
        if (completedStartTimesMillis.isEmpty()) return 0
        val zone = ZoneId.systemDefault()
        val days = completedStartTimesMillis
            .map { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
            .distinct()
            .sortedDescending()

        val today = LocalDate.now(zone)
        // Bugün henüz tamamlanmış oturum yoksa seriyi bozmadan dünden geriye say.
        var expected = if (days.first() == today) today else today.minusDays(1)

        var streak = 0
        for (day in days) {
            if (day == expected) {
                streak++
                expected = expected.minusDays(1)
            } else if (day.isBefore(expected)) {
                break
            }
        }
        return streak
    }

    private fun FocusSessionEntity.toDomain() = FocusSession(
        id = id,
        startTime = Instant.ofEpochMilli(startTimeEpochMillis),
        plannedDurationMinutes = plannedDurationMinutes,
        completed = completed,
        brokenByPackage = brokenByPackage,
        isDeepFocus = isDeepFocus
    )
}
