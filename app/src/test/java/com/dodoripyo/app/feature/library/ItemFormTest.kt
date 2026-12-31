package com.dodoripyo.app.feature.library

import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemFormTest {
    private val valid = ItemForm(name = "Scale", categoryId = "basics")
    private val empty = PracticeItem("", "", "", ItemType.REPS, emptyList())

    private fun reps(vararg values: String) = values.map { SetInput(reps = it) }

    @Test
    fun `빈 이름과 카테고리 없음은 저장할 수 없다`() {
        assertTrue(valid.isValid)
        assertFalse(valid.copy(name = "  ").isValid)
        assertFalse(valid.copy(categoryId = "").isValid)
    }

    @Test
    fun `0회나 빈 세트가 있으면 저장할 수 없다`() {
        assertFalse(valid.copy(sets = reps("5", "0")).isValid)
        assertFalse(valid.copy(sets = reps("")).isValid)
        assertFalse(valid.copy(sets = reps("1000")).isValid)
    }

    @Test
    fun `시간은 1초 이상이고 초는 59까지다`() {
        val time = valid.copy(type = ItemType.TIME)
        fun with(minutes: String, seconds: String) =
            time.copy(sets = listOf(SetInput(minutes = minutes, seconds = seconds)))

        assertTrue(with("10", "").isValid)
        assertTrue(with("", "30").isValid)
        assertFalse(with("0", "0").isValid)
        assertFalse(with("1", "60").isValid)
    }

    @Test
    fun `휴식은 0초를 허용하고 빈 칸은 막는다`() {
        assertTrue(valid.copy(restSeconds = "0").isValid)
        assertFalse(valid.copy(restSeconds = "").isValid)
    }

    @Test
    fun `예전에 정한 횟수 무게는 고쳐 저장해도 남는다`() {
        val item = valid.toItem(empty).copy(xpPerRep = 5)

        assertEquals(5, ItemForm.from(item).copy(name = "New").toItem(item).xpPerRep)
    }

    @Test
    fun `세트를 늘리면 마지막 값을 잇고, 모두 같게는 첫 값을 쓴다`() {
        val form = valid.copy(sets = reps("5", "3")).withSetCount(3)

        assertEquals(reps("5", "3", "3"), form.sets)
        assertEquals(reps("5", "5", "5"), form.withSameSets().sets)
        assertEquals(reps("5"), form.withSetCount(0).sets)
    }

    @Test
    fun `횟수와 시간 항목으로 바꿨다가 다시 읽어도 같다`() {
        val item = valid.copy(sets = reps("5", "3", "2"), memo = " ").toItem(empty)
        assertEquals(listOf(5, 3, 2), item.targets)
        assertEquals(null, item.memo)
        assertEquals(item, ItemForm.from(item).toItem(empty))

        val time = valid.copy(type = ItemType.TIME, sets = listOf(SetInput(minutes = "10"))).toItem(empty)
        assertEquals(listOf(600), time.targets)
        assertEquals(time, ItemForm.from(time).toItem(empty))
    }

    @Test
    fun `같은 카테고리의 같은 이름만 중복이다`() {
        val others = listOf(PracticeItem("a", "basics", "scale", ItemType.REPS, listOf(1)))

        assertTrue(isDuplicateName(others, valid.copy(name = " SCALE "), ""))
        assertFalse(isDuplicateName(others, valid, "a"))
        assertFalse(isDuplicateName(others, valid.copy(categoryId = "other"), ""))
    }
}
