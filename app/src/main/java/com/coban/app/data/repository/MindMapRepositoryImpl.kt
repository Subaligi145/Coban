package com.coban.app.data.repository

import com.coban.app.data.local.MindMapDao
import com.coban.app.data.local.MindMapRegionEntity
import com.coban.app.domain.model.MindMapRegion
import com.coban.app.domain.model.ThoughtCategory
import com.coban.app.domain.repository.MindMapRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class MindMapRepositoryImpl @Inject constructor(
    private val dao: MindMapDao
) : MindMapRepository {

    override fun observeRegions(): Flow<List<MindMapRegion>> = dao.observeAll().map { rows ->
        val byId = rows.associateBy { it.categoryId }
        ThoughtCategory.entries.map { category ->
            val row = byId[category.id]
            MindMapRegion(
                category = category,
                selectionCount = row?.selectionCount ?: 0,
                manualShareOverride = row?.manualShareOverride,
                positionX = row?.positionX,
                positionY = row?.positionY
            )
        }
    }

    override suspend fun registerOccurrence(category: ThoughtCategory) {
        dao.incrementOccurrence(category.id)
    }

    override suspend fun growManually(category: ThoughtCategory, delta: Float) {
        val existing = dao.get(category.id)
        val current = existing?.manualShareOverride ?: category.researchBaseline
        val updated = (current + delta).coerceIn(MindMapRegion.MIN_SHARE, MindMapRegion.MAX_SHARE)
        dao.upsert(
            (existing ?: MindMapRegionEntity(categoryId = category.id)).copy(manualShareOverride = updated)
        )
    }

    override suspend fun setPosition(category: ThoughtCategory, x: Float, y: Float) {
        val existing = dao.get(category.id)
        dao.upsert(
            (existing ?: MindMapRegionEntity(categoryId = category.id)).copy(positionX = x, positionY = y)
        )
    }

    override suspend fun resetToDefault(category: ThoughtCategory) {
        dao.clearManualAdjustments(category.id)
    }
}
