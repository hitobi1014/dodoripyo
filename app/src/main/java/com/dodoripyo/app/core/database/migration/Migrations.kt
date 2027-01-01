package com.dodoripyo.app.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** 카테고리도 삭제 대신 보관할 수 있게 archived_at을 더한다. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE item_category ADD COLUMN archived_at INTEGER")
    }
}

/** 진행 중 세션의 일시정지 누적과 현재 항목 시작 시각, 세션에 복사한 휴식 시간을 더한다. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE session_item ADD COLUMN rest_seconds INTEGER NOT NULL DEFAULT 60")
        db.execSQL("ALTER TABLE active_session_state ADD COLUMN paused_total_ms INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE active_session_state ADD COLUMN item_started_at INTEGER NOT NULL DEFAULT 0")
    }
}

/** 시간형 세트 타이머가 앱을 다시 켜도 이어지게 한다. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE active_session_state ADD COLUMN set_timer_set_id TEXT")
        db.execSQL("ALTER TABLE active_session_state ADD COLUMN set_timer_ends_at INTEGER")
    }
}

/** 리듬 패턴과 박별 강세, 항목의 박 단위를 더한다. 비어 있는 값은 예전 열로 해석한다. */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE song ADD COLUMN rhythm TEXT")
        db.execSQL("ALTER TABLE song ADD COLUMN accents TEXT")
        db.execSQL("ALTER TABLE practice_item ADD COLUMN last_beat_unit INTEGER")
        db.execSQL("ALTER TABLE practice_item ADD COLUMN last_rhythm TEXT")
        db.execSQL("ALTER TABLE practice_item ADD COLUMN last_accents TEXT")
        db.execSQL("ALTER TABLE session_item ADD COLUMN metro_beat_unit INTEGER")
        db.execSQL("ALTER TABLE session_item ADD COLUMN metro_rhythm TEXT")
        db.execSQL("ALTER TABLE session_item ADD COLUMN metro_accents TEXT")
    }
}

/** 다른 항목에 다녀와도 세트 타이머를 이어서 할 수 있게 남은 시간을 더한다. */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE set_log ADD COLUMN timer_remaining_ms INTEGER")
    }
}

/** 교재와 챕터, 연습 항목의 교재, 세션에서 연습한 챕터를 더한다. */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `book` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `author` TEXT, " +
                "`memo` TEXT, `instrument_id` TEXT, `archived_at` INTEGER, `updated_at` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), FOREIGN KEY(`instrument_id`) REFERENCES `instrument`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE NO ACTION )"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_instrument_id` ON `book` (`instrument_id`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `book_chapter` (`id` TEXT NOT NULL, `book_id` TEXT NOT NULL, " +
                "`number` INTEGER NOT NULL, `name` TEXT, `done_at` INTEGER, `archived_at` INTEGER, " +
                "`updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`book_id`) " +
                "REFERENCES `book`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_book_chapter_book_id_number` " +
                "ON `book_chapter` (`book_id`, `number`)"
        )
        db.execSQL("ALTER TABLE practice_item ADD COLUMN book_id TEXT REFERENCES book(id)")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_practice_item_book_id` ON `practice_item` (`book_id`)"
        )
        db.execSQL("ALTER TABLE session_item ADD COLUMN chapter_id TEXT REFERENCES book_chapter(id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_session_item_chapter_id` ON `session_item` (`chapter_id`)")
    }
}

/** 곡 즐겨찾기를 더한다. */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE song ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0")
    }
}

/** 곡 폴더와 폴더에 담긴 곡을 더한다. */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `song_folder` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `memo` TEXT, " +
                "`sort_order` INTEGER NOT NULL, `archived_at` INTEGER, `updated_at` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `song_folder_item` (`id` TEXT NOT NULL, `folder_id` TEXT NOT NULL, " +
                "`song_id` TEXT NOT NULL, `sort_order` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), FOREIGN KEY(`folder_id`) REFERENCES `song_folder`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`song_id`) REFERENCES `song`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE NO ACTION )"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_song_folder_item_folder_id_song_id` " +
                "ON `song_folder_item` (`folder_id`, `song_id`)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_folder_item_song_id` ON `song_folder_item` (`song_id`)")
    }
}

/** 곡의 구간별 템포를 더한다. */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE song ADD COLUMN sections TEXT")
    }
}

/** 교재 섹션과, 섹션마다의 연습 항목, 세트마다의 챕터를 더한다. 섹션이 없는 교재는 그대로다. */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `book_section` (`id` TEXT NOT NULL, `book_id` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, `sort_order` INTEGER NOT NULL, `archived_at` INTEGER, " +
                "`updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`book_id`) REFERENCES `book`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_section_book_id` ON `book_section` (`book_id`)")

        db.execSQL("ALTER TABLE book_chapter ADD COLUMN section_id TEXT REFERENCES book_section(id)")
        db.execSQL("DROP INDEX IF EXISTS `index_book_chapter_book_id_number`")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_book_chapter_book_id_section_id_number` " +
                "ON `book_chapter` (`book_id`, `section_id`, `number`)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_book_chapter_section_id` ON `book_chapter` (`section_id`)")

        db.execSQL("ALTER TABLE practice_item ADD COLUMN section_id TEXT REFERENCES book_section(id)")
        db.execSQL("DROP INDEX IF EXISTS `index_practice_item_book_id`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_practice_item_book_id` ON `practice_item` (`book_id`)")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_practice_item_section_id` ON `practice_item` (`section_id`)"
        )

        db.execSQL("ALTER TABLE set_log ADD COLUMN chapter_id TEXT REFERENCES book_chapter(id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_set_log_chapter_id` ON `set_log` (`chapter_id`)")
    }
}

/** 항목 메모를 이력으로 쌓는다. 지금까지 연습마다 하나씩 쓴 메모는 그 연습 때 쓴 이력이 된다. */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `item_note` (`id` TEXT NOT NULL, `item_id` TEXT NOT NULL, " +
                "`session_item_id` TEXT, `body` TEXT NOT NULL, `created_at` INTEGER NOT NULL, " +
                "`pinned_at` INTEGER, `updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`item_id`) REFERENCES `practice_item`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`session_item_id`) REFERENCES `session_item`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE SET NULL )"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_item_note_item_id` ON `item_note` (`item_id`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_item_note_session_item_id` ON `item_note` (`session_item_id`)")
        // 연습 칸 하나에 메모가 하나뿐이었으므로 칸의 id를 그대로 쓴다.
        db.execSQL(
            "INSERT INTO item_note (id, item_id, session_item_id, body, created_at, updated_at) " +
                "SELECT id, item_id, id, memo, updated_at, updated_at FROM session_item " +
                "WHERE memo IS NOT NULL AND TRIM(memo) != ''"
        )
        db.execSQL("UPDATE session_item SET memo = NULL WHERE memo IS NOT NULL")
    }
}

/** 악기에 조를 더한다. 있던 악기는 비워 두고 이름에 맞는 조로 보여 준다. */
val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE instrument ADD COLUMN instrument_key TEXT")
    }
}
