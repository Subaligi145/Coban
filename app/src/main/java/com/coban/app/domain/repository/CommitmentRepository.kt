package com.coban.app.domain.repository

import com.coban.app.domain.model.Commitment
import kotlinx.coroutines.flow.Flow

interface CommitmentRepository {
    suspend fun savePledge(sessionId: Long, pledgeText: String)
    suspend fun getPledge(sessionId: Long): Commitment?
    fun observePledgesBySessionId(): Flow<Map<Long, String>>
}
