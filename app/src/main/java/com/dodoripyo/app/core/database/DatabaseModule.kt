package com.dodoripyo.app.core.database

import android.content.Context
import androidx.room.Room
import com.dodoripyo.app.core.database.dao.AchievementDao
import com.dodoripyo.app.core.database.dao.ActiveSessionStateDao
import com.dodoripyo.app.core.database.dao.InstrumentDao
import com.dodoripyo.app.core.database.dao.ItemCategoryDao
import com.dodoripyo.app.core.database.dao.PracticeItemDao
import com.dodoripyo.app.core.database.dao.PracticeSessionDao
import com.dodoripyo.app.core.database.dao.RoutineDao
import com.dodoripyo.app.core.database.dao.RoutineItemDao
import com.dodoripyo.app.core.database.dao.SessionItemDao
import com.dodoripyo.app.core.database.dao.SetLogDao
import com.dodoripyo.app.core.database.dao.SongDao
import com.dodoripyo.app.core.database.migration.MIGRATION_1_2
import com.dodoripyo.app.core.database.migration.MIGRATION_2_3
import com.dodoripyo.app.core.database.migration.MIGRATION_3_4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    private const val DATABASE_NAME = "dodoripyo.db"

    // 스키마를 바꾸면 Migration을 addMigrations로 등록한다. 파괴적 마이그레이션은 쓰지 않는다.
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, DATABASE_NAME)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build()

    @Provides
    fun provideInstrumentDao(database: AppDatabase): InstrumentDao = database.instrumentDao()

    @Provides
    fun provideSongDao(database: AppDatabase): SongDao = database.songDao()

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
