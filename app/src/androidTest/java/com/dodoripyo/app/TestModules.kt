package com.dodoripyo.app

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.room.Room
import com.dodoripyo.app.core.common.ClockModule
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.DatabaseModule
import com.dodoripyo.app.core.datastore.DataStoreModule
import com.dodoripyo.app.domain.model.Guide
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID
import javax.inject.Singleton

/** 직접 넘기기 전에는 멈춰 있는 시계. */
class FakeClock(private var now: Instant = Instant.parse("2026-03-02T12:00:00Z")) : Clock() {
    fun advanceSeconds(seconds: Long) {
        now = now.plusSeconds(seconds)
    }

    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ClockModule::class])
object FakeClockModule {
    @Provides
    @Singleton
    fun provideFakeClock(): FakeClock = FakeClock()

    @Provides
    fun provideClock(clock: FakeClock): Clock = clock
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object InMemoryDatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
}

/**
 * 테스트마다 따로 쓰는 설정 파일. 같은 프로세스에서 테스트를 여러 개 돌려도 DataStore가 겹치지 않는다.
 * 첫 사용 안내가 화면을 덮지 않게 이미 본 것으로 채운다. 안내를 보는 테스트는 resetGuides()를 부른다.
 */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DataStoreModule::class])
object TestDataStoreModule {
    @Provides
    @Singleton
    fun providePreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(migrations = listOf(GuidesSeen)) {
            context.cacheDir.resolve("test-settings-${UUID.randomUUID()}.preferences_pb")
        }
}

private object GuidesSeen : DataMigration<Preferences> {
    private val key = stringSetPreferencesKey("seen_guides")

    override suspend fun shouldMigrate(currentData: Preferences) = key !in currentData

    override suspend fun migrate(currentData: Preferences): Preferences =
        currentData.toMutablePreferences().apply { this[key] = Guide.entries.map { it.name }.toSet() }

    override suspend fun cleanUp() = Unit
}
