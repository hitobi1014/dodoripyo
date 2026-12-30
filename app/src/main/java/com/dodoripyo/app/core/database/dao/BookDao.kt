package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.BookChapterEntity
import com.dodoripyo.app.core.database.entity.BookEntity
import kotlinx.coroutines.flow.Flow

/** 교재와 챕터. 사용자 데이터는 삭제하지 않고 archived_at으로 보관한다. */
@Dao
interface BookDao {
    @Insert
    suspend fun insert(book: BookEntity)

    @Update
    suspend fun update(book: BookEntity)

    @Query("SELECT * FROM book WHERE archived_at IS NULL ORDER BY title")
    fun observeActive(): Flow<List<BookEntity>>

    @Query("SELECT * FROM book WHERE archived_at IS NOT NULL ORDER BY title")
    fun observeArchived(): Flow<List<BookEntity>>

    @Query("SELECT * FROM book WHERE id = :id")
    fun observeById(id: String): Flow<BookEntity?>

    @Insert
    suspend fun insertChapters(chapters: List<BookChapterEntity>)

    @Update
    suspend fun updateChapters(chapters: List<BookChapterEntity>)

    /** 보관한 챕터까지. 지난 기록의 챕터 이름을 읽을 때도 쓴다. */
    @Query("SELECT * FROM book_chapter ORDER BY book_id, number")
    fun observeAllChapters(): Flow<List<BookChapterEntity>>

    /** 보관한 챕터까지. */
    @Query("SELECT * FROM book_chapter WHERE book_id = :bookId ORDER BY number")
    suspend fun getChapters(bookId: String): List<BookChapterEntity>

    @Query("SELECT * FROM book_chapter WHERE id = :id")
    suspend fun getChapter(id: String): BookChapterEntity?

    /** 아직 완료하지 않은 첫 챕터. 모두 끝냈거나 챕터가 없으면 null. */
    @Query(
        "SELECT id FROM book_chapter WHERE book_id = :bookId AND archived_at IS NULL AND done_at IS NULL " +
            "ORDER BY number LIMIT 1"
    )
    suspend fun findCurrentChapterId(bookId: String): String?
}
