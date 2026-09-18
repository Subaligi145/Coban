package com.coban.app.domain.model

data class Server(
    val id: String,
    val name: String
)

data class Neighborhood(
    val id: String,
    val serverId: String,
    val name: String
)

data class LeaderboardEntry(
    val userId: String,
    val userName: String,
    val serverId: String,
    val neighborhoodId: String,
    val completedSessions: Int,
    val streakDays: Int,
    // Kullanıcının "şu an ne için odaklanıyorum" diye seçtiği başlık: sabit bir ThoughtCategory
    // adı ya da kendi yazdığı kısa bir metin (bkz. FocusTopicModeration). Herkese açıktır.
    val focusTopic: String? = null
)
