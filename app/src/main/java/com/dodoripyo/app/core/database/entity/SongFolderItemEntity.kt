package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** 폴더에 담긴 곡 하나. 한 곡은 여러 폴더에 들어가지만 한 폴더에는 한 번만 들어간다. */
@Entity(
    tableName = "song_folder_item",
    foreignKeys = [
        ForeignKey(
            entity = SongFolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folder_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["song_id"]
        )
    ],
    indices = [
        Index("folder_id", "song_id", unique = true),
        Index("song_id")
    ]
)
data class SongFolderItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "folder_id") val folderId: String,
    @ColumnInfo(name = "song_id") val songId: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
