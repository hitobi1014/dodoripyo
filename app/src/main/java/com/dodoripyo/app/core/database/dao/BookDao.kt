package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.dodoripyo.app.core.database.entity.BookChapterEntity
import com.dodoripyo.app.core.database.entity.BookEntity
import com.dodoripyo.app.core.database.entity.BookSectionEntity
import com.dodoripyo.app.core.database.entity.SessionStatus
import kotlinx.coroutines.flow.Flow

/** 교재, 섹션, 챕터. 빼거나 줄인 것은 archived_at으로 보관하고, 교재는 사용자가 원할 때만 [delete]로 지운다. */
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

    /** 이 교재로 연습한, [status] 상태인 세션의 수. */
    @Query(
        "SELECT COUNT(DISTINCT practice_session.id) FROM practice_session " +
            "JOIN session_item ON session_item.session_id = practice_session.id " +
            "JOIN practice_item ON practice_item.id = session_item.item_id " +
            "WHERE practice_item.book_id = :id AND practice_session.status = :status"
    )
    suspend fun countSessions(id: String, status: SessionStatus): Int

    @Query(
        "UPDATE session_item SET chapter_id = NULL, updated_at = :now " +
            "WHERE chapter_id IN (SELECT id FROM book_chapter WHERE book_id = :id)"
    )
    suspend fun clearFromSessionItems(id: String, now: Long)

    @Query(
        "UPDATE set_log SET chapter_id = NULL, updated_at = :now " +
            "WHERE chapter_id IN (SELECT id FROM book_chapter WHERE book_id = :id)"
    )
    suspend fun clearFromSets(id: String, now: Long)

    @Query("DELETE FROM routine_item WHERE item_id IN (SELECT id FROM practice_item WHERE book_id = :id)")
    suspend fun removeFromRoutines(id: String)

    /** 한 번도 연습하지 않은 항목. 메모도 함께 지워진다. */
    @Query("DELETE FROM practice_item WHERE book_id = :id AND id NOT IN (SELECT item_id FROM session_item)")
    suspend fun deleteUnusedItems(id: String)

    /** 지난 기록이 이름을 읽는 항목은 교재에서 떼어 보관한다. */
    @Query(
        "UPDATE practice_item SET book_id = NULL, section_id = NULL, " +
            "archived_at = COALESCE(archived_at, :now), updated_at = :now WHERE book_id = :id"
    )
    suspend fun detachItems(id: String, now: Long)

    @Query("DELETE FROM book_chapter WHERE book_id = :id")
    suspend fun deleteChapters(id: String)

    @Query("DELETE FROM book_section WHERE book_id = :id")
    suspend fun deleteSections(id: String)

    @Query("DELETE FROM book WHERE id = :id")
    suspend fun deleteById(id: String)

    /** 교재와 섹션, 챕터를 지우고 루틴에서도 뺀다. 연습 기록은 남기고 챕터 번호만 비운다. */
    @Transaction
    suspend fun delete(id: String, now: Long) {
        clearFromSessionItems(id, now)
        clearFromSets(id, now)
        removeFromRoutines(id)
        deleteUnusedItems(id)
        detachItems(id, now)
        deleteChapters(id)
        deleteSections(id)
        deleteById(id)
    }
}
