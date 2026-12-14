package com.dodoripyo.app.service

import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.data.repository.SongRepository
import com.dodoripyo.app.domain.model.MetronomeSettings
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

    val state get() = engine.state
    val currentBeat get() = engine.currentBeat

    /** 메트로놈이 울리는 중일 때의 BPM. 세트 기록에 남긴다. */
    val playingBpm: Int? get() = engine.state.value.takeIf { it.isPlaying }?.settings?.bpm

    /** [sessionItemId] 항목의 기본값으로 바꾼다. */
    suspend fun load(sessionItemId: String) {
        if (sessionItemId == loadedItemId) return
        val source = sessionRepository.metronomeSource(sessionItemId) ?: return
        val song = source.songId?.let { songRepository.observeSong(it).first() }
        // 정지 중인 엔진은 아직 저장값을 읽지 않았을 수 있어 저장값의 음량에서 시작한다.
        val current = engine.state.value.let {
            if (it.isPlaying) it.settings else settingsRepository.metronome.first()
        }
        val defaultSound = settingsRepository.settings.first().defaultSound
        val settings = itemMetronomeSettings(current, source, song, defaultSound)
        // 템포 올리기는 메트로놈 탭에서만 작동한다.
        engine.cancelTrainer()
        engine.updateSettings { settings }
        settingsRepository.saveMetronome(engine.state.value.settings)
        // 메트로놈 탭에 다른 곡이 선택된 채 남지 않게 맞춘다.
        settingsRepository.setMetronomeSongId(song?.id)
        loadedItemId = sessionItemId
    }

    /** 설정을 바꾸고 항목의 마지막 값으로 남긴다. */
    suspend fun update(sessionItemId: String, transform: (MetronomeSettings) -> MetronomeSettings) {
        engine.updateSettings(transform)
        val settings = engine.state.value.settings
        sessionRepository.saveMetronome(sessionItemId, settings)
        settingsRepository.saveMetronome(settings)
    }

    /** 지금 설정을 [sessionItemId] 항목이 쓴 것으로 남긴다. */
    suspend fun remember(sessionItemId: String) =
        sessionRepository.saveMetronome(sessionItemId, engine.state.value.settings)

    fun toggle() {
        if (engine.state.value.isPlaying) serviceController.stopMetronome() else serviceController.startMetronome()
    }

    fun stop() {
        if (engine.state.value.isPlaying) serviceController.stopMetronome()
    }
}
