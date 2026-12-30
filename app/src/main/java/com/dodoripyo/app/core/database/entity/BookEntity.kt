package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** 교재. 제목만 필수다. 달성률은 저장하지 않고 챕터에서 계산한다. */
@Entity(
    tableName = "book",
    foreignKeys = [
        ForeignKey(
            entity = InstrumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["instrument_id"]
        )
    ],
    indices = [
        Index("instrument_id")
    ]
)
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String?,
    val memo: String?,
    @ColumnInfo(name = "instrument_id") val instrumentId: String?,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
