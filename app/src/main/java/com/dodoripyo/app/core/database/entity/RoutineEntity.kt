package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "routine",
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
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val folder: String?,
    val favorite: Boolean,
    @ColumnInfo(name = "instrument_id") val instrumentId: String?,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
