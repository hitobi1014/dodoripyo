package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 연습 항목에 남긴 메모 하나. 덮어쓰지 않고 쌓는다.
 * 어느 연습에서 썼는지는 [sessionItemId]에 남기고, 그 연습을 지워도 메모는 항목에 남는다.
 */
@Entity(
    tableName = "item_note",
    foreignKeys = [
        ForeignKey(
            entity = PracticeItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["item_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SessionItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["session_item_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("item_id"), Index("session_item_id")]
)
data class ItemNoteEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "item_id") val itemId: String,
    @ColumnInfo(name = "session_item_id") val sessionItemId: String?,
    val body: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    /** 연습 중 화면에 고정한 시각. 항목마다 하나만 있다. */
    @ColumnInfo(name = "pinned_at") val pinnedAt: Long? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
