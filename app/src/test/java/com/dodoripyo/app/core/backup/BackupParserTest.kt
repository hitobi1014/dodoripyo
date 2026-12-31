package com.dodoripyo.app.core.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupParserTest {
    private val instrument = BackupInstrument("instrument", "플루트", -1, null, 1)
    private val category = BackupItemCategory("category", "기본기", 0, "CUSTOM", 1, null)
    private val item = BackupPracticeItem(
        "item", "category", "롱톤", "REPS", listOf(5), 60, null, null, 1, null, null, null, null, null, 1
    )
    private val session =
        BackupSession("session", "instrument", null, 1, 2, 1, "DONE", "LIVE", false, null, 2)
    private val sessionItem = BackupSessionItem("sessionItem", "session", "item", 0, 1, null, null, null, null, 60, 1)
    private val setLog = BackupSetLog("set", "sessionItem", 0, 5, 5, null, 1, 1)
    private val tables = BackupTables(
        instruments = listOf(instrument),
        songs = emptyList(),
        itemCategories = listOf(category),
        practiceItems = listOf(item),
        routines = emptyList(),
        routineItems = emptyList(),
        practiceSessions = listOf(session),
        sessionItems = listOf(sessionItem),
        setLogs = listOf(setLog),
        achievements = emptyList(),
        activeSessionStates = emptyList()
    )
    private val data = BackupData(
        formatVersion = BackupData.FORMAT_VERSION,
        appVersion = "1.0",
        exportedAt = 1,
        dbSchemaVersion = 4,
        tables = tables,
        settings = BackupSettings(
            null, 440, "LETTER", "CLICK", 1f, "MINT", 10, "LOG", 120, 4, 1, true, 4, "BEAT", null
        )
    )

    private fun json(value: BackupData) = ByteArrayOutputStream().also { BackupJson.write(value, it) }.toString("UTF-8")

    private fun parse(text: String) = parseBackup { ByteArrayInputStream(text.toByteArray()) }

    private fun assertError(error: BackupError, text: String) = assertEquals(ParseResult.Invalid(error), parse(text))

    private fun assertBroken(tables: BackupTables) =
        assertError(BackupError.BROKEN_DATA, json(data.copy(tables = tables)))

    @Test
    fun `정상 파일은 통과한다`() {
        assertEquals(ParseResult.Valid(data), parse(json(data)))
    }

    @Test
    fun `깨진 JSON과 다른 파일은 거부한다`() {
        val text = json(data)

        listOf("", "그냥 글", "[]", "{}", text.dropLast(10), "$text}").forEach {
            assertError(BackupError.INVALID_FORMAT, it)
        }
    }

    @Test
    fun `필수 필드가 빠지면 거부한다`() {
        assertError(BackupError.INVALID_FORMAT, json(data).replace("\"name\":\"플루트\",", ""))
    }

    @Test
    fun `미래 버전 파일은 모양이 달라도 버전으로 거부한다`() {
        val future = BackupData.FORMAT_VERSION + 1
        assertError(BackupError.UNSUPPORTED_VERSION, """{"formatVersion":$future,"something":[1]}""")
        assertError(BackupError.UNSUPPORTED_VERSION, json(data.copy(dbSchemaVersion = 99)))
    }

    @Test
    fun `리듬과 강세가 없는 1 형식 파일도 읽는다`() {
        val names = "rhythm|accents|last(BeatUnit|Rhythm|Accents)|metro(nome)?(BeatUnit|Rhythm|Accents)"
        // metronomeBeatUnit은 1 형식에도 있던 값이지만 null이 아니라서 지워지지 않는다.
        val added = Regex(""","($names)":null""")
        val old = json(data.copy(formatVersion = 1)).replace(added, "")

        // 읽은 데이터는 현재 형식으로 변환된다.
        assertEquals(ParseResult.Valid(data), parse(old))
    }

    @Test
    fun `참조가 깨진 파일은 거부한다`() {
        assertBroken(tables.copy(practiceSessions = emptyList()))
        assertBroken(tables.copy(sessionItems = emptyList()))
        assertBroken(tables.copy(practiceItems = listOf(item.copy(categoryId = "none"))))
        assertBroken(tables.copy(practiceItems = listOf(item.copy(songId = "none"))))
        assertBroken(tables.copy(practiceSessions = listOf(session.copy(instrumentId = "none"))))
    }

    @Test
    fun `교재 참조가 맞으면 통과하고 깨지면 거부한다`() {
        val book = BackupBook("book", "체르니 30")
        val chapter = BackupBookChapter("chapter", "book", 1)
        val good = tables.copy(
            books = listOf(book),
            bookChapters = listOf(chapter),
            practiceItems = listOf(item.copy(bookId = "book")),
            sessionItems = listOf(sessionItem.copy(chapterId = "chapter"))
        )

        assertEquals(ParseResult.Valid(data.copy(tables = good)), parse(json(data.copy(tables = good))))
        assertBroken(good.copy(books = emptyList()))
        assertBroken(good.copy(bookChapters = emptyList()))
        assertBroken(good.copy(bookChapters = listOf(chapter, chapter.copy(id = "same number"))))
        assertBroken(good.copy(books = listOf(book.copy(instrumentId = "none"))))
        assertBroken(good.copy(practiceItems = listOf(item.copy(bookId = "book"), item.copy("i2", bookId = "book"))))
    }

    @Test
    fun `섹션마다 같은 번호와 항목을 둘 수 있고 다른 교재의 섹션은 거부한다`() {
        val chapter = BackupBookChapter("c1", "book", 1, sectionId = "s1")
        val good = tables.copy(
            books = listOf(BackupBook("book", "아르방"), BackupBook("other", "하농")),
            bookSections = listOf(BackupBookSection("s1", "book", "롱톤"), BackupBookSection("s2", "book", "립슬러")),
            bookChapters = listOf(chapter, chapter.copy("c2", sectionId = "s2")),
            practiceItems = listOf(
                item.copy(bookId = "book", sectionId = "s1"),
                item.copy("i2", bookId = "book", sectionId = "s2")
            ),
            setLogs = listOf(setLog.copy(chapterId = "c2"))
        )

        assertEquals(ParseResult.Valid(data.copy(tables = good)), parse(json(data.copy(tables = good))))
        assertBroken(good.copy(setLogs = listOf(setLog.copy(chapterId = "none"))))
        assertBroken(good.copy(bookChapters = good.bookChapters + chapter.copy("c3")))
        assertBroken(good.copy(bookSections = good.bookSections.map { it.copy(bookId = "other") }))
        assertBroken(good.copy(practiceItems = good.practiceItems.map { it.copy(sectionId = "s1") }))
    }

    @Test
    fun `곡 폴더 참조가 맞으면 통과하고 깨지면 거부한다`() {
        val song =
            BackupSong("song", "캐논", null, null, 70, null, 4, 4, "BEAT", 1, true, "CLICK", null, null, 1)
        val folder = BackupSongFolder("folder", "봄 연주회")
        val row = BackupSongFolderItem("row", "folder", "song")
        val good = tables.copy(
            songs = listOf(song),
            songFolders = listOf(folder, folder.copy(id = "autumn")),
            songFolderItems = listOf(row, row.copy(id = "row2", folderId = "autumn"))
        )

        assertEquals(ParseResult.Valid(data.copy(tables = good)), parse(json(data.copy(tables = good))))
        assertBroken(good.copy(songs = emptyList()))
        assertBroken(good.copy(songFolders = listOf(folder)))
        assertBroken(good.copy(songFolderItems = listOf(row, row.copy(id = "same song"))))
    }

    @Test
    fun `메모 참조가 맞으면 통과하고 깨지면 거부한다`() {
        val note = BackupItemNote("note", tables.practiceItems.first().id, null, "느리게", createdAt = 1, updatedAt = 1)
        val written = note.copy(id = "note2", sessionItemId = tables.sessionItems.first().id)

        val good = data.copy(tables = tables.copy(itemNotes = listOf(note, written)))
        assertEquals(ParseResult.Valid(good), parse(json(good)))
        assertBroken(tables.copy(itemNotes = listOf(note.copy(itemId = "none"))))
        assertBroken(tables.copy(itemNotes = listOf(note.copy(sessionItemId = "none"))))
    }

    @Test
    fun `겹치는 id와 모르는 값은 거부한다`() {
        assertBroken(tables.copy(setLogs = listOf(setLog, setLog)))
        assertBroken(tables.copy(practiceSessions = listOf(session.copy(status = "PAUSED"))))
    }

    @Test
    fun `읽지 못하면 알려 준다`() {
        assertEquals(ParseResult.Invalid(BackupError.UNREADABLE), parseBackup { throw IOException() })
    }
}
