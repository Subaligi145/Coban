package com.coban.app.data.repository

import com.coban.app.data.local.ThoughtDao
import com.coban.app.data.local.ThoughtEntity
import com.coban.app.domain.model.Thought
import com.coban.app.domain.repository.ThoughtRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

private val BUILT_IN_THOUGHTS = listOf(
    "Telefonuma bir bakayım mı?",
    "Sosyal medyada ne oluyor acaba?",
    "Karnım acıktı sanki",
    "Şu mesaja cevap vermeliyim",
    "Bir kahve iyi giderdi",
    "Yarın ne yapacağım?",
    "Şu videoyu izlesem mi?",
    "Biraz gerinsem mi?",
    "Haberlerde ne var acaba?",
    "Müzik açsam mı?",
    "Az sonra ne yiyeceğim?",
    "Bugün hava nasıldı?"
)

class ThoughtRepositoryImpl @Inject constructor(
    private val dao: ThoughtDao
) : ThoughtRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch {
            if (dao.count() == 0) {
                dao.insertAll(BUILT_IN_THOUGHTS.map { ThoughtEntity(text = it, isBuiltIn = true) })
            }
        }
    }

    override fun observeThoughts(): Flow<List<Thought>> =
        dao.observeAll().map { list -> list.map { Thought(it.id, it.text, it.isBuiltIn) } }

    override suspend fun addThought(text: String) {
        dao.insert(ThoughtEntity(text = text, isBuiltIn = false))
    }

    override suspend fun removeThought(id: Long) {
        dao.delete(ThoughtEntity(id = id, text = "", isBuiltIn = false))
    }
}
