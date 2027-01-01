package com.dodoripyo.app.core.database

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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

    @Test
    fun migrate4To5KeepsSongAndAddsRhythmColumns() {
        helper.createDatabase(NAME, 4).use {
            it.execSQL(
                "INSERT INTO song (id, title, bpm, beats_per_bar, beat_unit, bpm_basis, subdivision, " +
                    "accent_first, sound, updated_at) VALUES ('s', '곡', 90, 3, 4, 'BEAT', 3, 0, 'WOOD', 5)"
            )
        }

        helper.runMigrationsAndValidate(NAME, 5, true, MIGRATION_4_5).use { db ->
            db.query("SELECT subdivision, accent_first, rhythm, accents FROM song").use {
                assertTrue(it.moveToFirst())
                assertEquals(3, it.getInt(0))
                assertEquals(0, it.getInt(1))
                assertTrue(it.isNull(2))
                assertTrue(it.isNull(3))
            }
        }
    }

    @Test
    fun migrate5To6AddsTimerRemaining() {
        helper.createDatabase(NAME, 5).close()

        helper.runMigrationsAndValidate(NAME, 6, true, MIGRATION_5_6).close()
    }

    @Test
    fun migrate6To7KeepsItemsAndAddsBooks() {
        helper.createDatabase(NAME, 6).use {
            it.execSQL(
                "INSERT INTO item_category (id, name, sort_order, kind, updated_at) " +
                    "VALUES ('c', '기본기', 0, 'CUSTOM', 5)"
            )
            it.execSQL(
                "INSERT INTO practice_item (id, category_id, name, type, default_targets, rest_seconds, " +
                    "xp_per_rep, updated_at) VALUES ('i', 'c', '롱톤', 'REPS', '[1]', 60, 1, 5)"
            )
        }

        helper.runMigrationsAndValidate(NAME, 7, true, MIGRATION_6_7).use { db ->
            db.query("SELECT name, book_id FROM practice_item").use {
                assertTrue(it.moveToFirst())
                assertEquals("롱톤", it.getString(0))
                assertTrue(it.isNull(1))
            }
        }
    }

    @Test
    fun migrate7To8KeepsSongsWithoutFavorite() {
        helper.createDatabase(NAME, 7).use {
            it.execSQL(
                "INSERT INTO song (id, title, bpm, beats_per_bar, beat_unit, bpm_basis, subdivision, " +
                    "accent_first, sound, updated_at) VALUES ('s', '곡', 90, 3, 4, 'BEAT', 1, 1, 'WOOD', 5)"
            )
        }

        helper.runMigrationsAndValidate(NAME, 8, true, MIGRATION_7_8).use { db ->
            db.query("SELECT title, favorite FROM song").use {
                assertTrue(it.moveToFirst())
                assertEquals("곡", it.getString(0))
                assertEquals(0, it.getInt(1))
            }
        }
    }

    @Test
    fun migrate8To9KeepsSongsAndAddsFolders() {
        helper.createDatabase(NAME, 8).use {
            it.execSQL(
                "INSERT INTO song (id, title, bpm, beats_per_bar, beat_unit, bpm_basis, subdivision, " +
                    "accent_first, sound, updated_at, favorite) " +
                    "VALUES ('s', '곡', 90, 3, 4, 'BEAT', 1, 1, 'WOOD', 5, 1)"
            )
        }

        helper.runMigrationsAndValidate(NAME, 9, true, MIGRATION_8_9).use { db ->
            db.query("SELECT title, favorite FROM song").use {
                assertTrue(it.moveToFirst())
                assertEquals("곡", it.getString(0))
                assertEquals(1, it.getInt(1))
            }
            db.query("SELECT COUNT(*) FROM song_folder").use {
                assertTrue(it.moveToFirst())
                assertEquals(0, it.getInt(0))
            }
        }
    }

    @Test
    fun migrate9To10KeepsSongsWithoutSections() {
        helper.createDatabase(NAME, 9).use {
            it.execSQL(
                "INSERT INTO song (id, title, bpm, beats_per_bar, beat_unit, bpm_basis, subdivision, " +
                    "accent_first, sound, updated_at, favorite) " +
                    "VALUES ('s', '곡', 90, 3, 4, 'BEAT', 1, 1, 'WOOD', 5, 1)"
            )
        }

        helper.runMigrationsAndValidate(NAME, 10, true, MIGRATION_9_10).use { db ->
            db.query("SELECT title, sections FROM song").use {
                assertTrue(it.moveToFirst())
                assertEquals("곡", it.getString(0))
                assertTrue(it.isNull(1))
            }
        }
    }

    /** 교재와 기록은 섹션 없이 그대로 남고, 같은 번호를 섹션마다 둘 수 있다. */
    @Test
    fun migrate10To11KeepsBooksWithoutSections() {
        helper.createDatabase(NAME, 10).use {
            it.execSQL("INSERT INTO book (id, title, updated_at) VALUES ('b', '아르방', 5)")
            it.execSQL("INSERT INTO book_chapter (id, book_id, number, updated_at) VALUES ('c', 'b', 1, 5)")
            it.execSQL(
                "INSERT INTO item_category (id, name, sort_order, kind, updated_at) VALUES ('k', '교재', 0, 'BOOK', 5)"
            )
            it.execSQL(
                "INSERT INTO practice_item (id, category_id, name, type, default_targets, rest_seconds, " +
                    "xp_per_rep, updated_at, book_id) VALUES ('i', 'k', '아르방', 'REPS', '[1]', 60, 1, 5, 'b')"
            )
        }

        helper.runMigrationsAndValidate(NAME, 11, true, MIGRATION_10_11).use { db ->
            db.query("SELECT book_id, section_id FROM practice_item").use {
                assertTrue(it.moveToFirst())
                assertEquals("b", it.getString(0))
                assertTrue(it.isNull(1))
            }
            db.execSQL(
                "INSERT INTO book_section (id, book_id, name, sort_order, updated_at) VALUES ('s', 'b', '롱톤', 0, 5)"
            )
            db.execSQL(
                "INSERT INTO book_chapter (id, book_id, number, updated_at, section_id) VALUES ('c2', 'b', 1, 5, 's')"
            )
        }
    }

    /** 연습마다 쓴 메모는 항목의 이력으로 옮긴다. */
    @Test
    fun migrate11To12MovesMemosToNotes() {
        helper.createDatabase(NAME, 11).use {
            it.execSQL("INSERT INTO instrument (id, name, color, updated_at) VALUES ('i', '플루트', 1, 5)")
            it.execSQL(
                "INSERT INTO item_category (id, name, sort_order, kind, updated_at) VALUES ('k', '기본기', 0, 'CUSTOM', 5)"
            )
            it.execSQL(
                "INSERT INTO practice_item (id, category_id, name, type, default_targets, rest_seconds, " +
                    "xp_per_rep, updated_at) VALUES ('p', 'k', '롱톤', 'REPS', '[1]', 60, 1, 5)"
            )
            it.execSQL(
                "INSERT INTO practice_session (id, instrument_id, started_at, active_seconds, status, source, " +
                    "routine_completed, updated_at) VALUES ('s', 'i', 1, 0, 'DONE', 'LIVE', 0, 5)"
            )
            listOf("'손목 힘 빼기'", "' '", "NULL").forEachIndexed { index, memo ->
                it.execSQL(
                    "INSERT INTO session_item (id, session_id, item_id, sort_order, active_seconds, " +
                        "rest_seconds, memo, updated_at) VALUES ('row$index', 's', 'p', $index, 0, 60, $memo, 7)"
                )
            }
        }

        helper.runMigrationsAndValidate(NAME, 12, true, MIGRATION_11_12).use { db ->
            db.query("SELECT item_id, session_item_id, body, created_at, pinned_at FROM item_note").use {
                assertEquals(1, it.count)
                assertTrue(it.moveToFirst())
                assertEquals(listOf("p", "row0", "손목 힘 빼기"), List(3) { column -> it.getString(column) })
                assertEquals(7L, it.getLong(3))
                assertTrue(it.isNull(4))
            }
            db.query("SELECT COUNT(*) FROM session_item WHERE memo IS NOT NULL").use {
                assertTrue(it.moveToFirst())
                assertEquals(0, it.getInt(0))
            }
        }
    }

    /** 있던 악기의 조는 비어 있다. */
    @Test
    fun migrate12To13AddsInstrumentKey() {
        helper.createDatabase(NAME, 12).use {
            it.execSQL("INSERT INTO instrument (id, name, color, updated_at) VALUES ('i', '트럼펫', 1, 5)")
        }

        helper.runMigrationsAndValidate(NAME, 13, true, MIGRATION_12_13).use { db ->
            db.query("SELECT name, instrument_key FROM instrument").use {
                assertTrue(it.moveToFirst())
                assertEquals("트럼펫", it.getString(0))
                assertTrue(it.isNull(1))
            }
        }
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
