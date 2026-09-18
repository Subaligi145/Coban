package com.coban.app.domain.repository

import com.coban.app.domain.model.Thought
import kotlinx.coroutines.flow.Flow

interface ThoughtRepository {
    fun observeThoughts(): Flow<List<Thought>>
    suspend fun addThought(text: String)
    suspend fun removeThought(id: Long)
}
