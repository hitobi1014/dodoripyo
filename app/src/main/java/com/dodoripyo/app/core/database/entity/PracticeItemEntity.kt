package com.dodoripyo.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** song_id와 section_id는 고유하다. 곡이나 교재 하나에 연습 항목 하나이고, 섹션으로 나눈 교재는 섹션마다 하나다. */
@Entity(
    tableName = "practice_item",
    foreignKeys = [
        ForeignKey(
            entity = ItemCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"]
        ),
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["song_id"]
        ),
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["book_id"]
        ),
        ForeignKey(
            entity = BookSectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["section_id"]
        )
    ],
    indices = [
        Index("category_id"),
        Index("song_id", unique = true),
        Index("book_id"),
        Index("section_id", unique = true)
    ]
)
data class PracticeItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    val name: String,
    val type: PracticeItemType,
    @ColumnInfo(name = "default_targets") val defaultTargets: List<Int>,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int,
    val memo: String?,
    @ColumnInfo(name = "song_id") val songId: String?,
    @ColumnInfo(name = "xp_per_rep") val xpPerRep: Int,
    @ColumnInfo(name = "last_bpm") val lastBpm: Int?,
    @ColumnInfo(name = "last_beats") val lastBeats: Int?,
    @ColumnInfo(name = "last_subdivision") val lastSubdivision: Int?,
    @ColumnInfo(name = "last_sound") val lastSound: ClickSound?,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "last_beat_unit") val lastBeatUnit: Int? = null,
    @ColumnInfo(name = "last_rhythm") val lastRhythm: String? = null,
    @ColumnInfo(name = "last_accents") val lastAccents: String? = null,
    @ColumnInfo(name = "book_id") val bookId: String? = null,
    @ColumnInfo(name = "section_id") val sectionId: String? = null
)
