package com.dodoripyo.app.core.designsystem

import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.InstrumentKey
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

class InstrumentKeyTest {
    // 악기 이름은 strings.xml에 있으므로 리소스 파일을 직접 읽는다.
    private val arrays: Map<String, List<String>> = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(File("src/main/res/values/strings.xml"))
        .getElementsByTagName("string-array")
        .let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }
        .associate { array ->
            val items = array.getElementsByTagName("item")
            array.getAttribute("name") to (0 until items.length).map { items.item(it).textContent }
        }

    private val names = InstrumentKey.entries.associateWith {
        arrays.getValue("tuner_key_names_${it.name.lowercase()}")
    }

    private fun keyOf(name: String?) = instrumentKeyOf(name, names)

    @Test
    fun `앱 목록의 관악기마다 맞는 조로 시작한다`() {
        val winds = arrays.getValue("instrument_names_woodwind") + arrays.getValue("instrument_names_brass")

        val byKey = winds.groupBy { keyOf(it) }

        assertEquals(
            setOf("클라리넷", "베이스 클라리넷", "소프라노 색소폰", "테너 색소폰", "트럼펫", "코넷", "플뤼겔호른"),
            byKey[InstrumentKey.B_FLAT]?.toSet()
        )
        assertEquals(setOf("알토 색소폰", "바리톤 색소폰", "Eb 클라리넷", "Eb 트럼펫"), byKey[InstrumentKey.E_FLAT]?.toSet())
        assertEquals(setOf("잉글리시 호른", "호른"), byKey[InstrumentKey.F]?.toSet())
        assertEquals(setOf("A 클라리넷"), byKey[InstrumentKey.A]?.toSet())
        assertEquals(setOf("알토 플루트"), byKey[InstrumentKey.G]?.toSet())
        assertEquals(
            setOf("플루트", "피콜로", "오보에", "바순", "리코더", "C 트럼펫", "트롬본", "베이스 트롬본", "유포늄", "튜바"),
            byKey[InstrumentKey.C]?.toSet()
        )
    }

    @Test
    fun `악기가 없거나 모르는 이름이면 C다`() {
        assertEquals(InstrumentKey.C, keyOf(null))
        assertEquals(InstrumentKey.C, keyOf("내 악기"))
        assertEquals(InstrumentKey.B_FLAT, keyOf(" 트럼펫 "))
    }

    @Test
    fun `저장한 조가 이름보다 먼저다`() {
        val trumpet = Instrument("id", "트럼펫", 0)

        assertEquals(InstrumentKey.B_FLAT, trumpet.keyOr(names))
        assertEquals(InstrumentKey.C, trumpet.copy(key = InstrumentKey.C).keyOr(names))
        assertEquals(InstrumentKey.C, null.keyOr(names))
    }
}
