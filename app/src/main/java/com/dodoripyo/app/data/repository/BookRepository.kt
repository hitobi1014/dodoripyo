package com.dodoripyo.app.data.repository

import androidx.room.withTransaction
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.BookChapterEntity
import com.dodoripyo.app.core.database.entity.BookEntity
import com.dodoripyo.app.core.database.entity.PracticeItemEntity
import com.dodoripyo.app.core.database.entity.PracticeItemType
import com.dodoripyo.app.domain.model.Book
import com.dodoripyo.app.domain.model.BookChapter
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/**
 * 교재 저장소. 교재를 만들면 교재 카테고리의 연습 항목이 하나 생기고,
 * 제목 변경·보관·보관 취소도 그 항목에 같이 반영한다.
 */
class BookRepository @Inject constructor(
    private val database: AppDatabase,
    private val defaultData: DefaultDataInitializer
) {
    private val bookDao = database.bookDao()
    private val itemDao = database.practiceItemDao()

    /** 보관하지 않은 교재. */
    fun observeBooks(): Flow<List<Book>> = withChapters(bookDao.observeActive())

    fun observeArchivedBooks(): Flow<List<Book>> = withChapters(bookDao.observeArchived())

    fun observeBook(id: String): Flow<Book?> =
        combine(bookDao.observeById(id), bookDao.observeAllChapters()) { book, chapters ->
            book?.toBook(chapters.filter { it.bookId == id })
        }

    /**
     * 새 교재면 만들고 아니면 고친다. 챕터는 1번부터 [chapterCount]개가 되게 맞춘다.
     * 줄어든 챕터는 보관하고, 다시 늘리면 이름과 완료 상태까지 되살린다. 저장한 교재의 id를 돌려준다.
     */
    suspend fun save(book: Book, chapterCount: Int): String = database.withTransaction {
        val now = System.currentTimeMillis()
        val isNew = book.id.isEmpty()
        val entity = BookEntity(
            id = if (isNew) UUID.randomUUID().toString() else book.id,
            title = book.title.trim(),
            author = book.author?.trim()?.ifEmpty { null },
            memo = book.memo?.trim()?.ifEmpty { null },
            instrumentId = book.instrumentId,
            archivedAt = book.archivedAt,
            updatedAt = now
        )
        if (isNew) bookDao.insert(entity) else bookDao.update(entity)
        resizeChapters(entity.id, chapterCount, now)
        syncPracticeItem(entity, now)
        entity.id
    }

    suspend fun archive(id: String) = setArchivedAt(id, isArchived = true)

    suspend fun unarchive(id: String) = setArchivedAt(id, isArchived = false)

    suspend fun setChapterDone(chapterId: String, isDone: Boolean) = updateChapter(chapterId) { chapter, now ->
        chapter.copy(doneAt = if (isDone) chapter.doneAt ?: now else null)
    }

    /** 빈 이름이면 번호로 보여 준다. */
    suspend fun renameChapter(chapterId: String, name: String) = updateChapter(chapterId) { chapter, _ ->
        chapter.copy(name = name.trim().ifEmpty { null })
    }

    private suspend fun updateChapter(
        chapterId: String,
        change: (chapter: BookChapterEntity, now: Long) -> BookChapterEntity
    ) = database.withTransaction {
        val chapter = bookDao.getChapter(chapterId) ?: return@withTransaction
        val now = System.currentTimeMillis()
        bookDao.updateChapters(listOf(change(chapter, now).copy(updatedAt = now)))
    }

    private suspend fun setArchivedAt(id: String, isArchived: Boolean) = database.withTransaction {
        val book = bookDao.observeById(id).first() ?: return@withTransaction
        val now = System.currentTimeMillis()
        bookDao.update(book.copy(archivedAt = now.takeIf { isArchived }, updatedAt = now))
        val item = itemDao.observeByBookId(id).first() ?: return@withTransaction
        if (isArchived) itemDao.archive(item.id, now) else itemDao.unarchive(item.id, now)
    }

    private suspend fun resizeChapters(bookId: String, count: Int, now: Long) {
        val existing = bookDao.getChapters(bookId)
        val changed = existing.mapNotNull { chapter ->
            val isKept = chapter.number <= count
            when {
                isKept && chapter.archivedAt != null -> chapter.copy(archivedAt = null, updatedAt = now)
                !isKept && chapter.archivedAt == null -> chapter.copy(archivedAt = now, updatedAt = now)
                else -> null
            }
        }
        bookDao.updateChapters(changed)
        val numbers = existing.map { it.number }.toSet()
        bookDao.insertChapters(
            (1..count).filterNot { it in numbers }.map { number ->
                BookChapterEntity(UUID.randomUUID().toString(), bookId, number, null, null, null, now)
            }
        )
    }

    private suspend fun syncPracticeItem(book: BookEntity, now: Long) {
        val item = itemDao.observeByBookId(book.id).first()
        if (item != null) {
            if (item.name != book.title) itemDao.update(item.copy(name = book.title, updatedAt = now))
            return
        }
        itemDao.insert(
            PracticeItemEntity(
                id = UUID.randomUUID().toString(),
                categoryId = defaultData.ensureBookCategory(),
                name = book.title,
                type = PracticeItemType.REPS,
                defaultTargets = listOf(1),
                restSeconds = DEFAULT_REST_SECONDS,
                memo = null,
                songId = null,
                xpPerRep = 1,
                lastBpm = null,
                lastBeats = null,
                lastSubdivision = null,
                lastSound = null,
                archivedAt = book.archivedAt,
                updatedAt = now,
                bookId = book.id
            )
        )
    }

    private fun withChapters(books: Flow<List<BookEntity>>): Flow<List<Book>> =
        combine(books, bookDao.observeAllChapters()) { list, chapters ->
            val byBook = chapters.groupBy { it.bookId }
            list.map { it.toBook(byBook[it.id].orEmpty()) }
        }

    private fun BookEntity.toBook(chapters: List<BookChapterEntity>) = Book(
        id = id,
        title = title,
        author = author,
        memo = memo,
        instrumentId = instrumentId,
        chapters = chapters.filter { it.archivedAt == null }.map { BookChapter(it.id, it.number, it.name, it.doneAt) },
        updatedAt = updatedAt,
        archivedAt = archivedAt
    )

    private companion object {
        const val DEFAULT_REST_SECONDS = 60
    }
}
