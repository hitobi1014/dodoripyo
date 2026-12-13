package com.dodoripyo.app.feature.library

import com.dodoripyo.app.domain.model.Routine
import org.junit.Assert.assertEquals
import org.junit.Test

class RoutineSectionsTest {
    @Test
    fun `즐겨찾기, 폴더 이름순, 폴더 없음 순서로 묶는다`() {
        val routines = listOf(
            Routine("none", "n"),
            Routine("b", "b", folder = "B"),
            Routine("star", "s", folder = "A", favorite = true),
            Routine("a", "a", folder = "A")
        )

        val sections = routineSections(routines)

        assertEquals(
            listOf(listOf("star"), listOf("a"), listOf("b"), listOf("none")),
            sections.map { s ->
                s.routines.map { it.id }
            }
        )
        assertEquals(listOf(null, "A", "B", null), sections.map { it.folder })
    }
}
