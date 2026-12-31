package com.dodoripyo.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.dodoripyo.app.core.database.entity.AchievementEntity
import com.dodoripyo.app.core.database.entity.ActiveSessionStateEntity
import com.dodoripyo.app.core.database.entity.BookChapterEntity
import com.dodoripyo.app.core.database.entity.BookEntity
import com.dodoripyo.app.core.database.entity.BookSectionEntity
import com.dodoripyo.app.core.database.entity.InstrumentEntity
import com.dodoripyo.app.core.database.entity.ItemCategoryEntity
import com.dodoripyo.app.core.database.entity.ItemNoteEntity
import com.dodoripyo.app.core.database.entity.PracticeItemEntity
import com.dodoripyo.app.core.database.entity.PracticeSessionEntity
import com.dodoripyo.app.core.database.entity.RoutineEntity
import com.dodoripyo.app.core.database.entity.RoutineItemEntity
import com.dodoripyo.app.core.database.entity.SessionItemEntity
import com.dodoripyo.app.core.database.entity.SetLogEntity
import com.dodoripyo.app.core.database.entity.SongEntity
import com.dodoripyo.app.core.database.entity.SongFolderEntity
import com.dodoripyo.app.core.database.entity.SongFolderItemEntity

/** 백업용으로 테이블 전체를 읽고, 가져오기 때 전체를 바꾼다. 보관한 행도 거르지 않는다. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM instrument ORDER BY id")
    suspend fun getInstruments(): List<InstrumentEntity>

    @Query("SELECT * FROM song ORDER BY id")
    suspend fun getSongs(): List<SongEntity>

    @Query("SELECT * FROM song_folder ORDER BY id")
    suspend fun getSongFolders(): List<SongFolderEntity>

    @Query("SELECT * FROM song_folder_item ORDER BY id")
    suspend fun getSongFolderItems(): List<SongFolderItemEntity>

    @Query("SELECT * FROM book ORDER BY id")
    suspend fun getBooks(): List<BookEntity>

    @Query("SELECT * FROM book_chapter ORDER BY id")
    suspend fun getBookChapters(): List<BookChapterEntity>

    @Query("SELECT * FROM item_category ORDER BY id")
    suspend fun getItemCategories(): List<ItemCategoryEntity>

    @Query("SELECT * FROM practice_item ORDER BY id")
    suspend fun getPracticeItems(): List<PracticeItemEntity>

    @Query("SELECT * FROM routine ORDER BY id")
    suspend fun getRoutines(): List<RoutineEntity>

    @Query("SELECT * FROM routine_item ORDER BY id")
    suspend fun getRoutineItems(): List<RoutineItemEntity>

    @Query("SELECT * FROM practice_session ORDER BY id")
    suspend fun getPracticeSessions(): List<PracticeSessionEntity>

    @Query("SELECT * FROM session_item ORDER BY id")
    suspend fun getSessionItems(): List<SessionItemEntity>

    @Query("SELECT * FROM set_log ORDER BY id")
    suspend fun getSetLogs(): List<SetLogEntity>

    @Query("SELECT * FROM achievement ORDER BY id")
    suspend fun getAchievements(): List<AchievementEntity>

    @Query("SELECT * FROM active_session_state ORDER BY id")
    suspend fun getActiveSessionStates(): List<ActiveSessionStateEntity>

    @Insert
    suspend fun insertInstruments(rows: List<InstrumentEntity>)

    @Query("DELETE FROM instrument")
    suspend fun deleteInstruments()

    @Insert
    suspend fun insertSongs(rows: List<SongEntity>)

    @Query("DELETE FROM song")
    suspend fun deleteSongs()

    @Insert
    suspend fun insertSongFolders(rows: List<SongFolderEntity>)

    @Query("DELETE FROM song_folder")
    suspend fun deleteSongFolders()

    @Insert
    suspend fun insertSongFolderItems(rows: List<SongFolderItemEntity>)

    @Query("DELETE FROM song_folder_item")
    suspend fun deleteSongFolderItems()

    @Insert
    suspend fun insertBooks(rows: List<BookEntity>)

    @Query("DELETE FROM book")
    suspend fun deleteBooks()

    @Insert
    suspend fun insertBookChapters(rows: List<BookChapterEntity>)

    @Query("DELETE FROM book_chapter")
    suspend fun deleteBookChapters()

    @Insert
    suspend fun insertItemCategories(rows: List<ItemCategoryEntity>)

    @Query("DELETE FROM item_category")
    suspend fun deleteItemCategories()

    @Insert
    suspend fun insertPracticeItems(rows: List<PracticeItemEntity>)

    @Query("DELETE FROM practice_item")
    suspend fun deletePracticeItems()

    @Insert
    suspend fun insertRoutines(rows: List<RoutineEntity>)

    @Query("DELETE FROM routine")
    suspend fun deleteRoutines()

    @Insert
    suspend fun insertRoutineItems(rows: List<RoutineItemEntity>)

    @Query("DELETE FROM routine_item")
    suspend fun deleteRoutineItems()

    @Insert
    suspend fun insertPracticeSessions(rows: List<PracticeSessionEntity>)

    @Query("DELETE FROM practice_session")
    suspend fun deletePracticeSessions()

    @Insert
    suspend fun insertSessionItems(rows: List<SessionItemEntity>)

    @Query("DELETE FROM session_item")
    suspend fun deleteSessionItems()

    @Insert
    suspend fun insertSetLogs(rows: List<SetLogEntity>)

    @Query("DELETE FROM set_log")
    suspend fun deleteSetLogs()

    @Insert
    suspend fun insertAchievements(rows: List<AchievementEntity>)

    @Query("DELETE FROM achievement")
    suspend fun deleteAchievements()

    @Insert
    suspend fun insertActiveSessionStates(rows: List<ActiveSessionStateEntity>)

    @Query("DELETE FROM active_session_state")
    suspend fun deleteActiveSessionStates()

    @Query("SELECT * FROM item_note ORDER BY id")
    suspend fun getItemNotes(): List<ItemNoteEntity>

    @Insert
    suspend fun insertItemNotes(rows: List<ItemNoteEntity>)

    @Query("DELETE FROM item_note")
    suspend fun deleteItemNotes()

    @Query("SELECT * FROM book_section")
    suspend fun getBookSections(): List<BookSectionEntity>

    @Insert
    suspend fun insertBookSections(rows: List<BookSectionEntity>)

    @Query("DELETE FROM book_section")
    suspend fun deleteBookSections()
}
