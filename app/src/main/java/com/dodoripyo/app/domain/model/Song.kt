package com.dodoripyo.app.domain.model

/** 곡 라이브러리의 곡. [id]가 비어 있으면 아직 저장하지 않은 새 곡이다. */
data class Song(
    val id: String = "",
    val title: String = "",
    val composer: String? = null,
    val memo: String? = null,
    val bpm: Int = 120,
    val targetBpm: Int? = null,
    val beatsPerBar: Int = 4,
    val beatUnit: Int = 4,
    val bpmBasis: BpmBasis = BpmBasis.BEAT,
    val rhythm: Rhythm = Rhythm.QUARTER,
    /** 박별 강세. 비어 있으면 박자의 기본 강세다. */
    val accents: List<BeatAccent> = emptyList(),
    val sound: ClickSound = ClickSound.CLICK,
    val instrumentId: String? = null,
    /** 켜면 목록 맨 위 묶음에 온다. */
    val favorite: Boolean = false,
    /** 구간별 템포. 비어 있으면 곡 전체를 [bpm]과 [rhythm]으로 친다. 있으면 두 값은 1구간의 값이다. */
    val sections: List<TempoSection> = emptyList(),
    val updatedAt: Long = 0,
    val archivedAt: Long? = null
)

/** 곡 목록의 묶음. 즐겨찾기가 먼저다. */
data class SongSection(val isFavorite: Boolean, val songs: List<Song>)

/** 받은 순서를 지키며 즐겨찾기와 나머지로 나눈다. 빈 묶음은 뺀다. */
fun songSections(songs: List<Song>): List<SongSection> {
    val (favorites, others) = songs.partition { it.favorite }
    return listOf(SongSection(true, favorites), SongSection(false, others)).filter { it.songs.isNotEmpty() }
}

/** BPM의 기준 음표(Q2). BEAT = 박 단위 음표, DOTTED = 점음표. */
enum class BpmBasis { BEAT, DOTTED }
