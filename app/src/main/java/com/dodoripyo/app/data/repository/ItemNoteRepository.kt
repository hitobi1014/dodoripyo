package com.dodoripyo.app.data.repository

import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.ItemNoteEntity
import com.dodoripyo.app.domain.model.ItemNote
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 연습 항목의 메모 이력. */
class ItemNoteRepository @Inject constructor(private val database: AppDatabase, private val time: Clock) {
    private val dao get() = database.itemNoteDao()

    /** 세션에 담긴 항목마다의 메모(키는 항목 id). 예전 연습에서 쓴 것도 모두, 최근 것부터. */
    fun observeBySession(sessionId: String): Flow<Map<String, List<ItemNote>>> =
        dao.observeBySession(sessionId).map { rows -> rows.groupBy({ it.itemId }, { it.toNote() }) }

    /** 빈 메모는 남기지 않는다. [sessionItemId]는 메모를 쓴 연습 칸이다. */
    suspend fun add(itemId: String, sessionItemId: String?, body: String, now: Long = time.millis()) {
        val text = body.trim().ifEmpty { return }
        dao.insert(ItemNoteEntity(UUID.randomUUID().toString(), itemId, sessionItemId, text, now, updatedAt = now))
    }

    /** 내용만 고치고 쓴 시각은 그대로 둔다. 비우면 고치지 않는다. */
    suspend fun update(id: String, body: String, now: Long = time.millis()) {
        val text = body.trim().ifEmpty { return }
        dao.updateBody(id, text, now)
    }

    /** 고정은 항목마다 하나다. 새로 고정하면 먼저 고정한 것은 풀린다. */
    suspend fun setPinned(id: String, isPinned: Boolean, now: Long = time.millis()) =
        if (isPinned) dao.pin(id, now) else dao.unpinSiblings(id, now)

    suspend fun delete(id: String) = dao.deleteById(id)

    private fun ItemNoteEntity.toNote() = ItemNote(id, body, createdAt, isPinned = pinnedAt != null)
}
