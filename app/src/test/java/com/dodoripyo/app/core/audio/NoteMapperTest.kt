package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.InstrumentKey
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

class NoteMapperTest {
    private val letters = listOf("C", "D", "E", "F", "G", "A", "B")

    private fun name(frequency: Double): String {
        val note = NoteMapper.map(frequency, 440.0)
        return noteName(note, letters) + note.octave
    }

    // 화면 문구는 strings.xml에 있으므로 리소스 파일의 순서를 직접 확인한다.
    private fun stringArray(name: String): List<String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/values/strings.xml"))
        val arrays = document.getElementsByTagName("string-array")
        val array = (0 until arrays.length).map { arrays.item(it) as Element }.first { it.getAttribute("name") == name }
        val items = array.getElementsByTagName("item")
        return (0 until items.length).map { items.item(it).textContent }
    }

    @Test
    fun `가장 가까운 음 이름과 옥타브를 찾는다`() {
        assertEquals("A4", name(440.0))
        assertEquals("E2", name(82.41))
        assertEquals("E6", name(1318.5))
        assertEquals("C4", name(261.63))
        assertEquals("C#4", name(277.18))
    }

    @Test
    fun `옥타브는 B와 C 사이에서 바뀐다`() {
        assertEquals("B3", name(246.94))
        // C4보다 40센트 낮아도 C4로 본다.
        assertEquals("C4", name(255.65))
    }

    @Test
    fun `센트는 가장 가까운 음과의 차이다`() {
        assertEquals(0.0, NoteMapper.map(440.0, 440.0).cents, 0.001)
        assertEquals(10.0, NoteMapper.map(442.549, 440.0).cents, 0.01)
        assertEquals(-30.0, NoteMapper.map(432.441, 440.0).cents, 0.01)
    }

    @Test
    fun `기준음을 442로 바꾸면 센트가 바뀐다`() {
        assertEquals(-7.85, NoteMapper.map(440.0, 442.0).cents, 0.01)
        assertEquals(0.0, NoteMapper.map(442.0, 442.0).cents, 0.001)
    }

    @Test
    fun `검은건반은 악보에 자주 나오는 이름으로 적는다`() {
        val names = (60..71).map { noteName(Note(it, cents = 0.0), letters) }

        assertEquals(listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B"), names)
    }

    @Test
    fun `이조 악기의 음으로 바꿔도 센트는 그대로다`() {
        fun written(frequency: Double, key: InstrumentKey) =
            noteName(NoteMapper.map(frequency, 440.0).transposed(key.semitones), letters)

        // 실음 Bb를 Bb 악기는 C, 실음 Eb를 Bb 악기는 F로 분다.
        assertEquals("C", written(466.16, InstrumentKey.B_FLAT))
        assertEquals("F", written(311.13, InstrumentKey.B_FLAT))
        assertEquals("G", written(261.63, InstrumentKey.F))
        assertEquals("C", written(349.23, InstrumentKey.F))
        assertEquals("C", written(311.13, InstrumentKey.E_FLAT))
        assertEquals("C", written(440.0, InstrumentKey.A))
        assertEquals("C", written(392.0, InstrumentKey.G))
        assertEquals("A", written(440.0, InstrumentKey.C))
        assertEquals("B", noteName(Note.A4.transposed(InstrumentKey.B_FLAT.semitones), letters))

        val concert = NoteMapper.map(467.0, 440.0)
        assertEquals(concert.cents, concert.transposed(InstrumentKey.B_FLAT.semitones).cents, 0.0)
    }

    @Test
    fun `영문과 도레미로 표기한다`() {
        val cSharp = NoteMapper.map(277.18, 440.0)

        assertEquals("C#", noteName(cSharp, stringArray("note_names_letter")))
        assertEquals("도#", noteName(cSharp, stringArray("note_names_solfege")))
        assertEquals(letters, stringArray("note_names_letter"))
        assertEquals(listOf("도", "레", "미", "파", "솔", "라", "시"), stringArray("note_names_solfege"))
    }
}
