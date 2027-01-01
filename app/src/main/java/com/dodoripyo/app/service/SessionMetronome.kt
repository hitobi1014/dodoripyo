package com.dodoripyo.app.service

import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.data.repository.SongRepository
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.TempoTrainer
import com.dodoripyo.app.domain.model.applyTo
import com.dodoripyo.app.domain.model.itemMetronomeSettings
import com.dodoripyo.app.domain.model.withMetronome
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** 연습 화면이 항목마다 따로 갖는 값. 항목이 바뀌면 처음으로 돌아간다. */
data class SessionMetronomeOptions(
    val isPolyrhythm: Boolean = false,
    val trainer: TempoTrainer = TempoTrainer(),
    /** 곡 항목이면 그 곡. */
    val song: Song? = null
)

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
    private val loadedSong: Song? get() = _options.value.song

    private val _options = MutableStateFlow(SessionMetronomeOptions())

    /** 엔진 설정 밖에서 연습 화면만 따로 갖는 값. */
    val options: StateFlow<SessionMetronomeOptions> = _options.asStateFlow()

    // 슬라이더를 끌 때 밀린 저장은 건너뛰고 항목마다 마지막 값만 쓴다.
    private val saveLock = Mutex()
    private val lastUpdate = ConcurrentHashMap<String, MetronomeSettings>()

    val state get() = engine.state
    val currentBeat get() = engine.currentBeat
    val currentUpperBeat get() = engine.currentUpperBeat
    val beatCount get() = engine.beatCount

    /** 실제로 들린 클릭의 수. */
    val clickCount get() = engine.clickCount

    /**
     * 메트로놈이 울리는 중일 때의 BPM. 세트 기록에 남긴다. 구간 재생 중이면 1구간의 BPM이다.
     * 폴리리듬은 두 줄의 빠르기가 달라 목표 BPM과 비교할 수 없으므로 남기지 않는다.
     */
    val playingBpm: Int? get() = engine.state.value.takeIf { isPlaying && !it.isPolyrhythmPlaying }?.settings?.bpm

    /** 연습 화면에서 고른 쪽이 울리는 중. 메트로놈 탭에서 켠 폴리리듬은 세지 않는다. */
    val isPlaying: Boolean
        get() = engine.state.value.let { it.isPlaying && it.isPolyrhythmPlaying == _options.value.isPolyrhythm }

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
        // 폴리리듬과 템포 올리기는 켠 항목에서만 쓴다.
        engine.cancelTrainer()
        if (_options.value.isPolyrhythm && isPlaying) serviceController.stopMetronome()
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
        _options.value = SessionMetronomeOptions(
            song = song,
            trainer = TempoTrainer(startBpm = settings.bpm, targetBpm = settings.bpm).startingAt(settings.bpm)
        )
    }

    private fun Song.hasSameMetronome(other: Song?): Boolean {
        val base = MetronomeSettings()
        return other != null && applyTo(base) == other.applyTo(base) && sections == other.sections
    }

    /** 설정을 바꾸고 항목의 마지막 값으로 남긴다. */
    suspend fun update(sessionItemId: String, transform: (MetronomeSettings) -> MetronomeSettings) {
        engine.updateSettings(transform)
        val settings = engine.state.value.settings
        _options.update { if (it.trainer.isOn) it else it.copy(trainer = it.trainer.startingAt(settings.bpm)) }
        lastUpdate[sessionItemId] = settings
        saveLock.withLock {
            if (lastUpdate[sessionItemId] !== settings) return
            sessionRepository.saveMetronome(sessionItemId, settings)
            settingsRepository.saveMetronome(settings)
        }
    }

    /** 기본과 폴리리듬을 바꾼다. 울리는 중이면 멈춘다. */
    suspend fun setPolyrhythm(isOn: Boolean) {
        if (_options.value.isPolyrhythm == isOn) return
        if (isPlaying) serviceController.stopMetronome()
        // 메트로놈 탭을 연 적이 없으면 엔진이 아직 저장값을 모른다.
        if (isOn && !engine.state.value.isPolyrhythmPlaying) {
            val saved = settingsRepository.polyrhythm.first()
            engine.updatePolyrhythm { saved }
        }
        _options.update { it.copy(isPolyrhythm = isOn) }
    }

    /** 폴리리듬 설정은 메트로놈 탭과 함께 쓴다. */
    suspend fun updatePolyrhythm(transform: (Polyrhythm) -> Polyrhythm) {
        engine.updatePolyrhythm(transform)
        settingsRepository.savePolyrhythm(engine.state.value.polyrhythm)
    }

    /** 이 항목에서만 쓰는 템포 올리기. 다음 재생부터 적용된다. */
    fun setTrainer(trainer: TempoTrainer) {
        if (!trainer.isOn) engine.cancelTrainer()
        _options.update { it.copy(trainer = trainer) }
    }

    /** 예비 박과 구간 반복은 메트로놈 탭과 함께 쓴다. */
    suspend fun setCountIn(bars: Int) =
        settingsRepository.savePracticeAids(settingsRepository.practiceAids.first().copy(countInBars = bars))

    suspend fun setSectionLoop(isLoop: Boolean) {
        engine.setSectionLoop(isLoop)
        settingsRepository.savePracticeAids(settingsRepository.practiceAids.first().copy(loopSections = isLoop))
    }

    /** 지금 설정을 항목의 곡에 저장한다. 곡 항목이 아니면 null. */
    suspend fun saveToSong(): Song? {
        val id = loadedSong?.id ?: return null
        val saved = songRepository.observeSong(id).first()?.withMetronome(engine.state.value.settings) ?: return null
        songRepository.save(saved)
        // 방금 저장한 값을 밖에서 고친 곡으로 보지 않게 한다.
        _options.update { if (it.song?.id == id) it.copy(song = saved) else it }
        return saved
    }

    fun setSectionsOn(isOn: Boolean) = engine.setSectionsOn(isOn)

    fun startFromSection(index: Int) = engine.startFromSection(index)

    /** 지금 설정을 [sessionItemId] 항목이 쓴 것으로 남긴다. */
    suspend fun remember(sessionItemId: String) =
        sessionRepository.saveMetronome(sessionItemId, engine.state.value.settings)

    suspend fun toggle() {
        if (isPlaying) {
            serviceController.stopMetronome()
            return
        }
        val options = _options.value
        // 메트로놈 탭에서 켜 둔 템포 올리기 대신 이 항목의 것을 쓴다.
        engine.prepare(settingsRepository.practiceAids.first().copy(trainer = options.trainer), options.isPolyrhythm)
        serviceController.startMetronome()
    }

    fun stop() {
        if (engine.state.value.isPlaying) serviceController.stopMetronome()
    }
}
