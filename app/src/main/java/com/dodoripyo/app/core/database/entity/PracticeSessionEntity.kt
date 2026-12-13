package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "practice_session",
    foreignKeys = [
        ForeignKey(
            entity = InstrumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["instrument_id"]
        ),
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routine_id"]
        )
    ],
    indices = [
        Index("started_at"),
        Index("instrument_id"),
        Index("routine_id")
    ]
)
data class PracticeSessionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "instrument_id") val instrumentId: String,
    @ColumnInfo(name = "routine_id") val routineId: String?,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "ended_at") val endedAt: Long?,
    @ColumnInfo(name = "active_seconds") val activeSeconds: Int,
    val status: SessionStatus,
    val source: SessionSource,
    @ColumnInfo(name = "routine_completed") val routineCompleted: Boolean,
    val memo: String?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
