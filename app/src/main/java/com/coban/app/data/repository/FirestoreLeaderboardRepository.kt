package com.coban.app.data.repository

import com.coban.app.domain.model.FocusTopicModeration
import com.coban.app.domain.model.LeaderboardEntry
import com.coban.app.domain.model.Neighborhood
import com.coban.app.domain.model.Server
import com.coban.app.domain.repository.AuthRepository
import com.coban.app.domain.repository.FocusSessionRepository
import com.coban.app.domain.repository.LeaderboardRepository
import com.coban.app.domain.repository.LocationRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

private const val LEADERBOARD_COLLECTION = "leaderboard_entries"
private const val PRIVATE_SUBCOLLECTION = "private"
private const val LOCATION_DOCUMENT = "location"

// Sunucu (il) ve mahalle bilgisi kullanıcıların cihaz konumundan (GPS + ters coğrafi
// kodlama) türetiliyor. Bu iki alan herkese açık kayıtta tutulur ve gerçek zamanlı
// dinlenir; sunucu/mahalle listeleri bu kayıtlardaki farklı değerlerden anlık olarak
// oluşturulur. Sokak gibi daha hassas bilgi, yalnızca sahibinin okuyabildiği bir alt
// belgede (private/location) saklanır ve liderlik tablosuna hiç dahil edilmez.
class FirestoreLeaderboardRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val authRepository: AuthRepository,
    private val focusSessionRepository: FocusSessionRepository,
    private val locationRepository: LocationRepository
) : LeaderboardRepository {

    private fun observeAllEntries(): Flow<List<LeaderboardEntry>> = callbackFlow {
        val registration = firestore.collection(LEADERBOARD_COLLECTION)
            .addSnapshotListener { snapshot, _ ->
                val entries = snapshot?.documents.orEmpty().mapNotNull { it.toLeaderboardEntry() }
                trySend(entries)
            }
        awaitClose { registration.remove() }
    }

    override fun observeServers(): Flow<List<Server>> = observeAllEntries().map { entries ->
        entries.map { Server(it.serverId, it.serverId) }
            .distinctBy { it.id }
            .sortedBy { it.name }
    }

    override fun observeNeighborhoods(serverId: String): Flow<List<Neighborhood>> = observeAllEntries().map { entries ->
        entries.filter { it.serverId == serverId }
            .map { Neighborhood(it.neighborhoodId, it.serverId, it.neighborhoodId) }
            .distinctBy { it.id }
            .sortedBy { it.name }
    }

    override fun observeLeaderboard(serverId: String): Flow<List<LeaderboardEntry>> = callbackFlow {
        val currentUser = authRepository.currentUser

        val syncJob = currentUser?.let { user ->
            launch {
                focusSessionRepository.observeCompletedCount()
                    .combine(focusSessionRepository.observeCurrentStreakDays()) { completedCount, streakDays ->
                        completedCount to streakDays
                    }
                    .collect { (completedCount, streakDays) ->
                        firestore.collection(LEADERBOARD_COLLECTION)
                            .document(user.uid)
                            .set(
                                mapOf(
                                    "userName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Çoban"),
                                    "completedSessions" to completedCount,
                                    "streakDays" to streakDays
                                ),
                                SetOptions.merge()
                            )
                            .await()
                    }
            }
        }

        val registration = firestore.collection(LEADERBOARD_COLLECTION)
            .whereEqualTo("serverId", serverId)
            .addSnapshotListener { snapshot, _ ->
                val entries = snapshot?.documents.orEmpty()
                    .mapNotNull { it.toLeaderboardEntry() }
                    .sortedWith(compareBy({ it.neighborhoodId }, { -it.completedSessions }))
                trySend(entries)
            }

        awaitClose {
            syncJob?.cancel()
            registration.remove()
        }
    }

    override suspend fun syncCurrentUserLocation() {
        val user = authRepository.currentUser ?: return
        val locationInfo = locationRepository.getCurrentLocationInfo() ?: return
        val entryDocument = firestore.collection(LEADERBOARD_COLLECTION).document(user.uid)

        // İl/mahalle herkese açık sıralama için gerekli; sokak ise yalnızca sahibinin
        // okuyabildiği özel alt belgede tutulur (bkz. firestore.rules).
        entryDocument
            .set(
                mapOf(
                    "userName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Çoban"),
                    "serverId" to locationInfo.province,
                    "neighborhoodId" to locationInfo.neighborhood
                ),
                SetOptions.merge()
            )
            .await()

        entryDocument.collection(PRIVATE_SUBCOLLECTION).document(LOCATION_DOCUMENT)
            .set(mapOf("street" to (locationInfo.street ?: "")))
            .await()
    }

    override suspend fun setFocusTopic(topic: String): Boolean {
        val user = authRepository.currentUser ?: return false
        if (!FocusTopicModeration.isAppropriate(topic)) return false
        firestore.collection(LEADERBOARD_COLLECTION)
            .document(user.uid)
            .set(mapOf("focusTopic" to FocusTopicModeration.sanitize(topic)), SetOptions.merge())
            .await()
        return true
    }

    private fun DocumentSnapshot.toLeaderboardEntry(): LeaderboardEntry? {
        val userName = getString("userName") ?: return null
        val serverId = getString("serverId") ?: return null
        val neighborhoodId = getString("neighborhoodId") ?: return null
        return LeaderboardEntry(
            userId = id,
            userName = userName,
            serverId = serverId,
            neighborhoodId = neighborhoodId,
            completedSessions = (getLong("completedSessions") ?: 0L).toInt(),
            streakDays = (getLong("streakDays") ?: 0L).toInt(),
            focusTopic = getString("focusTopic")?.takeIf { it.isNotBlank() }
        )
    }
}
