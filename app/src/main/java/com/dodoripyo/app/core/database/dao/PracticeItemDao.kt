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

    /** 이름순. 섹션으로 나눈 교재의 항목은 교재 제목 자리에 섹션 순서로 모인다. */
    @Query(
        "SELECT practice_item.* FROM practice_item LEFT JOIN book ON book.id = practice_item.book_id " +
            "LEFT JOIN book_section ON book_section.id = practice_item.section_id " +
            "WHERE practice_item.archived_at IS NULL " +
            "ORDER BY COALESCE(book.title, practice_item.name), book_section.sort_order, practice_item.name"
    )
    fun observeActive(): Flow<List<PracticeItemEntity>>

    @Query("SELECT * FROM practice_item WHERE category_id = :categoryId AND archived_at IS NULL ORDER BY name")
    fun observeByCategory(categoryId: String): Flow<List<PracticeItemEntity>>

    @Query("SELECT * FROM practice_item WHERE id = :id")
    fun observeById(id: String): Flow<PracticeItemEntity?>

    @Query("UPDATE practice_item SET archived_at = :archivedAt, updated_at = :archivedAt WHERE id = :id")
    suspend fun archive(id: String, archivedAt: Long)

    @Query("SELECT * FROM practice_item WHERE song_id = :songId")
    fun observeBySongId(songId: String): Flow<PracticeItemEntity?>

    /** 섹션으로 나누지 않은 교재의 항목. */
    @Query("SELECT * FROM practice_item WHERE book_id = :bookId AND section_id IS NULL")
    fun observeByBookId(bookId: String): Flow<PracticeItemEntity?>

    /** 교재에서 생긴 모든 항목. 보관한 것까지. */
    @Query("SELECT * FROM practice_item WHERE book_id = :bookId")
    suspend fun getByBook(bookId: String): List<PracticeItemEntity>

    @Query("UPDATE practice_item SET archived_at = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun unarchive(id: String, updatedAt: Long)

    /** 아직 보관하지 않은 항목만 보관한다. */
    @Query(
        "UPDATE practice_item SET archived_at = :archivedAt, updated_at = :archivedAt " +
            "WHERE category_id = :categoryId AND archived_at IS NULL"
    )
    suspend fun archiveByCategory(categoryId: String, archivedAt: Long)

    /** [archivedAt] 시각에 함께 보관된 항목만 되살린다. */
    @Query(
        "UPDATE practice_item SET archived_at = NULL, updated_at = :updatedAt " +
            "WHERE category_id = :categoryId AND archived_at = :archivedAt"
    )
    suspend fun unarchiveByCategory(categoryId: String, archivedAt: Long, updatedAt: Long)

    /** 보관한 항목까지. 루틴·기록이 참조하는 항목을 읽을 때 쓴다. */
    @Query("SELECT * FROM practice_item")
    fun observeAll(): Flow<List<PracticeItemEntity>>
}
