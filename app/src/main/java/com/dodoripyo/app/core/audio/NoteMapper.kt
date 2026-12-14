package com.dodoripyo.app.core.audio

import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * 가장 가까운 음. [step]은 C=0 … B=6이고, 반음 위 음은 [isSharp]이다.
 * [cents]는 그 음에서 벗어난 정도(-50~+50)다.
 */
data class Note(val step: Int, val isSharp: Boolean, val octave: Int, val cents: Double)

object NoteMapper {
    private const val A4_MIDI = 69
    private const val SEMITONES = 12

    // C, C#, D, D#, E, F, F#, G, G#, A, A#, B 순서
    private val steps = intArrayOf(0, 0, 1, 1, 2, 3, 3, 4, 4, 5, 5, 6)
    private val sharps = booleanArrayOf(false, true, false, true, false, false, true, false, true, false, true, false)

    fun map(frequency: Double, a4Hz: Double): Note {
        require(frequency > 0.0 && a4Hz > 0.0) { "frequency and a4Hz must be positive" }
        val midi = (A4_MIDI + SEMITONES * log2(frequency / a4Hz)).roundToInt()
        val nearest = a4Hz * 2.0.pow((midi - A4_MIDI).toDouble() / SEMITONES)
        val pitchClass = midi.mod(SEMITONES)
        return Note(
            step = steps[pitchClass],
            isSharp = sharps[pitchClass],
            octave = midi.floorDiv(SEMITONES) - 1,
            cents = 1200 * log2(frequency / nearest)
        )
    }
}

/** [names]는 C부터 B까지 일곱 이름이다. 표기(C D E, 도 레 미)에 맞는 목록을 넘긴다. */
fun noteName(note: Note, names: List<String>): String = names[note.step] + if (note.isSharp) "#" else ""
