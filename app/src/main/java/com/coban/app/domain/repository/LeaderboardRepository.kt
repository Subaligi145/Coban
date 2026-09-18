package com.coban.app.domain.repository

import com.coban.app.domain.model.LeaderboardEntry
import com.coban.app.domain.model.Neighborhood
import com.coban.app.domain.model.Server
import kotlinx.coroutines.flow.Flow

// Şu an yerel örnek verilerle çalışıyor. Gerçek çok kullanıcılı sıralama için
// Firebase (Firestore) kurulumu tamamlanınca bu arayüzün gerçek bir uygulaması eklenecek.
interface LeaderboardRepository {
    fun observeServers(): Flow<List<Server>>
    fun observeNeighborhoods(serverId: String): Flow<List<Neighborhood>>

    // Sonuçlar mahalleye, ardından tamamlanan oturum sayısına göre azalan sırada döner.
    fun observeLeaderboard(serverId: String): Flow<List<LeaderboardEntry>>
}
