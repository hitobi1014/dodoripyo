package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** 진행 중 화면 복구용. [SINGLE_ROW_ID] 한 행만 쓴다. */
@Entity(
    tableName = "active_session_state",
    foreignKeys = [
        ForeignKey(
            entity = PracticeSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_id"]
        )
    ],
    indices = [
        Index("session_id")
    ]
)
data class ActiveSessionStateEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "session_id") val sessionId: String,
    @ColumnInfo(name = "current_item_index") val currentItemIndex: Int,
    @ColumnInfo(name = "rest_ends_at") val restEndsAt: Long?,
    @ColumnInfo(name = "paused_at") val pausedAt: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
) {
    companion object {
        const val SINGLE_ROW_ID = "00000000-0000-0000-0000-000000000000"
    }
}
