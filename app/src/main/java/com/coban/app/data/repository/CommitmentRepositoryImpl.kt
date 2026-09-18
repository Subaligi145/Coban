package com.coban.app.data.repository

import com.coban.app.data.local.CommitmentDao
import com.coban.app.data.local.CommitmentEntity
import com.coban.app.domain.model.Commitment
import com.coban.app.domain.repository.CommitmentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class CommitmentRepositoryImpl @Inject constructor(
    private val dao: CommitmentDao
) : CommitmentRepository {

    override suspend fun savePledge(sessionId: Long, pledgeText: String) {
        dao.insert(CommitmentEntity(sessionId, pledgeText))
    }

    override suspend fun getPledge(sessionId: Long): Commitment? =
        dao.getBySessionId(sessionId)?.let { Commitment(it.sessionId, it.pledgeText) }

    override fun observePledgesBySessionId(): Flow<Map<Long, String>> =
        dao.observeAll().map { list -> list.associate { it.sessionId to it.pledgeText } }
}
