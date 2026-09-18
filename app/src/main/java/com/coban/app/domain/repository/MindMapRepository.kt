package com.coban.app.domain.repository

import com.coban.app.domain.model.MindMapRegion
import com.coban.app.domain.model.ThoughtCategory
import kotlinx.coroutines.flow.Flow

interface MindMapRepository {
    /** Tüm kategoriler için güncel alanları (araştırma tabanlı + organik büyüme + elle ayar) döner. */
    fun observeRegions(): Flow<List<MindMapRegion>>

    /** Bir düşünce gerçekten karşılaşıldığında (eklendiğinde veya sürüde fark edildiğinde) çağrılır. */
    suspend fun registerOccurrence(category: ThoughtCategory)

    suspend fun growManually(category: ThoughtCategory, delta: Float)

    suspend fun setPosition(category: ThoughtCategory, x: Float, y: Float)
}
