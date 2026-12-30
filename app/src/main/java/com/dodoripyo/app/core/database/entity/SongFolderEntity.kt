package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** 연주회처럼 여러 곡을 이름 붙여 모으는 폴더. */
@Entity(tableName = "song_folder")
data class SongFolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val memo: String?,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)
