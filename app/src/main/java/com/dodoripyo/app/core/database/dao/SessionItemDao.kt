package com.dodoripyo.app.core.database.dao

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
}
