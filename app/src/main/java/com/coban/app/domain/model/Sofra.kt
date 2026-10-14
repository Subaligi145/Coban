package com.coban.app.domain.model

/**
 * Sofra: masadaki herkesin telefonunu ekranı aşağı bakacak şekilde bıraktığı ortak
 * telefonsuz oturum. İlk kaldıran "hesabı" (çay, tatlı, bulaşık...) üstlenir.
 */
enum class SofraMode(val emoji: String, val displayName: String, val defaultStake: String) {
    Breakfast("🍳", "Pazar kahvaltısı", "Bulaşıkları yıkar"),
    Iftar("🌙", "İftar sofrası", "Sahurda çayı demler"),
    Dinner("🍽️", "Akşam yemeği", "Sofrayı toplar"),
    Friends("☕", "Arkadaş buluşması", "Çayları ısmarlar"),
    Holiday("🍬", "Bayram ziyareti", "Tatlıyı getirir"),
    Study("📚", "Ders / sınav", "Herkese simit alır")
}

enum class SofraStatus { Waiting, Active, Finished }

data class SofraMember(
    val uid: String,
    val name: String,
    val phoneDown: Boolean,
    // Oturum başladıktan sonra telefonu ilk kez kaldırdığı an; hiç kaldırmadıysa null.
    val liftedAt: Long?,
    // Kampüs sofrasında üyenin doğrulanmış okulu (örn. "itu.edu.tr"); diğer sofralarda null.
    val school: String? = null
)

data class SofraRoom(
    val code: String,
    val hostId: String,
    val mode: SofraMode,
    val stake: String,
    val targetMinutes: Int,
    val status: SofraStatus,
    val startedAt: Long?,
    val endedAt: Long?,
    // Hesabı üstlenen: oturum sırasında telefonunu ilk kaldıran üye.
    val payerId: String?,
    val payerName: String?,
    val members: List<SofraMember>,
    // Yalnızca doğrulanmış .edu.tr hesabı olan ve eduroam'a bağlı kişilerin katılabildiği sofra.
    val campusOnly: Boolean = false
) {
    val everyoneDown: Boolean
        get() = members.isNotEmpty() && members.all { it.phoneDown }

    // Hedef süre dolduğunda oturum kendiliğinden biter.
    val endsAt: Long?
        get() = startedAt?.let { it + targetMinutes * 60_000L }

    fun durationMillis(now: Long): Long {
        val start = startedAt ?: return 0L
        return ((endedAt ?: now) - start).coerceAtLeast(0L)
    }

    // Telefonsuz kalınan süreye göre sıralanmış üyeler: hiç kaldırmayan en üstte.
    fun standings(): List<SofraMember> =
        members.sortedWith(compareBy<SofraMember> { it.liftedAt != null }.thenByDescending { it.liftedAt ?: 0L })
}

object SofraRules {
    // Karıştırılması kolay harfler (0/O, 1/I) çıkarıldı; kod masada sesli okunacak.
    const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val CODE_LENGTH = 5
    const val MAX_STAKE_LENGTH = 60
    const val MIN_MEMBERS = 2
    // Herkes telefonunu bıraktıktan sonra oturumun başlaması için beklenen süre.
    const val START_COUNTDOWN_MILLIS = 3_000L
    val TARGET_MINUTE_OPTIONS = listOf(15, 30, 60, 90, 120)

    // Oturum ancak masada en az iki kişi varken ve herkesin telefonu aşağıdayken başlar.
    fun canStart(room: SofraRoom): Boolean =
        room.status == SofraStatus.Waiting && room.members.size >= MIN_MEMBERS && room.everyoneDown

    fun shouldFinish(room: SofraRoom, now: Long): Boolean =
        room.status == SofraStatus.Active && (room.endsAt ?: Long.MAX_VALUE) <= now

    fun normalizeCode(input: String): String =
        input.uppercase().filter { it in CODE_ALPHABET }.take(CODE_LENGTH)

    fun sanitizeStake(input: String, mode: SofraMode): String =
        input.trim().take(MAX_STAKE_LENGTH).ifBlank { mode.defaultStake }

    /**
     * Ekranı aşağı bakan telefonda yerçekimi z ekseninde negatif okunur (~ -9.8).
     * Masadaki küçük titreşimler yanlış alarm vermesin diye eşik bilerek gevşek tutuldu.
     */
    fun isFaceDown(x: Float, y: Float, z: Float): Boolean =
        z < -7.5f && kotlin.math.abs(x) < 4f && kotlin.math.abs(y) < 4f

    fun formatDuration(millis: Long): String {
        val totalMinutes = millis / 60_000
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 -> "$hours sa $minutes dk"
            else -> "$minutes dk"
        }
    }

    fun shareText(room: SofraRoom, now: Long): String = buildString {
        append("${room.mode.emoji} ${room.mode.displayName}: ")
        append("${room.members.size} kişi ${formatDuration(room.durationMillis(now))} telefonsuz sohbet ettik.")
        if (room.payerName != null) {
            append(" Telefonu ilk kaldıran ${room.payerName}: ${room.stake} 😄")
        } else {
            append(" Kimse telefonuna dokunmadı, hesap ödenmedi! 🏆")
        }
        append(" #ÇobanSofra")
    }
}
