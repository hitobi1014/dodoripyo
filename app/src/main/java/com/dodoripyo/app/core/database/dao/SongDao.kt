package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.SongEntity
import kotlinx.coroutines.flow.Flow

/** 사용자 데이터는 삭제하지 않고 archived_at으로 보관한다. */
@Dao
interface SongDao {
    @Insert
    suspend fun insert(song: SongEntity)

    @Update
    suspend fun update(song: SongEntity)

    @Query("SELECT * FROM song WHERE archived_at IS NULL ORDER BY title")
    fun observeActive(): Flow<List<SongEntity>>

    @Query("SELECT * FROM song WHERE id = :id")
    fun observeById(id: String): Flow<SongEntity?>

    @Query("UPDATE song SET archived_at = :archivedAt, updated_at = :archivedAt WHERE id = :id")
    suspend fun archive(id: String, archivedAt: Long)

    @Query("SELECT * FROM song WHERE archived_at IS NOT NULL ORDER BY title")
    fun observeArchived(): Flow<List<SongEntity>>

    @Query("UPDATE song SET archived_at = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun unarchive(id: String, updatedAt: Long)

    @Query("UPDATE song SET favorite = :favorite, updated_at = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean, updatedAt: Long)
}
