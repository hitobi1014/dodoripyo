package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** color는 ARGB 정수. */
@Entity(tableName = "instrument")
data class InstrumentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val color: Int,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
