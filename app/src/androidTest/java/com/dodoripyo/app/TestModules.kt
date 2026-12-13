package com.dodoripyo.app

import android.content.Context
import androidx.room.Room
import com.dodoripyo.app.core.common.ClockModule
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.DatabaseModule
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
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
