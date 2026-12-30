package com.dodoripyo.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.core.database.entity.CategoryKind
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.routine
import com.dodoripyo.app.core.database.routineItem
import com.dodoripyo.app.domain.model.Book
import com.dodoripyo.app.domain.model.ChapterRef
import java.io.File
import java.time.Clock
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookRepositoryTest : DaoTest() {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val sessions by lazy { SessionRepository(db, Clock.systemUTC()) }

    private fun TestScope.repository(): BookRepository {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(context.cacheDir, "${UUID.randomUUID()}.preferences_pb")
        }
        return BookRepository(
            db,
            DefaultDataInitializer(context, db.itemCategoryDao(), SettingsRepository(dataStore))
        )
    }

    private suspend fun BookRepository.book(id: String) = requireNotNull(observeBook(id).first())

    private suspend fun item(bookId: String) = requireNotNull(db.practiceItemDao().observeByBookId(bookId).first())

    @Test
    fun titleAloneIsEnoughAndCreatesOneItemInBookCategory() = runTest {
        val repository = repository()

        val id = repository.save(Book(title = " 체르니 30 ", author = " "), 0)

        val saved = repository.observeBooks().first().single()
        assertEquals("체르니 30", saved.title)
        assertNull(saved.author)
        assertNull(saved.progressPercent)
        val category = db.itemCategoryDao().observeActive().first().single()
        assertEquals(CategoryKind.BOOK, category.kind)
        assertEquals(category.id, item(id).categoryId)
        assertEquals("체르니 30", item(id).name)
    }

    @Test
    fun checkingChaptersRaisesProgressAndMovesTheCurrentChapter() = runTest {
        val repository = repository()
        val id = repository.save(Book(title = "체르니 30"), 4)
        val first = repository.book(id).chapters.first()

        repository.setChapterDone(first.id, true)
        assertEquals(25, repository.book(id).progressPercent)
        assertEquals(2, repository.book(id).currentChapter?.number)

        repository.setChapterDone(first.id, false)
        assertEquals(0, repository.book(id).progressPercent)
    }

    @Test
    fun shrinkingHidesChaptersAndGrowingBringsThemBack() = runTest {
        val repository = repository()
        val id = repository.save(Book(title = "체르니 30"), 3)
        val third = repository.book(id).chapters[2]
        repository.renameChapter(third.id, " 알레그로 ")
        repository.setChapterDone(third.id, true)

        repository.save(repository.book(id), 1)
        assertEquals(listOf(1), repository.book(id).chapters.map { it.number })

        repository.save(repository.book(id), 4)
        val chapters = repository.book(id).chapters
        assertEquals(listOf(1, 2, 3, 4), chapters.map { it.number })
        assertEquals(third.id, chapters[2].id)
        assertEquals("알레그로", chapters[2].name)
        assertEquals(true, chapters[2].isDone)
    }

    @Test
    fun renamingAndArchivingFollowsTheItem() = runTest {
        val repository = repository()
        val id = repository.save(Book(title = "체르니 30"), 2)

        repository.save(repository.book(id).copy(title = "체르니 40"), 2)
        assertEquals("체르니 40", item(id).name)

        repository.archive(id)
        assertEquals(emptyList<Book>(), repository.observeBooks().first())
        assertNotNull(item(id).archivedAt)

        repository.unarchive(id)
        assertEquals(id, repository.observeBooks().first().single().id)
        assertNull(item(id).archivedAt)
    }

    /** 루틴은 그대로 두고 챕터만 넘어가며, 지난 기록의 챕터는 바뀌지 않는다. */
    @Test
    fun routineFollowsTheCurrentChapterAndKeepsPastRecords() = runTest {
        val repository = repository()
        val id = repository.save(Book(title = "체르니 30"), 2)
        db.instrumentDao().insert(instrument())
        db.routineDao().insert(routine())
        db.routineItemDao().insert(routineItem().copy(itemId = item(id).id))

        suspend fun practice(now: Long) {
            sessions.start("instrument", "routine", now)
            val entry = requireNotNull(sessions.observeActive().first()).entries.single()
            sessions.setDone(entry.sets.first().id, true, now + 1_000)
            sessions.finish(now + 2_000)
        }
        practice(now = 1_000)
        repository.setChapterDone(repository.book(id).chapters[0].id, true)
        practice(now = 100_000)
        repository.setChapterDone(repository.book(id).chapters[1].id, true)
        practice(now = 200_000)

        val chapters = HistoryRepository(db).observeRecords().first().map { it.items.single().chapter }
        assertEquals(listOf(null, ChapterRef(2, null), ChapterRef(1, null)), chapters)
    }

    /** 숨긴 챕터라도 지난 기록에는 이름이 나온다. */
    @Test
    fun addingAndReplacingItemsRecordsTheChapter() = runTest {
        val repository = repository()
        val first = repository.save(Book(title = "체르니 30"), 1)
        val second = repository.save(Book(title = "하농"), 1)
        repository.renameChapter(repository.book(second).chapters.single().id, "손가락 연습")
        db.instrumentDao().insert(instrument())
        sessions.start("instrument", now = 0)

        sessions.addItem(item(first).id, now = 1_000)
        val entry = requireNotNull(sessions.observeActive().first()).entries.single()
        assertEquals(ChapterRef(1, null), entry.chapter)

        sessions.replaceItem(entry.id, item(second).id, now = 2_000)
        repository.save(repository.book(second), 0)
        val replaced = requireNotNull(sessions.observeActive().first()).entries.single()
        assertEquals(ChapterRef(1, "손가락 연습"), replaced.chapter)
    }
}
