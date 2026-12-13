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
    /** 지금까지 일시정지한 시간의 합. */
    @ColumnInfo(name = "paused_total_ms", defaultValue = "0") val pausedTotalMs: Long = 0,
    /** 현재 항목의 시간을 재기 시작한 시각. 일시정지한 만큼 뒤로 민다. */
    @ColumnInfo(name = "item_started_at", defaultValue = "0") val itemStartedAt: Long = 0,
    /** 타이머가 도는 시간형 세트와 끝나는 시각. */
    @ColumnInfo(name = "set_timer_set_id") val setTimerSetId: String? = null,
    @ColumnInfo(name = "set_timer_ends_at") val setTimerEndsAt: Long? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
) {
    companion object {
        const val SINGLE_ROW_ID = "00000000-0000-0000-0000-000000000000"
    }
}
