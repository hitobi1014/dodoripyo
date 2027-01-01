package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dodoripyo.app.domain.model.InstrumentKey

/** color는 ARGB 정수. [key]가 null이면 이름에 맞는 조다(v13 전에 더한 악기). */
@Entity(tableName = "instrument")
data class InstrumentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val color: Int,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "instrument_key") val key: InstrumentKey? = null
)
