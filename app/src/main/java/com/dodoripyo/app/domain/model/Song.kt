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
    val updatedAt: Long = 0,
    val archivedAt: Long? = null
)

/** BPM의 기준 음표(Q2). BEAT = 박 단위 음표, DOTTED = 점음표. */
enum class BpmBasis { BEAT, DOTTED }
