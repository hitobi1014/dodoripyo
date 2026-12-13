package com.dodoripyo.app.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** 카테고리도 삭제 대신 보관할 수 있게 archived_at을 더한다. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE item_category ADD COLUMN archived_at INTEGER")
    }
}
