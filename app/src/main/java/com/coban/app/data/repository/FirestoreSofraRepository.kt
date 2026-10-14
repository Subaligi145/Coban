package com.coban.app.data.repository

import com.coban.app.domain.model.SchoolEmail
import com.coban.app.domain.model.SofraMember
import com.coban.app.domain.model.SofraMode
import com.coban.app.domain.model.SofraRoom
import com.coban.app.domain.model.SofraRules
import com.coban.app.domain.model.SofraStatus
import com.coban.app.domain.repository.AuthRepository
import com.coban.app.domain.repository.SofraRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import kotlin.random.Random

private const val ROOMS_COLLECTION = "sofra_rooms"
private const val CODE_ATTEMPTS = 5

// Bir sofra tek bir belgede tutulur; üyeler "members.<uid>" alt haritasında. Böylece masadaki
// herkes tek bir anlık dinleyiciyle bütün durumu görür ve "hesabı kim öder" yarışı tek bir
// transaction ile çözülür (bkz. firestore.rules: herkes yalnızca kendi üye kaydını yazabilir).
class FirestoreSofraRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val authRepository: AuthRepository
) : SofraRepository {

    private fun room(code: String) = firestore.collection(ROOMS_COLLECTION).document(code)

    private fun requireUser() = checkNotNull(authRepository.currentUser) { "Sofra için giriş gerekli" }

    private fun displayName(): String =
        authRepository.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Çoban"

    override suspend fun createRoom(
        mode: SofraMode,
        stake: String,
        targetMinutes: Int,
        campusOnly: Boolean
    ): Result<String> = runCatching {
        val user = requireUser()
        repeat(CODE_ATTEMPTS) {
            val code = (1..SofraRules.CODE_LENGTH)
                .map { SofraRules.CODE_ALPHABET[Random.nextInt(SofraRules.CODE_ALPHABET.length)] }
                .joinToString("")
            val created = firestore.runTransaction { transaction ->
                val ref = room(code)
                if (transaction.get(ref).exists()) return@runTransaction false
                transaction.set(
                    ref,
                    mapOf(
                        "hostId" to user.uid,
                        "mode" to mode.name,
                        "stake" to SofraRules.sanitizeStake(stake, mode),
                        "targetMinutes" to targetMinutes,
                        "campusOnly" to campusOnly,
                        "status" to SofraStatus.Waiting.name,
                        "createdAt" to System.currentTimeMillis(),
                        "startedAt" to null,
                        "endedAt" to null,
                        "payerId" to null,
                        "payerName" to null,
                        "members" to mapOf(user.uid to memberData(campusOnly))
                    )
                )
                true
            }.await()
            if (created) return@runCatching code
        }
        error("Oda kodu üretilemedi, tekrar dene")
    }

    override suspend fun isCampusOnly(code: String): Boolean? {
        val snapshot = room(code).get().await()
        if (!snapshot.exists()) return null
        return snapshot.getBoolean("campusOnly") ?: false
    }

    override suspend fun joinRoom(code: String): Result<Unit> = runCatching {
        val user = requireUser()
        val snapshot = room(code).get().await()
        require(snapshot.exists()) { "Bu kodla bir sofra bulunamadı" }
        val alreadyMember = snapshot.get("members.${user.uid}") != null
        require(alreadyMember || snapshot.getString("status") == SofraStatus.Waiting.name) {
            "Bu sofra çoktan başladı"
        }
        if (!alreadyMember) {
            val campusOnly = snapshot.getBoolean("campusOnly") ?: false
            room(code).update("members.${user.uid}", memberData(campusOnly)).await()
        }
    }

    override fun observeRoom(code: String): Flow<SofraRoom?> = callbackFlow {
        val registration = room(code).addSnapshotListener { snapshot, _ ->
            trySend(snapshot?.toSofraRoom())
        }
        awaitClose { registration.remove() }
    }

    override suspend fun setPhoneDown(code: String, phoneDown: Boolean) {
        val user = requireUser()
        room(code).update("members.${user.uid}.phoneDown", phoneDown).await()
    }

    override suspend fun startSession(code: String) {
        room(code).update(
            mapOf(
                "status" to SofraStatus.Active.name,
                "startedAt" to System.currentTimeMillis()
            )
        ).await()
    }

    override suspend fun reportLift(code: String) {
        val user = requireUser()
        val name = displayName()
        firestore.runTransaction { transaction ->
            val ref = room(code)
            val snapshot = transaction.get(ref)
            if (snapshot.getString("status") != SofraStatus.Active.name) return@runTransaction
            val updates = mutableMapOf<String, Any>("members.${user.uid}.phoneDown" to false)
            if (snapshot.get("members.${user.uid}.liftedAt") == null) {
                updates["members.${user.uid}.liftedAt"] = System.currentTimeMillis()
            }
            if (snapshot.getString("payerId") == null) {
                updates["payerId"] = user.uid
                updates["payerName"] = name
            }
            transaction.update(ref, updates)
        }.await()
    }

    override suspend fun finishSession(code: String) {
        // Birden çok cihaz aynı anda bitirmeye çalışabilir; yalnızca ilki yazar.
        firestore.runTransaction { transaction ->
            val ref = room(code)
            val snapshot = transaction.get(ref)
            if (snapshot.getString("status") != SofraStatus.Active.name) return@runTransaction
            transaction.update(
                ref,
                mapOf(
                    "status" to SofraStatus.Finished.name,
                    "endedAt" to System.currentTimeMillis()
                )
            )
        }.await()
    }

    override suspend fun leaveRoom(code: String) {
        val user = requireUser()
        val snapshot = room(code).get().await()
        if (!snapshot.exists()) return
        // Ev sahibi beklerken çıkarsa sofra dağılır; başlamış/bitmiş bir sofra ise kayıt olarak kalır.
        if (snapshot.getString("hostId") == user.uid && snapshot.getString("status") == SofraStatus.Waiting.name) {
            room(code).delete().await()
        } else if (snapshot.getString("status") == SofraStatus.Waiting.name) {
            room(code).update("members.${user.uid}", FieldValue.delete()).await()
        }
    }

    private fun memberData(campusOnly: Boolean) = mapOf(
        "name" to displayName(),
        "phoneDown" to false,
        "liftedAt" to null,
        "school" to if (campusOnly) SchoolEmail.schoolDomain(authRepository.currentUser?.email) else null
    )

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toSofraRoom(): SofraRoom? {
        if (!exists()) return null
        val hostId = getString("hostId") ?: return null
        val mode = getString("mode")?.let { name -> SofraMode.entries.find { it.name == name } } ?: SofraMode.Friends
        val status = getString("status")?.let { name -> SofraStatus.entries.find { it.name == name } }
            ?: SofraStatus.Waiting
        val rawMembers = get("members") as? Map<String, Map<String, Any?>> ?: emptyMap()
        val members = rawMembers.map { (uid, data) ->
            SofraMember(
                uid = uid,
                name = data["name"] as? String ?: "Çoban",
                phoneDown = data["phoneDown"] as? Boolean ?: false,
                liftedAt = (data["liftedAt"] as? Number)?.toLong(),
                school = data["school"] as? String
            )
        }.sortedBy { it.name }
        return SofraRoom(
            code = id,
            hostId = hostId,
            mode = mode,
            stake = getString("stake") ?: mode.defaultStake,
            targetMinutes = (getLong("targetMinutes") ?: 60L).toInt(),
            status = status,
            startedAt = getLong("startedAt"),
            endedAt = getLong("endedAt"),
            payerId = getString("payerId"),
            payerName = getString("payerName"),
            members = members,
            campusOnly = getBoolean("campusOnly") ?: false
        )
    }
}
