package com.dodoripyo.app.data.repository

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.database.DaoTest
import com.dodoripyo.app.core.database.entity.CategoryKind
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.routine
import com.dodoripyo.app.core.database.routineItem
import com.dodoripyo.app.domain.model.Book
import com.dodoripyo.app.domain.model.BookUsage
import com.dodoripyo.app.domain.model.ChapterRef
import com.dodoripyo.app.domain.model.SectionDraft
import java.io.File
import java.time.Clock
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BookRepositoryTest : DaoTest() {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val sessions by lazy { SessionRepository(db, Clock.systemUTC(), emptySettings) }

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
        assertEquals(listOf(ChapterRef(1, null)), entry.chapters)

        sessions.replaceItem(entry.id, item(second).id, now = 2_000)
        repository.save(repository.book(second), 0)
        val replaced = requireNotNull(sessions.observeActive().first()).entries.single()
        assertEquals(listOf(ChapterRef(1, "손가락 연습")), replaced.chapters)
    }

    private suspend fun items(bookId: String) = db.practiceItemDao().getByBook(bookId).filter { it.archivedAt == null }

    private suspend fun entry() = requireNotNull(sessions.observeActive().first()).entries.single()

    /** 섹션마다 항목이 하나씩 생기고 번호는 섹션마다 1부터다. */
    @Test
    fun eachSectionBecomesOneItem() = runTest {
        val repository = repository()
        val id = repository.save(
            Book(title = "아르방"),
            0,
            listOf(SectionDraft(name = "롱톤", chapterCount = 3), SectionDraft(name = "립슬러", chapterCount = 2))
        )

        val book = repository.book(id)
        assertEquals(listOf("롱톤", "립슬러"), book.sections.map { it.name })
        assertEquals(listOf(1, 2, 3, 1, 2), book.chapters.map { it.number })
        assertEquals(
            listOf("롱톤 · 아르방", "립슬러 · 아르방"),
            db.practiceItemDao().observeActive().first().map { it.name }
        )
    }

    /** 처음 나누면 첫 섹션이 지금까지의 번호와 항목을 이어받는다. */
    @Test
    fun splittingHandsOverChaptersAndItemToTheFirstSection() = runTest {
        val repository = repository()
        val id = repository.save(Book(title = "아르방"), 2)
        repository.setChapterDone(repository.book(id).chapters[0].id, true)
        val oldItem = item(id).id

        repository.save(
            repository.book(id),
            2,
            listOf(SectionDraft(name = "롱톤", chapterCount = 3), SectionDraft(name = "스케일", chapterCount = 1))
        )

        val sections = repository.book(id).sections
        assertEquals(listOf(true, false, false), sections[0].chapters.map { it.isDone })
        assertEquals(oldItem, items(id).single { it.sectionId == sections[0].id }.id)
        assertEquals(2, items(id).size)
    }

    @Test
    fun removingASectionArchivesItsItemEvenAfterTheBookIsRestored() = runTest {
        val repository = repository()
        val drafts = listOf(SectionDraft(name = "롱톤", chapterCount = 1), SectionDraft(name = "스케일", chapterCount = 1))
        val id = repository.save(Book(title = "아르방"), 0, drafts)
        val kept = repository.book(id).sections[1]

        repository.save(repository.book(id), 0, listOf(SectionDraft(kept.id, "음계", 2)))
        repository.archive(id)
        assertEquals(0, items(id).size)
        repository.unarchive(id)

        assertEquals(listOf("음계 · 아르방"), items(id).map { it.name })
        assertEquals(listOf(kept.id), repository.book(id).sections.map { it.id })
    }

    /** 롱톤 1·3번을 골라 연습하면 번호마다 기록이 남고, 다음에는 완료하지 않은 번호가 그대로 나온다. */
    @Test
    fun severalNumbersAreRecordedSeparatelyAndComeBackNextTime() = runTest {
        val repository = repository()
        val id = repository.save(Book(title = "아르방"), 0, listOf(SectionDraft(name = "롱톤", chapterCount = 5)))
        val chapters = repository.book(id).chapters
        val itemId = items(id).single().id
        db.instrumentDao().insert(instrument())
        sessions.start("instrument", now = 0)
        sessions.addItem(itemId, now = 1_000)
        assertEquals(listOf(1), entry().chapters.map { it.number })

        sessions.setDone(entry().sets.single().id, true, now = 2_000)
        sessions.setChapters(entry().id, setOf(chapters[2].id, chapters[1].id), now = 3_000)
        assertEquals("끝낸 1번은 남는다", listOf(1, 2, 3), entry().chapters.map { it.number })

        sessions.setChapters(entry().id, setOf(chapters[0].id, chapters[2].id), now = 4_000)
        assertEquals(listOf(1, 3), entry().chapters.map { it.number })
        sessions.addSet(entry().id, now = 5_000, chapterId = chapters[0].id)
        assertEquals(listOf(1, 1, 3), entry().sets.map { it.chapter?.number })
        sessions.removeLastSet(entry().id, now = 6_000, chapterId = chapters[0].id)
        sessions.completeAll(entry().id, now = 7_000, chapterId = chapters[2].id)
        sessions.finish(now = 8_000)

        val record = HistoryRepository(db).observeRecords().first().single().items.single()
        assertEquals(listOf(1, 3), record.sets.map { it.chapter?.number })
        assertEquals(listOf(1, 3), sessions.previousRecord(itemId)?.numbers)
        assertEquals(listOf(listOf(1)), sessions.recentRecords(itemId, chapters[2].id).map { it.values })
        assertEquals(emptyList<Any>(), sessions.recentRecords(itemId, chapters[1].id))

        repository.setChapterDone(chapters[0].id, true)
        sessions.start("instrument", now = 10_000)
        sessions.addItem(itemId, now = 11_000)
        assertEquals(listOf(3), entry().chapters.map { it.number })
    }

    /** 연습한 섹션의 기록은 이름과 세트가 남고, 교재에 딸린 나머지는 모두 사라진다. */
    @Test
    fun deletingABookKeepsPastRecordsAndRemovesEverythingElse() = runTest {
        val repository = repository()
        val drafts = listOf(SectionDraft(name = "롱톤", chapterCount = 2), SectionDraft(name = "스케일", chapterCount = 1))
        val id = repository.save(Book(title = "아르방"), 0, drafts)
        val other = repository.save(Book(title = "하농"), 1)
        val practiced = items(id).single { it.name.startsWith("롱톤") }
        db.instrumentDao().insert(instrument())
        db.routineDao().insert(routine())
        db.routineItemDao().insert(routineItem().copy(itemId = practiced.id))
        db.routineItemDao().insert(routineItem().copy(id = "kept", itemId = item(other).id))
        sessions.start("instrument", now = 0)
        sessions.addItem(practiced.id, now = 1_000)
        sessions.setDone(entry().sets.single().id, true, now = 2_000)

        assertEquals(BookUsage(recordCount = 0, isPracticing = true), repository.usage(id))
        assertFalse(repository.delete(id))
        assertNotNull(repository.observeBook(id).first())

        sessions.finish(now = 3_000)
        val before = HistoryRepository(db).observeRecords().first().single()
        assertEquals(BookUsage(recordCount = 1, isPracticing = false), repository.usage(id))
        assertTrue(repository.delete(id))

        assertEquals(listOf(other), repository.observeBooks().first().map { it.id })
        assertEquals(emptyList<Any>(), db.bookDao().getSections(id))
        assertEquals(emptyList<Any>(), db.bookDao().getChapters(id))
        assertEquals(listOf("하농"), db.practiceItemDao().observeActive().first().map { it.name })
        assertEquals(
            setOf(practiced.id, item(other).id),
            db.practiceItemDao().observeAll().first().map {
                it.id
            }.toSet()
        )
        assertEquals(listOf("kept"), db.routineItemDao().observeAll().first().map { it.id })

        val record = HistoryRepository(db).observeRecords().first().single()
        assertEquals(before.activeSeconds, record.activeSeconds)
        val done = record.items.single()
        assertEquals("롱톤 · 아르방", done.name)
        assertEquals(before.items.single().sets.map { it.copy(chapter = null) }, done.sets)
    }

    @Test
    fun archivedBookCanBeDeleted() = runTest {
        val repository = repository()
        val id = repository.save(Book(title = "체르니 30"), 2)
        repository.archive(id)

        assertTrue(repository.delete(id))

        assertEquals(emptyList<Book>(), repository.observeArchivedBooks().first())
        assertEquals(emptyList<Any>(), db.practiceItemDao().observeAll().first())
    }
}
