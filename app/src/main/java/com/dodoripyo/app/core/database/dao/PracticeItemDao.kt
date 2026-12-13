package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.PracticeItemEntity
import kotlinx.coroutines.flow.Flow

/** 사용자 데이터는 삭제하지 않고 archived_at으로 보관한다. */
@Dao
interface PracticeItemDao {
    @Insert
    suspend fun insert(practiceItem: PracticeItemEntity)

    @Update
    suspend fun update(practiceItem: PracticeItemEntity)

    @Query("SELECT * FROM practice_item WHERE archived_at IS NULL ORDER BY name")
    fun observeActive(): Flow<List<PracticeItemEntity>>

    @Query("SELECT * FROM practice_item WHERE category_id = :categoryId AND archived_at IS NULL ORDER BY name")
    fun observeByCategory(categoryId: String): Flow<List<PracticeItemEntity>>

    @Query("SELECT * FROM practice_item WHERE id = :id")
    fun observeById(id: String): Flow<PracticeItemEntity?>

    @Query("UPDATE practice_item SET archived_at = :archivedAt, updated_at = :archivedAt WHERE id = :id")
    suspend fun archive(id: String, archivedAt: Long)

    @Query("SELECT * FROM practice_item WHERE song_id = :songId")
    fun observeBySongId(songId: String): Flow<PracticeItemEntity?>

    @Query("UPDATE practice_item SET archived_at = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun unarchive(id: String, updatedAt: Long)
}
