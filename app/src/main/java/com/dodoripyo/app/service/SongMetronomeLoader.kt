package com.dodoripyo.app.service

import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.applyTo
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** 곡을 메트로놈에 적용하고 선택된 곡으로 남긴다. 곡 탭과 메트로놈 탭이 같이 쓴다. */
class SongMetronomeLoader @Inject constructor(
    private val engine: MetronomeEngine,
    private val settingsRepository: SettingsRepository
) {
    suspend fun load(song: Song) {
        // 정지 중인 엔진은 아직 저장값을 읽지 않았을 수 있어, 음량이 덮이지 않게 저장값에서 시작한다.
        val state = engine.state.value
        val base = if (state.isPlaying) state.settings else settingsRepository.metronome.first()
        engine.updateSettings { song.applyTo(base) }
        engine.setSections(song.sections)
        // 곡은 기본 메트로놈으로 친다. 폴리리듬이 울리고 있으면 멈추고 넘어간다.
        if (state.isPolyrhythmPlaying) engine.stop()
        engine.updatePolyrhythm { it.copy(isSelected = false) }
        settingsRepository.setPolyrhythmSelected(false)
        settingsRepository.saveMetronome(engine.state.value.settings)
        settingsRepository.setMetronomeSongId(song.id)
    }
}
