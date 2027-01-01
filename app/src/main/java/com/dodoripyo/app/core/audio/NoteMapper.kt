package com.dodoripyo.app.core.audio

import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt

private const val A4_MIDI = 69
private const val SEMITONES = 12

/** 음 이름 뒤의 임시표. */
enum class Accidental(val symbol: String) { NATURAL(""), SHARP("#"), FLAT("b") }

/**
 * 가장 가까운 음. [midi]는 A4가 69인 반음 번호이고, [cents]는 그 음에서 벗어난 정도(-50~+50)다.
 */
data class Note(val midi: Int, val cents: Double) {
    private val name: NoteSpelling get() = spellings[midi.mod(SEMITONES)]

    /** C=0 … B=6. */
    val step: Int get() = name.step
    val accidental: Accidental get() = name.accidental
    val octave: Int get() = midi.floorDiv(SEMITONES) - 1

    /** 반음 [semitones]개 위의 음. 벗어난 정도는 그대로다. */
    fun transposed(semitones: Int): Note = copy(midi = midi + semitones)

    companion object {
        val A4 = Note(A4_MIDI, cents = 0.0)
    }
}

private class NoteSpelling(val step: Int, val accidental: Accidental = Accidental.NATURAL)

// 검은건반은 악보에 더 자주 나오는 이름으로 적는다: C#, Eb, F#, Ab, Bb
private val spellings = listOf(
    NoteSpelling(0),
    NoteSpelling(0, Accidental.SHARP),
    NoteSpelling(1),
    NoteSpelling(2, Accidental.FLAT),
    NoteSpelling(2),
    NoteSpelling(3),
    NoteSpelling(3, Accidental.SHARP),
    NoteSpelling(4),
    NoteSpelling(5, Accidental.FLAT),
    NoteSpelling(5),
    NoteSpelling(6, Accidental.FLAT),
    NoteSpelling(6)
)

object NoteMapper {
    fun map(frequency: Double, a4Hz: Double): Note {
        require(frequency > 0.0 && a4Hz > 0.0) { "frequency and a4Hz must be positive" }
        val midi = (A4_MIDI + SEMITONES * log2(frequency / a4Hz)).roundToInt()
        val nearest = a4Hz * 2.0.pow((midi - A4_MIDI).toDouble() / SEMITONES)
        return Note(midi = midi, cents = 1200 * log2(frequency / nearest))
    }
}

/** [names]는 C부터 B까지 일곱 이름이다. 표기(C D E, 도 레 미)에 맞는 목록을 넘긴다. */
fun noteName(note: Note, names: List<String>): String = names[note.step] + note.accidental.symbol
