package com.dodoripyo.app.feature.session

import android.os.SystemClock
import com.dodoripyo.app.core.audio.ClickPreviewPlayer
import com.dodoripyo.app.core.common.TapTempo
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.PolyrhythmLine
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.TempoTrainer
import com.dodoripyo.app.service.SessionMetronome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 연습 화면에서 메트로놈을 만지는 일. [SessionViewModel]이 갖고 화면에 건넨다. */
internal class SessionMetronomeActions(
    private val scope: CoroutineScope,
    private val metronome: SessionMetronome,
    private val previewPlayer: ClickPreviewPlayer,
    private val currentEntryId: () -> String?,
    private val onSavedToSong: suspend (Song) -> Unit
) {
    private val tapTempo = TapTempo()
    private val isPolyrhythm get() = metronome.options.value.isPolyrhythm

    fun onToggle() = launch {
        previewPlayer.stop()
        val entryId = currentEntryId()
        if (!metronome.isPlaying && !isPolyrhythm && entryId != null) metronome.remember(entryId)
        metronome.toggle()
    }

    fun onModeChange(isPolyrhythm: Boolean) = launch { metronome.setPolyrhythm(isPolyrhythm) }

    fun onBpmStep(delta: Int) = editBpm { it + delta }

    fun onBpmSet(bpm: Int) = editBpm { bpm }

    fun onTapTempo() {
        tapTempo.tap(SystemClock.elapsedRealtime())?.let(::onBpmSet)
    }

    fun onBeatTap(beat: Int) = edit { it.withAccentTapped(beat) }

    fun onMeterChange(beats: Int, unit: Int) = edit { it.withTimeSignature(beats, unit) }

    fun onRhythmChange(rhythm: Rhythm) = editTempo { it.copy(rhythm = rhythm) }

    fun onSoundChange(sound: ClickSound) {
        edit { it.copy(sound = sound) }
        preview(sound, metronome.state.value.settings.volume)
    }

    fun onVolumeChange(volume: Float) = edit { it.copy(volume = volume) }

    fun onSaveToSong() = launch { metronome.saveToSong()?.let { onSavedToSong(it) } }

    fun onSectionsOnChange(isOn: Boolean) = metronome.setSectionsOn(isOn)

    fun onSectionSelect(index: Int) = metronome.startFromSection(index)

    fun onSectionLoopChange(isLoop: Boolean) = launch { metronome.setSectionLoop(isLoop) }

    fun onCountInChange(bars: Int) = launch { metronome.setCountIn(bars) }

    fun onTrainerChange(trainer: TempoTrainer) = metronome.setTrainer(trainer)

    fun onRatioSelect(upper: Int, lower: Int) = editPolyrhythm { it.withCounts(upper, lower) }

    fun onUpperLineChange(line: PolyrhythmLine) = editPolyrhythm { it.copy(upper = line) }

    fun onLowerLineChange(line: PolyrhythmLine) = editPolyrhythm { it.copy(lower = line) }

    fun onUpperSoundChange(sound: ClickSound) {
        editPolyrhythm { it.copy(upper = it.upper.copy(sound = sound)) }
        preview(sound, metronome.state.value.polyrhythm.upper.volume)
    }

    fun onLowerSoundChange(sound: ClickSound) {
        editPolyrhythm { it.copy(lower = it.lower.copy(sound = sound)) }
        preview(sound, metronome.state.value.polyrhythm.lower.volume)
    }

    // 재생 중이면 다음 박부터 새 소리로 들리므로 따로 들려주지 않는다.
    private fun preview(sound: ClickSound, volume: Float) {
        if (!metronome.state.value.isPlaying) previewPlayer.play(sound, volume)
    }

    private fun editBpm(transform: (Int) -> Int) {
        if (isPolyrhythm) {
            editPolyrhythm { it.copy(bpm = transform(it.bpm)) }
        } else {
            editTempo { it.copy(bpm = transform(it.bpm)) }
        }
    }

    // 구간 재생 중에는 BPM과 리듬을 구간이 정한다.
    private fun editTempo(transform: (MetronomeSettings) -> MetronomeSettings) {
        if (!metronome.state.value.sections.isActive) edit(transform)
    }

    private fun edit(transform: (MetronomeSettings) -> MetronomeSettings) = launch {
        val entryId = currentEntryId() ?: return@launch
        metronome.update(entryId, transform)
    }

    private fun editPolyrhythm(transform: (Polyrhythm) -> Polyrhythm) = launch { metronome.updatePolyrhythm(transform) }

    private fun launch(block: suspend () -> Unit) {
        scope.launch { block() }
    }
}
