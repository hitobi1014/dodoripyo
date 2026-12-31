package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.dodoripyo.app.core.database.entity.ItemNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemNoteDao {
    @Insert
    suspend fun insert(note: ItemNoteEntity)

    /** 세션에 담긴 항목들의 메모. 최근 것부터. */
    @Query(
        "SELECT * FROM item_note WHERE item_id IN " +
            "(SELECT item_id FROM session_item WHERE session_id = :sessionId) ORDER BY created_at DESC, id"
    )
    fun observeBySession(sessionId: String): Flow<List<ItemNoteEntity>>

    /** 연습에서 쓴 모든 메모. 쓴 순서다. */
    @Query("SELECT * FROM item_note WHERE session_item_id IS NOT NULL ORDER BY created_at, id")
    fun observeWrittenInSessions(): Flow<List<ItemNoteEntity>>

    @Query("UPDATE item_note SET body = :body, updated_at = :now WHERE id = :id")
    suspend fun updateBody(id: String, body: String, now: Long)

    @Query("DELETE FROM item_note WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query(
        "UPDATE item_note SET pinned_at = NULL, updated_at = :now WHERE pinned_at IS NOT NULL " +
            "AND item_id = (SELECT item_id FROM item_note WHERE id = :id)"
    )
    suspend fun unpinSiblings(id: String, now: Long)

    @Query("UPDATE item_note SET pinned_at = :now, updated_at = :now WHERE id = :id")
    suspend fun markPinned(id: String, now: Long)

    /** 같은 항목에서 먼저 고정한 메모는 풀린다. */
    @Transaction
    suspend fun pin(id: String, now: Long) {
        unpinSiblings(id, now)
        markPinned(id, now)
    }
}
