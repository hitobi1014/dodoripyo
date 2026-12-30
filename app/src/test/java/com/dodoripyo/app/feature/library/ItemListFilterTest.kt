package com.dodoripyo.app.feature.library

import com.dodoripyo.app.domain.model.ItemCategory
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeItem
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemListFilterTest {
    private fun group(id: String, vararg names: String) = ItemGroup(
        ItemCategory(id, id, false, names.size),
        names.map { PracticeItem(it, id, it, ItemType.REPS, listOf(1)) }
    )

    private val groups = listOf(group("basics", "Long tone", "Scale"), group("etude", "Czerny"), group("empty"))

    @Test
    fun `검색어가 없으면 빈 카테고리까지 그대로다`() {
        assertEquals(groups, filterGroups(groups, "  "))
    }

    @Test
    fun `이름이 맞는 항목만 남기고 빈 카테고리는 뺀다`() {
        val result = filterGroups(groups, " SCA ")

        assertEquals(listOf("basics"), result.map { it.category.id })
        assertEquals(listOf("Scale"), result.single().items.map { it.name })
    }

    @Test
    fun `초성으로 찾는다`() {
        val result = filterGroups(listOf(group("korean", "롱톤", "체르니 30")), "ㅊㄹㄴ")

        assertEquals(listOf("체르니 30"), result.single().items.map { it.name })
    }
}
