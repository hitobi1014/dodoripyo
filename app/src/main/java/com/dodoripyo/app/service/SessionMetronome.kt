package com.dodoripyo.app.service

import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.data.repository.SongRepository
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.applyTo
import com.dodoripyo.app.domain.model.itemMetronomeSettings
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

/** 연습 진행 화면의 미니 메트로놈. 메트로놈 탭과 같은 엔진을 쓰므로 두 소리가 겹치지 않는다. */
@Singleton
class SessionMetronome @Inject constructor(
    private val engine: MetronomeEngine,
    private val serviceController: PracticeServiceController,
    private val sessionRepository: SessionRepository,
    private val settingsRepository: SettingsRepository,
    private val songRepository: SongRepository
) {
    // 같은 칸에서 화면만 다시 열 때는 설정을 덮어쓰지 않는다.
    private var loadedItemId: String? = null
    private var loadedSong: Song? = null

    val state get() = engine.state
    val currentBeat get() = engine.currentBeat

    /** 메트로놈이 울리는 중일 때의 BPM. 세트 기록에 남긴다. 구간 재생 중이면 1구간의 BPM이다. */
    val playingBpm: Int? get() = engine.state.value.takeIf { isPlaying }?.settings?.bpm

    /** 미니 메트로놈이 울리는 중. 메트로놈 탭에서 켠 폴리리듬은 세지 않는다. */
    val isPlaying: Boolean get() = engine.state.value.let { it.isPlaying && !it.isPolyrhythmPlaying }

    /**
     * [sessionItemId] 항목의 설정으로 바꾼다. 연습을 접어 둔 사이 그 곡을 고쳤으면 고친 곡 설정을 따르고,
     * 메트로놈 탭에서 다른 곡을 불러왔으면 이 항목의 설정으로 되돌린다.
     */
    suspend fun load(sessionItemId: String) {
        val source = sessionRepository.metronomeSource(sessionItemId) ?: return
        val song = source.songId?.let { songRepository.observeSong(it).first() }
        val isReopened = sessionItemId == loadedItemId
        val isSongEdited = isReopened && song != null && !song.hasSameMetronome(loadedSong)
        if (isReopened && !isSongEdited && settingsRepository.metronomeSongId.first() == song?.id) return
        // 정지 중인 엔진은 아직 저장값을 읽지 않았을 수 있어 저장값의 음량에서 시작한다.
        val current = engine.state.value.let {
            if (it.isPlaying) it.settings else settingsRepository.metronome.first()
        }
        val defaultSound = settingsRepository.settings.first().defaultSound
        // 고친 곡은 이번 연습에서 쓰던 예전 값보다 앞선다.
        val used = if (isSongEdited) source.copy(inSession = null) else source
        val settings = itemMetronomeSettings(current, used, song, defaultSound)
        // 템포 올리기는 메트로놈 탭에서만 작동한다.
        engine.cancelTrainer()
        engine.updateSettings { settings }
        // 이번 연습에서 구간 재생을 끄고 BPM이나 리듬을 바꿨으면 그 값을 지킨다.
        val sections = song?.sections.orEmpty()
        val first = sections.firstOrNull()
        engine.setSections(sections, isOn = first?.bpm == settings.bpm && first.rhythm == settings.rhythm)
        engine.setSectionLoop(settingsRepository.practiceAids.first().loopSections)
        settingsRepository.saveMetronome(engine.state.value.settings)
        // 메트로놈 탭에 다른 곡이 선택된 채 남지 않게 맞춘다.
        settingsRepository.setMetronomeSongId(song?.id)
        if (isSongEdited) remember(sessionItemId)
        loadedItemId = sessionItemId
        loadedSong = song
    }

    private fun Song.hasSameMetronome(other: Song?): Boolean {
        val base = MetronomeSettings()
        return other != null && applyTo(base) == other.applyTo(base) && sections == other.sections
    }

    /** 설정을 바꾸고 항목의 마지막 값으로 남긴다. */
    suspend fun update(sessionItemId: String, transform: (MetronomeSettings) -> MetronomeSettings) {
        engine.updateSettings(transform)
        val settings = engine.state.value.settings
        sessionRepository.saveMetronome(sessionItemId, settings)
        settingsRepository.saveMetronome(settings)
    }

    fun setSectionsOn(isOn: Boolean) = engine.setSectionsOn(isOn)

    fun startFromSection(index: Int) = engine.startFromSection(index)

    /** 지금 설정을 [sessionItemId] 항목이 쓴 것으로 남긴다. */
    suspend fun remember(sessionItemId: String) =
        sessionRepository.saveMetronome(sessionItemId, engine.state.value.settings)

    fun toggle() {
        if (isPlaying) serviceController.stopMetronome() else serviceController.startMetronome()
    }

    fun stop() {
        if (engine.state.value.isPlaying) serviceController.stopMetronome()
    }
}
