package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** done_at이 null이면 미완료 세트. */
@Entity(
    tableName = "set_log",
    foreignKeys = [
        ForeignKey(
            entity = SessionItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_item_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("session_item_id")
    ]
)
data class SetLogEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "session_item_id") val sessionItemId: String,
    @ColumnInfo(name = "set_index") val setIndex: Int,
    val target: Int,
    val actual: Int,
    val bpm: Int?,
    @ColumnInfo(name = "done_at") val doneAt: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    /** 타이머를 켠 채 다른 항목으로 가서 멈춘 세트의 남은 시간. 멈춘 적이 없으면 null. */
    @ColumnInfo(name = "timer_remaining_ms") val timerRemainingMs: Long? = null
)
