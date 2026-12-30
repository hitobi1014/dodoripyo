package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "song",
    foreignKeys = [
        ForeignKey(
            entity = InstrumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["instrument_id"]
        )
    ],
    indices = [
        Index("instrument_id")
    ]
)
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val composer: String?,
    val memo: String?,
    val bpm: Int,
    @ColumnInfo(name = "target_bpm") val targetBpm: Int?,
    @ColumnInfo(name = "beats_per_bar") val beatsPerBar: Int,
    @ColumnInfo(name = "beat_unit") val beatUnit: Int,
    @ColumnInfo(name = "bpm_basis") val bpmBasis: BpmBasis,
    val subdivision: Int,
    @ColumnInfo(name = "accent_first") val accentFirst: Boolean,
    val sound: ClickSound,
    @ColumnInfo(name = "instrument_id") val instrumentId: String?,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    /** 아래 둘은 v5에서 더했다. 비어 있으면 subdivision, accent_first로 읽는다. */
    val rhythm: String? = null,
    val accents: String? = null,
    val favorite: Boolean = false,
    /** 구간별 템포(JSON). 없으면 null. v10에서 더했다. */
    val sections: String? = null
)
