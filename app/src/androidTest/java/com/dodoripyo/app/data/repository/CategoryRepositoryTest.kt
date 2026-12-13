package com.dodoripyo.app.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.entity.CategoryKind
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.domain.model.ItemCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CategoryRepositoryTest : DaoTest() {
    private val repository by lazy { CategoryRepository(db) }

    private suspend fun names() = repository.observeCategories().first().map { it.name }

    private suspend fun insertSongCategory() =
        db.itemCategoryDao().insert(category().copy(id = "song", name = "곡", kind = CategoryKind.SONG))

    private suspend fun item(id: String) = db.practiceItemDao().observeById(id).first()

    @Test
    fun addedCategoriesGoLastAndCanBeRenamed() = runTest {
        repository.add("기본기")
        val scale = repository.add(" 스케일 ")

        repository.rename(scale, "음계")

        assertEquals(listOf("기본기", "음계"), names())
    }

    @Test
    fun reorderIsStored() = runTest {
        val a = repository.add("a")
        val b = repository.add("b")
        val c = repository.add("c")

        repository.reorder(listOf(c, a, b))

        assertEquals(listOf("c", "a", "b"), names())
    }

    @Test
    fun songCategoryCannotBeRenamedOrArchived() = runTest {
        insertSongCategory()

        repository.rename("song", "노래")
        repository.archive("song")

        assertEquals(listOf("곡"), names())
    }

    @Test
    fun archiveAndUnarchiveMoveItemsTogether() = runTest {
        val id = repository.add("기본기")
        val kept = repository.add("기타 연습")
        val together = practiceItem().copy(id = "together", categoryId = id, songId = null)
        val before = together.copy(id = "before", archivedAt = 1L)
        db.practiceItemDao().insert(together)
        db.practiceItemDao().insert(before)

        repository.archive(id)

        assertEquals(listOf("기타 연습"), names())
        assertEquals(id, repository.observeArchivedCategories().first().single().id)
        assertNotNull(item("together")?.archivedAt)

        repository.unarchive(id)

        assertEquals(listOf(kept, id), repository.observeCategories().first().map { it.id })
        assertNull(item("together")?.archivedAt)
        // 카테고리보다 먼저 보관한 항목은 그대로 둔다.
        assertEquals(1L, item("before")?.archivedAt)
    }

    @Test
    fun itemCountExcludesArchivedItems() = runTest {
        val id = repository.add("기본기")
        val active = practiceItem().copy(id = "a", categoryId = id, songId = null)
        db.practiceItemDao().insert(active)
        db.practiceItemDao().insert(active.copy(id = "b", archivedAt = 1L))

        assertEquals(ItemCategory(id, "기본기", false, 1), repository.observeCategories().first().single())
    }
}
