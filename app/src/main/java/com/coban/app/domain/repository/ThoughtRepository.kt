package com.coban.app.domain.repository

import com.coban.app.domain.model.Thought
import com.coban.app.domain.model.ThoughtCategory
import kotlinx.coroutines.flow.Flow

interface ThoughtRepository {
    fun observeThoughts(): Flow<List<Thought>>
    suspend fun addThought(text: String, category: ThoughtCategory = ThoughtCategory.OTHER)
    suspend fun removeThought(id: Long)
}
