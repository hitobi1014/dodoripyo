package com.dodoripyo.app.data.repository

import androidx.room.withTransaction
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.entity.BookChapterEntity
import com.dodoripyo.app.core.database.entity.BookEntity
import com.dodoripyo.app.core.database.entity.BookSectionEntity
import com.dodoripyo.app.core.database.entity.PracticeItemEntity
import com.dodoripyo.app.core.database.entity.PracticeItemType
import com.dodoripyo.app.core.database.entity.SessionStatus
import com.dodoripyo.app.domain.model.Book
import com.dodoripyo.app.domain.model.BookChapter
import com.dodoripyo.app.domain.model.BookSection
import com.dodoripyo.app.domain.model.BookUsage
import com.dodoripyo.app.domain.model.SectionDraft
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/**
 * 교재 저장소. 교재를 만들면 교재 카테고리의 연습 항목이 하나 생기고, 섹션으로 나누면 섹션마다 하나씩 생긴다.
 * 제목·섹션 이름 변경, 보관, 보관 취소도 그 항목에 같이 반영한다.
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

    fun observeBook(id: String): Flow<Book?> = combine(
        bookDao.observeById(id),
        bookDao.observeAllSections(),
        bookDao.observeAllChapters()
    ) { book, sections, chapters ->
        book?.toBook(sections.filter { it.bookId == id }, chapters.filter { it.bookId == id })
    }

    /**
     * 새 교재면 만들고 아니면 고친다. 챕터는 1번부터 [chapterCount]개가 되게 맞춘다.
     * 줄어든 챕터는 보관하고, 다시 늘리면 이름과 완료 상태까지 되살린다. 저장한 교재의 id를 돌려준다.
     *
     * [sections]가 있으면 섹션으로 나눈 교재다. [chapterCount] 대신 섹션마다의 수를 쓴다.
     * 나누지 않던 교재를 처음 나누면 첫 섹션이 지금까지의 챕터, 연습 항목, 기록을 이어받는다.
     */
    suspend fun save(book: Book, chapterCount: Int, sections: List<SectionDraft> = emptyList()): String =
        database.withTransaction {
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
            syncSections(entity, sections, now)
            if (sections.isEmpty()) {
                resizeChapters(entity.id, null, chapterCount, now)
                syncPracticeItem(entity, null, now)
            }
            entity.id
        }

    suspend fun archive(id: String) = setArchivedAt(id, isArchived = true)

    suspend fun unarchive(id: String) = setArchivedAt(id, isArchived = false)

    /** 지우기 전에 알려 줄, 이 교재로 연습한 기록. */
    suspend fun usage(id: String) = BookUsage(bookDao.countSessions(id, SessionStatus.DONE), isPracticing(id))

    /**
     * 교재를 되돌릴 수 없게 지운다. 연습 기록은 다른 항목과 섞여 있어 시간과 세트를 그대로 남긴다.
     * 지금 연습 중인 교재면 지우지 않고 false를 돌려준다.
     */
    suspend fun delete(id: String): Boolean = database.withTransaction {
        if (isPracticing(id)) return@withTransaction false
        bookDao.delete(id, System.currentTimeMillis())
        true
    }

    private suspend fun isPracticing(id: String): Boolean = bookDao.countSessions(id, SessionStatus.IN_PROGRESS) > 0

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
        // 뺀 섹션의 항목은 교재를 되돌려도 보관한 채로 둔다.
        val removed = bookDao.getSections(id).filter { it.archivedAt != null }.map { it.id }.toSet()
        itemDao.getByBook(id).filter { it.sectionId !in removed }.forEach { item ->
            if (isArchived) itemDao.archive(item.id, now) else itemDao.unarchive(item.id, now)
        }
    }

    /** 섹션을 [drafts]와 같게 맞춘다. 빠진 섹션은 그 연습 항목과 함께 보관한다. */
    private suspend fun syncSections(book: BookEntity, drafts: List<SectionDraft>, now: Long) {
        val existing = bookDao.getSections(book.id).filter { it.archivedAt == null }
        val keptIds = drafts.mapNotNull { it.id }.toSet()
        existing.filter { it.id !in keptIds }.forEach { section ->
            bookDao.updateSection(section.copy(archivedAt = now, updatedAt = now))
            itemDao.getByBook(book.id).filter { it.sectionId == section.id && it.archivedAt == null }
                .forEach { itemDao.archive(it.id, now) }
        }
        drafts.forEachIndexed { index, draft ->
            val old = existing.firstOrNull { it.id == draft.id }
            val section = BookSectionEntity(
                id = old?.id ?: UUID.randomUUID().toString(),
                bookId = book.id,
                name = draft.name.trim(),
                sortOrder = index,
                archivedAt = null,
                updatedAt = now
            )
            if (old == null) bookDao.insertSection(section) else bookDao.updateSection(section)
            if (existing.isEmpty() && index == 0) handOver(book.id, section.id, now)
            resizeChapters(book.id, section.id, draft.chapterCount, now)
            syncPracticeItem(book, section, now)
        }
    }

    /** 나누지 않았을 때의 챕터와 연습 항목을 [sectionId] 섹션으로 옮긴다. */
    private suspend fun handOver(bookId: String, sectionId: String, now: Long) {
        val chapters = bookDao.getChapters(bookId).filter { it.sectionId == null }
        bookDao.updateChapters(chapters.map { it.copy(sectionId = sectionId, updatedAt = now) })
        itemDao.observeByBookId(bookId).first()?.let {
            itemDao.update(it.copy(sectionId = sectionId, updatedAt = now))
        }
    }

    private suspend fun resizeChapters(bookId: String, sectionId: String?, count: Int, now: Long) {
        val existing = bookDao.getChapters(bookId).filter { it.sectionId == sectionId }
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
                BookChapterEntity(UUID.randomUUID().toString(), bookId, number, null, null, null, now, sectionId)
            }
        )
    }

    private suspend fun syncPracticeItem(book: BookEntity, section: BookSectionEntity?, now: Long) {
        val item = itemDao.getByBook(book.id).firstOrNull { it.sectionId == section?.id }
        // 목록에서 잘려도 어느 섹션인지 보이게 섹션 이름을 앞에 둔다.
        val name = if (section == null) book.title else "${section.name} · ${book.title}"
        if (item != null) {
            if (item.name != name) itemDao.update(item.copy(name = name, updatedAt = now))
            return
        }
        itemDao.insert(
            PracticeItemEntity(
                id = UUID.randomUUID().toString(),
                categoryId = defaultData.ensureBookCategory(),
                name = name,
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
                bookId = book.id,
                sectionId = section?.id
            )
        )
    }

    private fun withChapters(books: Flow<List<BookEntity>>): Flow<List<Book>> =
        combine(books, bookDao.observeAllSections(), bookDao.observeAllChapters()) { list, sections, chapters ->
            val sectionsByBook = sections.groupBy { it.bookId }
            val chaptersByBook = chapters.groupBy { it.bookId }
            list.map { it.toBook(sectionsByBook[it.id].orEmpty(), chaptersByBook[it.id].orEmpty()) }
        }

    private fun BookEntity.toBook(sectionRows: List<BookSectionEntity>, chapterRows: List<BookChapterEntity>): Book {
        val bySection = chapterRows.filter { it.archivedAt == null }.groupBy { it.sectionId }
            .mapValues { (_, rows) -> rows.map { BookChapter(it.id, it.number, it.name, it.doneAt) } }
        val sections = sectionRows.filter { it.archivedAt == null }
            .map { BookSection(it.id, it.name, bySection[it.id].orEmpty()) }
        return Book(
            id = id,
            title = title,
            author = author,
            memo = memo,
            instrumentId = instrumentId,
            chapters = if (sections.isEmpty()) bySection[null].orEmpty() else sections.flatMap { it.chapters },
            updatedAt = updatedAt,
            archivedAt = archivedAt,
            sections = sections
        )
    }

    private companion object {
        const val DEFAULT_REST_SECONDS = 60
    }
}
