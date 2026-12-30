package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.SongFolderEntity
import com.dodoripyo.app.core.database.entity.SongFolderItemEntity
import kotlinx.coroutines.flow.Flow

/** 곡 폴더와 담긴 곡. 폴더는 삭제하지 않고 archived_at으로 보관한다. */
@Dao
interface SongFolderDao {
    @Insert
    suspend fun insert(folder: SongFolderEntity)

    @Update
    suspend fun update(folder: SongFolderEntity)

    /** 보관한 폴더까지 만든 순서로. */
    @Query("SELECT * FROM song_folder ORDER BY sort_order")
    fun observeAll(): Flow<List<SongFolderEntity>>

    @Query("SELECT * FROM song_folder WHERE id = :id")
    suspend fun getById(id: String): SongFolderEntity?

    @Query("SELECT id FROM song_folder WHERE archived_at IS NULL")
    suspend fun getActiveIds(): List<String>

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM song_folder")
    suspend fun maxSortOrder(): Int

    @Insert
    suspend fun insertItems(items: List<SongFolderItemEntity>)

    @Update
    suspend fun updateItems(items: List<SongFolderItemEntity>)

    @Query("SELECT * FROM song_folder_item ORDER BY folder_id, sort_order")
    fun observeAllItems(): Flow<List<SongFolderItemEntity>>

    @Query("SELECT * FROM song_folder_item WHERE folder_id = :folderId ORDER BY sort_order")
    suspend fun getItems(folderId: String): List<SongFolderItemEntity>

    @Query("SELECT folder_id FROM song_folder_item WHERE song_id = :songId")
    suspend fun getFolderIds(songId: String): List<String>

    /** 폴더에서만 뺀다. 곡은 남는다. */
    @Query("DELETE FROM song_folder_item WHERE folder_id = :folderId AND song_id = :songId")
    suspend fun deleteItem(folderId: String, songId: String)
}
