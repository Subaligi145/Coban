package com.coban.app.data.repository

import com.coban.app.domain.model.LeaderboardEntry
import com.coban.app.domain.model.Neighborhood
import com.coban.app.domain.model.Server
import com.coban.app.domain.repository.FocusSessionRepository
import com.coban.app.domain.repository.LeaderboardRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private val SERVERS = listOf(
    Server("s1", "Gökyüzü Sürüsü"),
    Server("s2", "Vadi Çobanları")
)

private val NEIGHBORHOODS = listOf(
    Neighborhood("n1", "s1", "Kuzey Mahalle"),
    Neighborhood("n2", "s1", "Güney Mahalle"),
    Neighborhood("n3", "s2", "Dere Mahalle"),
    Neighborhood("n4", "s2", "Tepe Mahalle")
)

private val SAMPLE_ENTRIES = listOf(
    LeaderboardEntry("u1", "Ayşe", "s1", "n1", completedSessions = 18, streakDays = 5),
    LeaderboardEntry("u2", "Mehmet", "s1", "n1", completedSessions = 12, streakDays = 2),
    LeaderboardEntry("u3", "Elif", "s1", "n2", completedSessions = 21, streakDays = 7),
    LeaderboardEntry("u4", "Can", "s2", "n3", completedSessions = 9, streakDays = 1),
    LeaderboardEntry("u5", "Zeynep", "s2", "n4", completedSessions = 15, streakDays = 3)
)

// Firebase entegrasyonu tamamlanana kadar sabit örnek verilerle çalışan yerel bir uygulama.
// Gerçek kullanıcının kendi tamamlanan oturum sayısı "Sen" satırı olarak listeye eklenir.
class MockLeaderboardRepository @Inject constructor(
    private val focusSessionRepository: FocusSessionRepository
) : LeaderboardRepository {

    override fun observeServers(): Flow<List<Server>> = flowOf(SERVERS)

    override fun observeNeighborhoods(serverId: String): Flow<List<Neighborhood>> =
        flowOf(NEIGHBORHOODS.filter { it.serverId == serverId })

    override fun observeLeaderboard(serverId: String): Flow<List<LeaderboardEntry>> =
        focusSessionRepository.observeCompletedCount().map { myCompletedCount ->
            val defaultNeighborhoodId = NEIGHBORHOODS.first { it.serverId == serverId }.id
            val meEntry = LeaderboardEntry(
                userId = "me",
                userName = "Sen",
                serverId = serverId,
                neighborhoodId = defaultNeighborhoodId,
                completedSessions = myCompletedCount,
                streakDays = 0
            )
            (SAMPLE_ENTRIES.filter { it.serverId == serverId } + meEntry)
                .sortedWith(compareBy({ it.neighborhoodId }, { -it.completedSessions }))
        }
}
