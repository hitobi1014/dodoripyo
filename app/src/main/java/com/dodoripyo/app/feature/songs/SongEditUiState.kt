package com.dodoripyo.app.feature.songs

import com.dodoripyo.app.domain.model.BeatAccent
import com.dodoripyo.app.domain.model.BpmBasis
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.SongFolder
import com.dodoripyo.app.domain.model.canonicalAccents
import com.dodoripyo.app.domain.model.resolveAccents

/** 편집 중인 입력값. BPM은 지우고 다시 쓸 수 있게 문자열로 둔다. */
data class SongForm(
    val title: String = "",
    val composer: String = "",
    val memo: String = "",
    val bpm: String = "120",
    val targetBpm: String = "",
    val beatsPerBar: Int = 4,
    val beatUnit: Int = 4,
    val bpmBasis: BpmBasis = BpmBasis.BEAT,
    val rhythm: Rhythm = Rhythm.QUARTER,
    val accents: List<BeatAccent> = emptyList(),
    val sound: ClickSound = ClickSound.CLICK,
    val instrumentId: String? = null
) {
    val resolvedAccents: List<BeatAccent> get() = resolveAccents(accents, beatsPerBar, beatUnit)

    /** 박자를 바꾸면 강세는 그 박자의 기본으로 돌아간다. */
    fun withTimeSignature(beats: Int, unit: Int): SongForm = if (beats == beatsPerBar && unit == beatUnit) {
        this
    } else {
        copy(beatsPerBar = beats, beatUnit = unit, accents = emptyList())
    }

    fun withAccentTapped(beat: Int): SongForm =
        copy(accents = resolvedAccents.mapIndexed { i, accent -> if (i == beat) accent.next() else accent })

    private val bpmRange = MetronomeSettings.MIN_BPM..MetronomeSettings.MAX_BPM

    val isTitleValid: Boolean get() = title.isNotBlank()
    val isBpmValid: Boolean get() = bpm.toIntOrNull() in bpmRange
    val isTargetBpmValid: Boolean get() = targetBpm.isBlank() || targetBpm.toIntOrNull() in bpmRange
    val isValid: Boolean get() = isTitleValid && isBpmValid && isTargetBpmValid

    /** [original]의 id와 보관 상태를 유지한 곡을 만든다. [isValid]일 때만 부른다. */
    fun toSong(original: Song): Song = original.copy(
        title = title,
        composer = composer,
        memo = memo,
        bpm = bpm.toInt(),
        targetBpm = targetBpm.toIntOrNull(),
        beatsPerBar = beatsPerBar,
        beatUnit = beatUnit,
        // 점음표 기준은 8분음표 박자에서만 쓴다(Q2).
        bpmBasis = if (beatUnit == 8) bpmBasis else BpmBasis.BEAT,
        rhythm = rhythm,
        accents = canonicalAccents(accents, beatsPerBar, beatUnit),
        sound = sound,
        instrumentId = instrumentId
    )

    companion object {
        fun from(song: Song) = SongForm(
            title = song.title,
            composer = song.composer.orEmpty(),
            memo = song.memo.orEmpty(),
            bpm = song.bpm.toString(),
            targetBpm = song.targetBpm?.toString().orEmpty(),
            beatsPerBar = song.beatsPerBar,
            beatUnit = song.beatUnit,
            bpmBasis = song.bpmBasis,
            rhythm = song.rhythm,
            accents = song.accents,
            sound = song.sound,
            instrumentId = song.instrumentId
        )
    }
}

data class SongEditUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val isArchived: Boolean = false,
    val form: SongForm = SongForm(),
    val instruments: List<Instrument> = emptyList(),
    /** 고를 수 있는 폴더. 보관한 폴더는 빠진다. */
    val folders: List<SongFolder> = emptyList(),
    val folderIds: Set<String> = emptySet(),
    /** 저장을 눌러 본 뒤에만 오류를 보여 준다. */
    val showErrors: Boolean = false
)

sealed interface SongEditEffect {
    data object Close : SongEditEffect
}
