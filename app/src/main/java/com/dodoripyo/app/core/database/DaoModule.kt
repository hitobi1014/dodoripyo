package com.dodoripyo.app.core.database

import com.dodoripyo.app.core.database.dao.AchievementDao
import com.dodoripyo.app.core.database.dao.ActiveSessionStateDao
import com.dodoripyo.app.core.database.dao.BookDao
import com.dodoripyo.app.core.database.dao.InstrumentDao
import com.dodoripyo.app.core.database.dao.ItemCategoryDao
import com.dodoripyo.app.core.database.dao.PracticeItemDao
import com.dodoripyo.app.core.database.dao.PracticeSessionDao
import com.dodoripyo.app.core.database.dao.RoutineDao
import com.dodoripyo.app.core.database.dao.RoutineItemDao
import com.dodoripyo.app.core.database.dao.SessionItemDao
import com.dodoripyo.app.core.database.dao.SetLogDao
import com.dodoripyo.app.core.database.dao.SongDao
import com.dodoripyo.app.core.database.dao.SongFolderDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object DaoModule {
    @Provides
    fun provideInstrumentDao(database: AppDatabase): InstrumentDao = database.instrumentDao()

    @Provides
    fun provideSongDao(database: AppDatabase): SongDao = database.songDao()

    @Provides
    fun provideSongFolderDao(database: AppDatabase): SongFolderDao = database.songFolderDao()

    @Provides
    fun provideBookDao(database: AppDatabase): BookDao = database.bookDao()

    @Provides
    fun provideItemCategoryDao(database: AppDatabase): ItemCategoryDao = database.itemCategoryDao()

    @Provides
    fun providePracticeItemDao(database: AppDatabase): PracticeItemDao = database.practiceItemDao()

    @Provides
    fun provideRoutineDao(database: AppDatabase): RoutineDao = database.routineDao()

    @Provides
    fun provideRoutineItemDao(database: AppDatabase): RoutineItemDao = database.routineItemDao()

    @Provides
    fun providePracticeSessionDao(database: AppDatabase): PracticeSessionDao = database.practiceSessionDao()

    @Provides
    fun provideSessionItemDao(database: AppDatabase): SessionItemDao = database.sessionItemDao()

    @Provides
    fun provideSetLogDao(database: AppDatabase): SetLogDao = database.setLogDao()

    @Provides
    fun provideAchievementDao(database: AppDatabase): AchievementDao = database.achievementDao()

    @Provides
    fun provideActiveSessionStateDao(database: AppDatabase): ActiveSessionStateDao = database.activeSessionStateDao()
}
