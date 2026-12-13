package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "session_item",
    foreignKeys = [
        ForeignKey(
            entity = PracticeSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PracticeItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["item_id"]
        )
    ],
    indices = [
        Index("item_id"),
        Index("session_id")
    ]
)
data class SessionItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "session_id") val sessionId: String,
    @ColumnInfo(name = "item_id") val itemId: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "active_seconds") val activeSeconds: Int,
    @ColumnInfo(name = "metro_bpm") val metroBpm: Int?,
    @ColumnInfo(name = "metro_beats") val metroBeats: Int?,
    @ColumnInfo(name = "metro_subdivision") val metroSubdivision: Int?,
    val memo: String?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
