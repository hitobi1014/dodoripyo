package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.SetLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SetLogDao {
    @Insert
    suspend fun insert(setLog: SetLogEntity)

    @Update
    suspend fun update(setLog: SetLogEntity)

    @Query("SELECT * FROM set_log WHERE session_item_id = :sessionItemId ORDER BY set_index")
    fun observeBySessionItem(sessionItemId: String): Flow<List<SetLogEntity>>

    @Query("DELETE FROM set_log WHERE id = :id")
    suspend fun deleteById(id: String)

    /** 끝난 세션의 완료 세트. */
    @Query(
        "SELECT set_log.* FROM set_log JOIN session_item ON session_item.id = set_log.session_item_id " +
            "JOIN practice_session ON practice_session.id = session_item.session_id " +
            "WHERE practice_session.status = 'DONE' AND set_log.done_at IS NOT NULL ORDER BY set_log.set_index"
    )
    fun observeDone(): Flow<List<SetLogEntity>>

    @Query("SELECT * FROM set_log WHERE session_item_id = :sessionItemId AND done_at IS NOT NULL ORDER BY set_index")
    suspend fun getDone(sessionItemId: String): List<SetLogEntity>

    @Update
    suspend fun updateAll(setLogs: List<SetLogEntity>)

    /** 세션을 끝낼 때 미완료 세트를 지운다(Q20). */
    @Query(
        "DELETE FROM set_log WHERE done_at IS NULL AND session_item_id IN " +
            "(SELECT id FROM session_item WHERE session_id = :sessionId)"
    )
    suspend fun deleteUncompletedBySession(sessionId: String)

    @Query(
        "SELECT set_log.* FROM set_log JOIN session_item ON session_item.id = set_log.session_item_id " +
            "WHERE session_item.session_id = :sessionId ORDER BY set_log.set_index"
    )
    fun observeBySession(sessionId: String): Flow<List<SetLogEntity>>

    @Query(
        "SELECT set_log.* FROM set_log JOIN session_item ON session_item.id = set_log.session_item_id " +
            "WHERE session_item.session_id = :sessionId ORDER BY set_log.set_index"
    )
    suspend fun getBySession(sessionId: String): List<SetLogEntity>
}
