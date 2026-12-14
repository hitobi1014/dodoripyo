package com.dodoripyo.app.core.database

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dodoripyo.app.core.database.migration.MIGRATION_1_2
import com.dodoripyo.app.core.database.migration.MIGRATION_2_3
import com.dodoripyo.app.core.database.migration.MIGRATION_3_4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    fun migrate1To2KeepsCategories() {
        helper.createDatabase(NAME, 1).use {
            it.execSQL(
                "INSERT INTO item_category (id, name, sort_order, kind, updated_at) " +
                    "VALUES ('c', '기본기', 1, 'CUSTOM', 5)"
            )
        }

        helper.runMigrationsAndValidate(NAME, 2, true, MIGRATION_1_2).use { db ->
            db.query("SELECT name, archived_at FROM item_category").use {
                assertTrue(it.moveToFirst())
                assertEquals("기본기", it.getString(0))
                assertTrue(it.isNull(1))
            }
        }
    }

    @Test
    fun migrate2To3AddsSessionColumns() {
        helper.createDatabase(NAME, 2).close()

        helper.runMigrationsAndValidate(NAME, 3, true, MIGRATION_2_3).close()
    }

    @Test
    fun migrate3To4AddsSetTimerColumns() {
        helper.createDatabase(NAME, 3).close()

        helper.runMigrationsAndValidate(NAME, 4, true, MIGRATION_3_4).close()
    }

    /** 자동 백업으로 옛 버전 DB가 복원돼도 앱과 같은 방식으로 열리고 기록이 남는다. */
    @Test
    fun oldestDatabaseOpensWithAllMigrations() {
        helper.createDatabase(NAME, 1).use {
            it.execSQL(
                "INSERT INTO instrument (id, name, color, archived_at, updated_at) " +
                    "VALUES ('i', '플루트', 1, NULL, 5)"
            )
        }

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.databaseBuilder(context, AppDatabase::class.java, NAME)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .build()
        try {
            db.query("SELECT name FROM instrument", null).use {
                assertTrue(it.moveToFirst())
                assertEquals("플루트", it.getString(0))
            }
        } finally {
            db.close()
            context.deleteDatabase(NAME)
        }
    }

    private companion object {
        const val NAME = "migration-test"
    }
}
