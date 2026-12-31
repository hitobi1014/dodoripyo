package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.BookChapterEntity
import com.dodoripyo.app.core.database.entity.BookEntity
import com.dodoripyo.app.core.database.entity.BookSectionEntity
import kotlinx.coroutines.flow.Flow

/** 교재, 섹션, 챕터. 사용자 데이터는 삭제하지 않고 archived_at으로 보관한다. */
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
    @Query("SELECT * FROM book_chapter ORDER BY book_id, section_id, number")
    fun observeAllChapters(): Flow<List<BookChapterEntity>>

    /** 보관한 챕터까지. */
    @Query("SELECT * FROM book_chapter WHERE book_id = :bookId ORDER BY number")
    suspend fun getChapters(bookId: String): List<BookChapterEntity>

    @Query("SELECT * FROM book_chapter WHERE id = :id")
    suspend fun getChapter(id: String): BookChapterEntity?

    /** 섹션의 보관하지 않은 챕터. [sectionId]가 null이면 섹션으로 나누지 않은 교재의 챕터다. */
    @Query(
        "SELECT * FROM book_chapter WHERE book_id = :bookId AND section_id IS :sectionId AND archived_at IS NULL " +
            "ORDER BY number"
    )
    suspend fun getActiveChapters(bookId: String, sectionId: String?): List<BookChapterEntity>

    @Insert
    suspend fun insertSection(section: BookSectionEntity)

    @Update
    suspend fun updateSection(section: BookSectionEntity)

    /** 보관한 섹션까지. */
    @Query("SELECT * FROM book_section ORDER BY book_id, sort_order")
    fun observeAllSections(): Flow<List<BookSectionEntity>>

    /** 보관한 섹션까지. */
    @Query("SELECT * FROM book_section WHERE book_id = :bookId ORDER BY sort_order")
    suspend fun getSections(bookId: String): List<BookSectionEntity>
}
