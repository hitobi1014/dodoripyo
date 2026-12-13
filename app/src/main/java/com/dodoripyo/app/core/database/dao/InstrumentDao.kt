package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.InstrumentEntity
import kotlinx.coroutines.flow.Flow

/** 사용자 데이터는 삭제하지 않고 archived_at으로 보관한다. */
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
}
