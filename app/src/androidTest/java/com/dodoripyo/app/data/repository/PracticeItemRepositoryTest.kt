package com.dodoripyo.app.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.core.database.session
import com.dodoripyo.app.core.database.sessionItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PracticeItemRepositoryTest : DaoTest() {
    private val repository by lazy { PracticeItemRepository(db, CategoryRepository(db)) }

    private suspend fun insertItem(id: String, name: String, archivedAt: Long? = null) = db.practiceItemDao()
        .insert(practiceItem().copy(id = id, name = name, archivedAt = archivedAt))

    private suspend fun use(itemId: String, instrumentId: String, at: Long) {
        db.practiceSessionDao().insert(session("s-$at").copy(instrumentId = instrumentId, startedAt = at))
        db.sessionItemDao().insert(sessionItem("si-$at").copy(sessionId = "s-$at", itemId = itemId))
    }

    @Test
    fun itemsAreGroupedByCategoryOrderWithoutArchived() = runTest {
        db.itemCategoryDao().insert(category().copy(sortOrder = 1))
        db.itemCategoryDao().insert(category("first").copy(sortOrder = 0))
        insertItem("b", "b")
        insertItem("a", "a")
        insertItem("gone", "c", archivedAt = 1L)

        val groups = repository.observeGroups().first()

        assertEquals(listOf("first", "category"), groups.map { it.category.id })
        assertEquals(listOf("a", "b"), groups[1].items.map { it.id })
    }

    @Test
    fun pickerPutsRecentItemsOfTheInstrumentFirst() = runTest {
        db.instrumentDao().insert(instrument())
        db.instrumentDao().insert(instrument().copy(id = "other"))
        db.itemCategoryDao().insert(category())
        listOf("a", "b", "c", "d").forEach { insertItem(it, it) }
        use("c", "instrument", 100)
        use("b", "instrument", 200)
        use("d", "other", 300)

        val items = repository.observePickerGroups("instrument").first().single().items

        assertEquals(listOf("b", "c", "a", "d"), items.map { it.id })
    }
}
