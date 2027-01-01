package com.dodoripyo.app.core.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupJsonTest {
    private val data = BackupData(
        formatVersion = BackupData.FORMAT_VERSION,
        appVersion = "1.0",
        exportedAt = 1_700_000_000_000,
        dbSchemaVersion = 4,
        tables = BackupTables(
            instruments = listOf(
                BackupInstrument(
                    id = "id",
                    name = "name",
                    color = 7,
                    archivedAt = 1_700_000_000_000,
                    updatedAt = 1_700_000_000_000,
                    key = "B_FLAT"
                )
            ),
            songs = listOf(
                BackupSong(
                    id = "id",
                    title = "title",
                    composer = "composer",
                    memo = "memo",
                    bpm = 7,
                    targetBpm = 7,
                    beatsPerBar = 7,
                    beatUnit = 7,
                    bpmBasis = "NAME",
                    subdivision = 7,
                    accentFirst = true,
                    sound = "NAME",
                    favorite = true,
                    instrumentId = "instrumentId",
                    archivedAt = 1_700_000_000_000,
                    updatedAt = 1_700_000_000_000
                )
            ),
            itemCategories = listOf(
                BackupItemCategory(
                    id = "id",
                    name = "name",
                    sortOrder = 7,
                    kind = "NAME",
                    updatedAt = 1_700_000_000_000,
                    archivedAt = 1_700_000_000_000
                )
            ),
            practiceItems = listOf(
                BackupPracticeItem(
                    id = "id", categoryId = "categoryId", name = "name", type = "NAME",
                    defaultTargets = listOf(
                        5,
                        3,
                        2
                    ),
                    restSeconds = 7,
                    memo = "memo",
                    songId = "songId",
                    xpPerRep = 7,
                    lastBpm = 7,
                    lastBeats = 7,
                    lastSubdivision = 7,
                    lastSound = "NAME",
                    archivedAt = 1_700_000_000_000,
                    updatedAt = 1_700_000_000_000
                )
            ),
            routines = listOf(
                BackupRoutine(
                    id = "id",
                    name = "name",
                    folder = "folder",
                    favorite = true,
                    instrumentId = "instrumentId",
                    sortOrder = 7,
                    archivedAt = 1_700_000_000_000,
                    updatedAt = 1_700_000_000_000
                )
            ),
            routineItems = listOf(
                BackupRoutineItem(
                    id = "id",
                    routineId = "routineId",
                    itemId = "itemId",
                    sortOrder = 7,
                    targets = listOf(5, 3, 2),
                    restSeconds = 7,
                    updatedAt = 1_700_000_000_000
                )
            ),
            practiceSessions = listOf(
                BackupSession(
                    id = "id",
                    instrumentId = "instrumentId",
                    routineId = "routineId",
                    startedAt = 1_700_000_000_000,
                    endedAt = 1_700_000_000_000,
                    activeSeconds = 7,
                    status = "NAME",
                    source = "NAME",
                    routineCompleted = true,
                    memo = "memo",
                    updatedAt = 1_700_000_000_000
                )
            ),
            sessionItems = listOf(
                BackupSessionItem(
                    id = "id",
                    sessionId = "sessionId",
                    itemId = "itemId",
                    sortOrder = 7,
                    activeSeconds = 7,
                    metroBpm = 7,
                    metroBeats = 7,
                    metroSubdivision = 7,
                    memo = "memo",
                    restSeconds = 7,
                    updatedAt = 1_700_000_000_000
                )
            ),
            setLogs = listOf(
                BackupSetLog(
                    id = "id",
                    sessionItemId = "sessionItemId",
                    setIndex = 7,
                    target = 7,
                    actual = 7,
                    bpm = 7,
                    doneAt = 1_700_000_000_000,
                    updatedAt = 1_700_000_000_000,
                    timerRemainingMs = 1_700_000_000_000,
                    chapterId = "chapterId"
                )
            ),
            achievements = listOf(
                BackupAchievement(
                    id = "id",
                    type = "type",
                    refId = "refId",
                    achievedAt = 1_700_000_000_000,
                    updatedAt = 1_700_000_000_000
                )
            ),
            activeSessionStates = listOf(
                BackupActiveSession(
                    id = "id",
                    sessionId = "sessionId",
                    currentItemIndex = 7,
                    restEndsAt = 1_700_000_000_000,
                    pausedAt = 1_700_000_000_000,
                    pausedTotalMs = 1_700_000_000_000,
                    itemStartedAt = 1_700_000_000_000,
                    setTimerSetId = "setTimerSetId",
                    setTimerEndsAt = 1_700_000_000_000,
                    updatedAt = 1_700_000_000_000
                )
            ),
            books = listOf(BackupBook("id", "title", "author", "memo", "instrumentId", 7, 7)),
            bookChapters = listOf(BackupBookChapter("id", "bookId", 7, "name", 7, 7, 7, "sectionId")),
            songFolders = listOf(BackupSongFolder("id", "name", "memo", 7, 7, 7)),
            songFolderItems = listOf(BackupSongFolderItem("id", "folderId", "songId", 7, 7)),
            bookSections = listOf(BackupBookSection("id", "bookId", "name", 7, 7, 7)),
            itemNotes = listOf(BackupItemNote("id", "itemId", "sessionItemId", "body", 7, 7, 7))
        ),
        settings = BackupSettings(
            defaultInstrumentId = null,
            a4Hz = 442,
            noteNaming = "SOLFEGE",
            defaultSound = "WOOD",
            volume = 0.5f,
            accentColor = "CORAL",
            streakMinMinutes = 20,
            lastTab = "TUNER",
            metronomeBpm = 96,
            metronomeBeatsPerBar = 6,
            metronomeSubdivision = 2,
            metronomeAccentFirst = false,
            metronomeBeatUnit = 8,
            metronomeBpmBasis = "DOTTED",
            metronomeSongId = "song",
            homeIcon = "HARP",
            tunerKey = "B_FLAT",
            sessionTunerOn = true,
            reminder = BackupReminder(on = true, minuteOfDay = 1170, days = listOf(1, 3))
        )
    )

    private fun write(): String = ByteArrayOutputStream().also { BackupJson.write(data, it) }.toString("UTF-8")

    @Test
    fun `쓴 파일을 다시 읽으면 같다`() {
        assertEquals(data, BackupJson.read(ByteArrayInputStream(write().toByteArray())))
    }

    @Test
    fun `파일에 버전과 설정과 테이블 17개가 모두 있다`() {
        val json = write()

        val keys = listOf("formatVersion", "appVersion", "exportedAt", "dbSchemaVersion", "tables", "settings") +
            listOf(
                "instruments", "songs", "itemCategories", "practiceItems", "routines", "routineItems",
                "practiceSessions", "sessionItems", "setLogs", "achievements", "activeSessionStates", "books",
                "bookChapters", "songFolders", "songFolderItems", "bookSections", "itemNotes"
            )
        keys.forEach { assertTrue(it, json.contains("\"$it\":")) }
        assertTrue(json.startsWith("{\"formatVersion\":${BackupData.FORMAT_VERSION},"))
    }

    @Test
    fun `파일 이름에 날짜와 시각을 넣는다`() {
        val name = backupFileName(LocalDateTime.of(2026, 12, 4, 9, 5))

        assertEquals("dodoripyo-backup-20261204-0905.json", name)
    }
}
