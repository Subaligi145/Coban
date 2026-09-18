package com.coban.app.data.repository

import com.coban.app.data.local.ThoughtDao
import com.coban.app.data.local.ThoughtEntity
import com.coban.app.domain.model.Thought
import com.coban.app.domain.model.ThoughtCategory
import com.coban.app.domain.model.ThoughtCategory.BODY_SENSES
import com.coban.app.domain.model.ThoughtCategory.FOOD
import com.coban.app.domain.model.ThoughtCategory.FUTURE_WORRY
import com.coban.app.domain.model.ThoughtCategory.LEISURE
import com.coban.app.domain.model.ThoughtCategory.OTHER
import com.coban.app.domain.model.ThoughtCategory.PHONE_SOCIAL
import com.coban.app.domain.repository.ThoughtRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

private val BUILT_IN_THOUGHTS = listOf(
    "Telefonuma bir bakayım mı?" to PHONE_SOCIAL,
    "Sosyal medyada ne oluyor acaba?" to PHONE_SOCIAL,
    "Karnım acıktı sanki" to FOOD,
    "Şu mesaja cevap vermeliyim" to PHONE_SOCIAL,
    "Bir kahve iyi giderdi" to FOOD,
    "Yarın ne yapacağım?" to FUTURE_WORRY,
    "Şu videoyu izlesem mi?" to LEISURE,
    "Biraz gerinsem mi?" to BODY_SENSES,
    "Haberlerde ne var acaba?" to PHONE_SOCIAL,
    "Müzik açsam mı?" to LEISURE,
    "Az sonra ne yiyeceğim?" to FOOD,
    "Bugün hava nasıldı?" to OTHER
)

class ThoughtRepositoryImpl @Inject constructor(
    private val dao: ThoughtDao
) : ThoughtRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch {
            if (dao.count() == 0) {
                dao.insertAll(
                    BUILT_IN_THOUGHTS.map { (text, category) ->
                        ThoughtEntity(text = text, isBuiltIn = true, categoryId = category.id)
                    }
                )
            }
        }
    }

    override fun observeThoughts(): Flow<List<Thought>> =
        dao.observeAll().map { list ->
            list.map { Thought(it.id, it.text, it.isBuiltIn, ThoughtCategory.fromId(it.categoryId)) }
        }

    override suspend fun addThought(text: String, category: ThoughtCategory) {
        dao.insert(ThoughtEntity(text = text, isBuiltIn = false, categoryId = category.id))
    }

    override suspend fun removeThought(id: Long) {
        dao.delete(ThoughtEntity(id = id, text = "", isBuiltIn = false))
    }
}
