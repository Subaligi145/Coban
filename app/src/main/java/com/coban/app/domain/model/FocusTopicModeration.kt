package com.coban.app.domain.model

/**
 * Liderlik tablosunda herkese açık gösterilecek serbest metin "odak konusu" için hafif bir
 * uygunluk kontrolü. Bu istemci tarafında yapılan basit bir denylist filtresidir; değiştirilmiş
 * bir APK bunu atlatabilir, gerçek bir moderasyon için sunucu tarafında (ör. Cloud Functions)
 * ayrıca bir kontrol eklenmesi önerilir.
 */
object FocusTopicModeration {
    private const val MAX_LENGTH = 24

    private val DENYLIST = listOf(
        "amk", "aq", "orospu", "piç", "yarrak", "siktir", "göt", "sik",
        "fuck", "shit", "bitch", "nigger", "cunt", "asshole"
    )

    fun sanitize(raw: String): String = raw.trim().take(MAX_LENGTH)

    fun isAppropriate(raw: String): Boolean {
        val text = sanitize(raw)
        if (text.isBlank()) return false
        val normalized = text.lowercase()
        return DENYLIST.none { normalized.contains(it) }
    }
}
