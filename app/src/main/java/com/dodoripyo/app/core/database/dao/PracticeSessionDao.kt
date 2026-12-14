package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.PracticeSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PracticeSessionDao {
    @Insert
    suspend fun insert(practiceSession: PracticeSessionEntity)

    @Update
    suspend fun update(practiceSession: PracticeSessionEntity)

    @Query("SELECT * FROM practice_session ORDER BY started_at DESC")
    fun observeAll(): Flow<List<PracticeSessionEntity>>

    @Query("SELECT * FROM practice_session WHERE id = :id")
    fun observeById(id: String): Flow<PracticeSessionEntity?>

    @Query("DELETE FROM practice_session WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM practice_session WHERE status = 'IN_PROGRESS' LIMIT 1")
    fun observeInProgress(): Flow<PracticeSessionEntity?>

    @Query("SELECT * FROM practice_session WHERE status = 'DONE' ORDER BY started_at DESC")
    fun observeDone(): Flow<List<PracticeSessionEntity>>

    @Query("SELECT * FROM practice_session WHERE status = 'IN_PROGRESS' LIMIT 1")
    suspend fun findInProgress(): PracticeSessionEntity?

    @Query("UPDATE practice_session SET memo = :memo, updated_at = :now WHERE id = :id AND status = 'DONE'")
    suspend fun updateMemo(id: String, memo: String?, now: Long)

    /** 끝낸 세션만 지운다. 항목과 세트는 함께 지워지고 업적은 남는다. */
    @Query("DELETE FROM practice_session WHERE id = :id AND status = 'DONE'")
    suspend fun deleteDone(id: String)
}
