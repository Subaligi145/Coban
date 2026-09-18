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
    val street: String?,
    val completedSessions: Int,
    val streakDays: Int
)
