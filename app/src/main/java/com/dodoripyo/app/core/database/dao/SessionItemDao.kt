package com.dodoripyo.app.core.database.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.SessionItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionItemDao {
    @Insert
    suspend fun insert(sessionItem: SessionItemEntity)

    @Update
    suspend fun update(sessionItem: SessionItemEntity)

    @Query("SELECT * FROM session_item WHERE session_id = :sessionId ORDER BY sort_order")
    fun observeBySession(sessionId: String): Flow<List<SessionItemEntity>>

    @Query("DELETE FROM session_item WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM session_item WHERE session_id = :sessionId ORDER BY sort_order")
    suspend fun getBySession(sessionId: String): List<SessionItemEntity>

    @Query("SELECT COUNT(*) FROM session_item WHERE item_id = :itemId")
    suspend fun countByItem(itemId: String): Int

    @Query(
        "SELECT session_item.* FROM session_item " +
            "JOIN practice_session ON practice_session.id = session_item.session_id " +
            "WHERE practice_session.status = 'DONE' ORDER BY session_item.sort_order"
    )
    fun observeDone(): Flow<List<SessionItemEntity>>

    /** [itemId]를 끝난 세션에서 마지막으로 연습한 칸. 세트도 메모도 없이 지나간 칸은 뺀다. */
    @Query(
        "SELECT session_item.* FROM session_item " +
            "JOIN practice_session ON practice_session.id = session_item.session_id " +
            "WHERE session_item.item_id = :itemId AND practice_session.status = 'DONE' " +
            "AND (session_item.memo IS NOT NULL OR EXISTS (SELECT 1 FROM set_log " +
            "WHERE set_log.session_item_id = session_item.id AND set_log.done_at IS NOT NULL)) " +
            "ORDER BY practice_session.started_at DESC, session_item.sort_order DESC LIMIT 1"
    )
    suspend fun findLastPracticed(itemId: String): SessionItemEntity?

    /** [itemId]를 끝난 세션에서 세트를 끝내고 지나간 칸. 최근 것부터 [limit]개. [chapterId]가 있으면 그 번호를 한 칸만. */
    @Query(
        "SELECT session_item.id AS session_item_id, practice_session.started_at AS started_at, " +
            "session_item.chapter_id AS chapter_id " +
            "FROM session_item JOIN practice_session ON practice_session.id = session_item.session_id " +
            "WHERE session_item.item_id = :itemId AND practice_session.status = 'DONE' " +
            "AND EXISTS (SELECT 1 FROM set_log WHERE set_log.session_item_id = session_item.id " +
            "AND set_log.done_at IS NOT NULL AND (:chapterId IS NULL " +
            "OR COALESCE(set_log.chapter_id, session_item.chapter_id) = :chapterId)) " +
            "ORDER BY practice_session.started_at DESC, session_item.sort_order DESC LIMIT :limit"
    )
    suspend fun findRecentPracticed(itemId: String, limit: Int, chapterId: String? = null): List<PracticedRow>

    /** [instrumentId] 악기의 세션에서 항목을 마지막으로 쓴 시각. */
    @Query(
        "SELECT session_item.item_id AS item_id, MAX(practice_session.started_at) AS last_used_at " +
            "FROM session_item JOIN practice_session ON practice_session.id = session_item.session_id " +
            "WHERE practice_session.instrument_id = :instrumentId GROUP BY session_item.item_id"
    )
    fun observeLastUsed(instrumentId: String): Flow<List<ItemLastUsed>>

    /** 끝난 세션에서 항목에 쓴 시간. 최근 것부터. */
    @Query(
        "SELECT session_item.item_id AS item_id, session_item.active_seconds AS seconds " +
            "FROM session_item JOIN practice_session ON practice_session.id = session_item.session_id " +
            "WHERE practice_session.ended_at IS NOT NULL AND session_item.active_seconds > 0 " +
            "ORDER BY practice_session.started_at DESC"
    )
    fun observeDurations(): Flow<List<ItemDuration>>
}

data class ItemLastUsed(
    @ColumnInfo(name = "item_id") val itemId: String,
    @ColumnInfo(name = "last_used_at") val lastUsedAt: Long
)

data class PracticedRow(
    @ColumnInfo(name = "session_item_id") val sessionItemId: String,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "chapter_id") val chapterId: String?
)

data class ItemDuration(@ColumnInfo(name = "item_id") val itemId: String, val seconds: Int)
