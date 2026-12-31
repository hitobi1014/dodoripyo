package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.InstrumentEntity
import kotlinx.coroutines.flow.Flow

/** 보관은 archived_at으로 한다. 사용자가 직접 지울 때만 [delete]를 부른다. */
@Dao
interface InstrumentDao {
    @Insert
    suspend fun insert(instrument: InstrumentEntity)

    @Update
    suspend fun update(instrument: InstrumentEntity)

    @Query("SELECT * FROM instrument WHERE archived_at IS NULL ORDER BY name")
    fun observeActive(): Flow<List<InstrumentEntity>>

    @Query("SELECT * FROM instrument WHERE id = :id")
    fun observeById(id: String): Flow<InstrumentEntity?>

    @Query("UPDATE instrument SET archived_at = :archivedAt, updated_at = :archivedAt WHERE id = :id")
    suspend fun archive(id: String, archivedAt: Long)

    @Query("SELECT * FROM instrument WHERE archived_at IS NOT NULL ORDER BY name")
    fun observeArchived(): Flow<List<InstrumentEntity>>

    @Query("UPDATE instrument SET archived_at = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun unarchive(id: String, updatedAt: Long)

    /** 끝낸 연습 기록. 항목과 세트는 함께 지워진다. */
    @Query("DELETE FROM practice_session WHERE instrument_id = :id AND status = 'DONE'")
    suspend fun deleteRecords(id: String)

    @Query("UPDATE song SET instrument_id = NULL, updated_at = :now WHERE instrument_id = :id")
    suspend fun clearFromSongs(id: String, now: Long)

    @Query("UPDATE book SET instrument_id = NULL, updated_at = :now WHERE instrument_id = :id")
    suspend fun clearFromBooks(id: String, now: Long)

    @Query("UPDATE routine SET instrument_id = NULL, updated_at = :now WHERE instrument_id = :id")
    suspend fun clearFromRoutines(id: String, now: Long)

    @Query("DELETE FROM instrument WHERE id = :id")
    suspend fun deleteById(id: String)

    /** 악기와 그 악기의 연습 기록을 지운다. 곡, 교재, 루틴은 악기만 비우고 남긴다. */
    @Transaction
    suspend fun delete(id: String, now: Long) {
        deleteRecords(id)
        clearFromSongs(id, now)
        clearFromBooks(id, now)
        clearFromRoutines(id, now)
        deleteById(id)
    }
}
