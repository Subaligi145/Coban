package com.coban.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class CommitmentEntity(
    @PrimaryKey val sessionId: Long,
    val pledgeText: String
)
