package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 교재의 챕터. [number]는 1부터이고 바꾸지 않는다. 이름이 없으면 번호로 보여 준다.
 * 챕터 수를 줄이면 지난 기록이 가리키므로 지우지 않고 보관한다.
 */
@Entity(
    tableName = "book_chapter",
    foreignKeys = [
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["book_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("book_id", "number", unique = true)
    ]
)
data class BookChapterEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "book_id") val bookId: String,
    val number: Int,
    val name: String?,
    @ColumnInfo(name = "done_at") val doneAt: Long?,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
