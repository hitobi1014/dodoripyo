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
