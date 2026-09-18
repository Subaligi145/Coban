package com.coban.app.domain.repository

import com.coban.app.domain.model.LeaderboardEntry
import com.coban.app.domain.model.Neighborhood
import com.coban.app.domain.model.Server
import kotlinx.coroutines.flow.Flow

interface LeaderboardRepository {
    // Sunucular (il) ve mahalleler, kullanıcıların gerçek konumlarından türetilir.
    fun observeServers(): Flow<List<Server>>
    fun observeNeighborhoods(serverId: String): Flow<List<Neighborhood>>

    // Sonuçlar mahalleye, ardından tamamlanan oturum sayısına göre azalan sırada döner.
    fun observeLeaderboard(serverId: String): Flow<List<LeaderboardEntry>>

    // Giriş yapmış kullanıcının gerçek konumunu (il/mahalle/sokak) alıp Firestore'a yazar.
    suspend fun syncCurrentUserLocation()

    // "Şu an ne için odaklanıyorum" başlığını herkese açık kayda yazar. FocusTopicModeration
    // uygun bulmazsa false döner ve hiçbir şey yazılmaz.
    suspend fun setFocusTopic(topic: String): Boolean
}
