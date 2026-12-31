package com.dodoripyo.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.dodoripyo.app.core.database.dao.AchievementDao
import com.dodoripyo.app.core.database.dao.ActiveSessionStateDao
import com.dodoripyo.app.core.database.dao.BackupDao
import com.dodoripyo.app.core.database.dao.BookDao
import com.dodoripyo.app.core.database.dao.InstrumentDao
import com.dodoripyo.app.core.database.dao.ItemCategoryDao
import com.dodoripyo.app.core.database.dao.ItemNoteDao
import com.dodoripyo.app.core.database.dao.PracticeItemDao
import com.dodoripyo.app.core.database.dao.PracticeSessionDao
import com.dodoripyo.app.core.database.dao.RoutineDao
import com.dodoripyo.app.core.database.dao.RoutineItemDao
import com.dodoripyo.app.core.database.dao.SessionItemDao
import com.dodoripyo.app.core.database.dao.SetLogDao
import com.dodoripyo.app.core.database.dao.SongDao
import com.dodoripyo.app.core.database.dao.SongFolderDao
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

@Database(
    entities = [
        InstrumentEntity::class,
        SongEntity::class,
        SongFolderEntity::class,
        SongFolderItemEntity::class,
        BookEntity::class,
        BookSectionEntity::class,
        BookChapterEntity::class,
        ItemCategoryEntity::class,
        PracticeItemEntity::class,
        RoutineEntity::class,
        RoutineItemEntity::class,
        PracticeSessionEntity::class,
        SessionItemEntity::class,
        SetLogEntity::class,
        ItemNoteEntity::class,
        AchievementEntity::class,
        ActiveSessionStateEntity::class
    ],
    version = AppDatabase.VERSION,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun backupDao(): BackupDao

    abstract fun instrumentDao(): InstrumentDao

    abstract fun songDao(): SongDao

    abstract fun songFolderDao(): SongFolderDao

    abstract fun bookDao(): BookDao

    abstract fun itemCategoryDao(): ItemCategoryDao

    abstract fun practiceItemDao(): PracticeItemDao

    abstract fun routineDao(): RoutineDao

    abstract fun routineItemDao(): RoutineItemDao

    abstract fun practiceSessionDao(): PracticeSessionDao

    abstract fun sessionItemDao(): SessionItemDao

    abstract fun setLogDao(): SetLogDao

    abstract fun itemNoteDao(): ItemNoteDao

    abstract fun achievementDao(): AchievementDao

    abstract fun activeSessionStateDao(): ActiveSessionStateDao

    companion object {
        const val VERSION = 12
    }
}
