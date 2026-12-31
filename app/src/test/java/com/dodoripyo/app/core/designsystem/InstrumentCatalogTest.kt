package com.dodoripyo.app.core.designsystem

import androidx.compose.ui.graphics.toArgb
import com.dodoripyo.app.domain.model.Instrument
import org.junit.Assert.assertEquals
import org.junit.Test

class InstrumentCatalogTest {
    private val catalog = listOf(
        InstrumentNames(InstrumentGroup.WOODWIND, "목관", listOf("플루트", "테너 색소폰")),
        InstrumentNames(InstrumentGroup.BRASS, "금관", listOf("트럼펫", "트롬본")),
        InstrumentNames(InstrumentGroup.BAND, "기타·밴드", listOf("통기타", "베이스 기타"))
    )

    @Test
    fun `검색어가 없으면 모두 보여 준다`() {
        assertEquals(catalog, filterCatalog(catalog, " "))
    }

    @Test
    fun `이름 가운데에 있는 말로도 찾는다`() {
        assertEquals(listOf("테너 색소폰"), names("색소"))
    }

    @Test
    fun `초성으로 찾는다`() {
        assertEquals(listOf("트럼펫"), names("ㅌㄹㅍ"))
        assertEquals(listOf("통기타", "베이스 기타"), names("ㄱㅌ"))
    }

    @Test
    fun `맞는 악기가 없으면 묶음 이름으로 찾는다`() {
        assertEquals(listOf("트럼펫", "트롬본"), names("금관"))
        assertEquals(emptyList<String>(), names("없는악기"))
    }

    @Test
    fun `새 악기에는 덜 쓴 색을 준다`() {
        val first = Instrument("a", "트럼펫", InstrumentColors[0].toArgb())
        assertEquals(InstrumentColors[0], nextInstrumentColor(emptyList()))
        assertEquals(InstrumentColors[1], nextInstrumentColor(listOf(first)))
    }

    private fun names(query: String) = filterCatalog(catalog, query).flatMap { it.names }
}
