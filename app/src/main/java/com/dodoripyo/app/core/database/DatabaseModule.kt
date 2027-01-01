package com.dodoripyo.app.core.database

import android.content.Context
import androidx.room.Room
import com.dodoripyo.app.core.database.migration.MIGRATION_10_11
import com.dodoripyo.app.core.database.migration.MIGRATION_11_12
import com.dodoripyo.app.core.database.migration.MIGRATION_12_13
import com.dodoripyo.app.core.database.migration.MIGRATION_1_2
import com.dodoripyo.app.core.database.migration.MIGRATION_2_3
import com.dodoripyo.app.core.database.migration.MIGRATION_3_4
import com.dodoripyo.app.core.database.migration.MIGRATION_4_5
import com.dodoripyo.app.core.database.migration.MIGRATION_5_6
import com.dodoripyo.app.core.database.migration.MIGRATION_6_7
import com.dodoripyo.app.core.database.migration.MIGRATION_7_8
import com.dodoripyo.app.core.database.migration.MIGRATION_8_9
import com.dodoripyo.app.core.database.migration.MIGRATION_9_10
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
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13
            )
            .build()
}
