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
        ),
        ForeignKey(
            entity = BookChapterEntity::class,
            parentColumns = ["id"],
            childColumns = ["chapter_id"]
        )
    ],
    indices = [
        Index("item_id"),
        Index("session_id"),
        Index("chapter_id")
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
    /** 이제 쓰지 않는다. 항목 메모는 item_note에 쌓는다. */
    val memo: String?,
    /** 시작할 때 루틴이나 항목에서 복사한 휴식 시간. */
    @ColumnInfo(name = "rest_seconds", defaultValue = "60") val restSeconds: Int = 60,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "metro_beat_unit") val metroBeatUnit: Int? = null,
    @ColumnInfo(name = "metro_rhythm") val metroRhythm: String? = null,
    @ColumnInfo(name = "metro_accents") val metroAccents: String? = null,
    /** 교재 항목이면 담을 때의 첫 챕터. 세트마다의 챕터는 set_log에 있다. */
    @ColumnInfo(name = "chapter_id") val chapterId: String? = null
)
