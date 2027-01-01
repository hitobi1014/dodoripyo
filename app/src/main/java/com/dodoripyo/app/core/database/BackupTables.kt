package com.dodoripyo.app.core.database

import androidx.room.withTransaction
import com.dodoripyo.app.core.backup.BackupAchievement
import com.dodoripyo.app.core.backup.BackupActiveSession
import com.dodoripyo.app.core.backup.BackupBook
import com.dodoripyo.app.core.backup.BackupBookChapter
import com.dodoripyo.app.core.backup.BackupBookSection
import com.dodoripyo.app.core.backup.BackupInstrument
import com.dodoripyo.app.core.backup.BackupItemCategory
import com.dodoripyo.app.core.backup.BackupItemNote
import com.dodoripyo.app.core.backup.BackupPracticeItem
import com.dodoripyo.app.core.backup.BackupRoutine
import com.dodoripyo.app.core.backup.BackupRoutineItem
import com.dodoripyo.app.core.backup.BackupSession
import com.dodoripyo.app.core.backup.BackupSessionItem
import com.dodoripyo.app.core.backup.BackupSetLog
import com.dodoripyo.app.core.backup.BackupSong
import com.dodoripyo.app.core.backup.BackupSongFolder
import com.dodoripyo.app.core.backup.BackupSongFolderItem
import com.dodoripyo.app.core.backup.BackupTables
import com.dodoripyo.app.core.database.entity.AchievementEntity
import com.dodoripyo.app.core.database.entity.ActiveSessionStateEntity
import com.dodoripyo.app.core.database.entity.BookChapterEntity
import com.dodoripyo.app.core.database.entity.BookEntity
import com.dodoripyo.app.core.database.entity.BookSectionEntity
import com.dodoripyo.app.core.database.entity.BpmBasis
import com.dodoripyo.app.core.database.entity.CategoryKind
import com.dodoripyo.app.core.database.entity.ClickSound
import com.dodoripyo.app.core.database.entity.InstrumentEntity
import com.dodoripyo.app.core.database.entity.ItemCategoryEntity
import com.dodoripyo.app.core.database.entity.ItemNoteEntity
import com.dodoripyo.app.core.database.entity.PracticeItemEntity
import com.dodoripyo.app.core.database.entity.PracticeItemType
import com.dodoripyo.app.core.database.entity.PracticeSessionEntity
import com.dodoripyo.app.core.database.entity.RoutineEntity
import com.dodoripyo.app.core.database.entity.RoutineItemEntity
import com.dodoripyo.app.core.database.entity.SessionItemEntity
import com.dodoripyo.app.core.database.entity.SessionSource
import com.dodoripyo.app.core.database.entity.SessionStatus
import com.dodoripyo.app.core.database.entity.SetLogEntity
import com.dodoripyo.app.core.database.entity.SongEntity
import com.dodoripyo.app.core.database.entity.SongFolderEntity
import com.dodoripyo.app.core.database.entity.SongFolderItemEntity
import com.dodoripyo.app.domain.model.InstrumentKey

/**
 * 모든 테이블을 한 트랜잭션에서 비우고 [tables]로 채운다. 중간에 실패하면 원래 데이터가 남는다.
 * 진행 중인 연습이 있으면 아무것도 바꾸지 않고 false를 돌려준다.
 */
suspend fun AppDatabase.replaceBackupTables(tables: BackupTables): Boolean = withTransaction {
    if (activeSessionStateDao().get() != null) {
        false
    } else {
        val dao = backupDao()
        // 참조하는 쪽부터 지우고, 참조되는 쪽부터 넣는다.
        dao.deleteActiveSessionStates()
        dao.deleteAchievements()
        dao.deleteItemNotes()
        dao.deleteSetLogs()
        dao.deleteSessionItems()
        dao.deletePracticeSessions()
        dao.deleteRoutineItems()
        dao.deleteRoutines()
        dao.deletePracticeItems()
        dao.deleteItemCategories()
        dao.deleteBookChapters()
        dao.deleteBookSections()
        dao.deleteBooks()
        dao.deleteSongFolderItems()
        dao.deleteSongFolders()
        dao.deleteSongs()
        dao.deleteInstruments()
        dao.insertInstruments(tables.instruments.map { it.toEntity() })
        dao.insertSongs(tables.songs.map { it.toEntity() })
        dao.insertSongFolders(tables.songFolders.map { it.toEntity() })
        dao.insertSongFolderItems(tables.songFolderItems.map { it.toEntity() })
        dao.insertBooks(tables.books.map { it.toEntity() })
        dao.insertBookSections(tables.bookSections.map { it.toEntity() })
        dao.insertBookChapters(tables.bookChapters.map { it.toEntity() })
        dao.insertItemCategories(tables.itemCategories.map { it.toEntity() })
        dao.insertPracticeItems(tables.practiceItems.map { it.toEntity() })
        dao.insertRoutines(tables.routines.map { it.toEntity() })
        dao.insertRoutineItems(tables.routineItems.map { it.toEntity() })
        dao.insertPracticeSessions(tables.practiceSessions.map { it.toEntity() })
        dao.insertSessionItems(tables.sessionItems.map { it.toEntity() })
        dao.insertSetLogs(tables.setLogs.map { it.toEntity() })
        dao.insertItemNotes(tables.itemNotes.map { it.toEntity() })
        dao.insertAchievements(tables.achievements.map { it.toEntity() })
        dao.insertActiveSessionStates(tables.activeSessionStates.map { it.toEntity() })
        true
    }
}

/** DB의 enum 이름이 아닌 값이 있으면 false. 그런 값이 들어가면 읽을 때 앱이 죽는다. */
fun hasKnownValues(tables: BackupTables): Boolean = try {
    tables.instruments.forEach { it.toEntity() }
    tables.songs.forEach { it.toEntity() }
    tables.books.forEach { it.toEntity() }
    tables.bookSections.forEach { it.toEntity() }
    tables.bookChapters.forEach { it.toEntity() }
    tables.itemCategories.forEach { it.toEntity() }
    tables.practiceItems.forEach { it.toEntity() }
    tables.routines.forEach { it.toEntity() }
    tables.routineItems.forEach { it.toEntity() }
    tables.practiceSessions.forEach { it.toEntity() }
    tables.sessionItems.forEach { it.toEntity() }
    tables.setLogs.forEach { it.toEntity() }
    tables.itemNotes.forEach { it.toEntity() }
    tables.achievements.forEach { it.toEntity() }
    tables.activeSessionStates.forEach { it.toEntity() }
    true
} catch (e: IllegalArgumentException) {
    false
}

/** 모든 테이블을 한 트랜잭션에서 읽어 서로 어긋나지 않게 한다. */
suspend fun AppDatabase.readBackupTables(): BackupTables = withTransaction {
    val dao = backupDao()
    BackupTables(
        instruments = dao.getInstruments().map { it.toBackup() },
        songs = dao.getSongs().map { it.toBackup() },
        itemCategories = dao.getItemCategories().map { it.toBackup() },
        practiceItems = dao.getPracticeItems().map { it.toBackup() },
        routines = dao.getRoutines().map { it.toBackup() },
        routineItems = dao.getRoutineItems().map { it.toBackup() },
        practiceSessions = dao.getPracticeSessions().map { it.toBackup() },
        sessionItems = dao.getSessionItems().map { it.toBackup() },
        setLogs = dao.getSetLogs().map { it.toBackup() },
        achievements = dao.getAchievements().map { it.toBackup() },
        activeSessionStates = dao.getActiveSessionStates().map { it.toBackup() },
        books = dao.getBooks().map { it.toBackup() },
        bookChapters = dao.getBookChapters().map { it.toBackup() },
        songFolders = dao.getSongFolders().map { it.toBackup() },
        songFolderItems = dao.getSongFolderItems().map { it.toBackup() },
        bookSections = dao.getBookSections().map { it.toBackup() },
        itemNotes = dao.getItemNotes().map { it.toBackup() }
    )
}

internal fun InstrumentEntity.toBackup() = BackupInstrument(
    id = id,
    name = name,
    color = color,
    archivedAt = archivedAt,
    updatedAt = updatedAt,
    key = key?.name
)

internal fun SongEntity.toBackup() = BackupSong(
    id = id,
    title = title,
    composer = composer,
    memo = memo,
    bpm = bpm,
    targetBpm = targetBpm,
    beatsPerBar = beatsPerBar,
    beatUnit = beatUnit,
    bpmBasis = bpmBasis.name,
    subdivision = subdivision,
    accentFirst = accentFirst,
    rhythm = rhythm,
    accents = accents,
    favorite = favorite,
    sections = sections,
    sound = sound.name,
    instrumentId = instrumentId,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

internal fun SongFolderEntity.toBackup() = BackupSongFolder(
    id = id,
    name = name,
    memo = memo,
    sortOrder = sortOrder,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

internal fun SongFolderItemEntity.toBackup() = BackupSongFolderItem(
    id = id,
    folderId = folderId,
    songId = songId,
    sortOrder = sortOrder,
    updatedAt = updatedAt
)

internal fun BookEntity.toBackup() = BackupBook(
    id = id,
    title = title,
    author = author,
    memo = memo,
    instrumentId = instrumentId,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

internal fun BookSectionEntity.toBackup() = BackupBookSection(
    id = id,
    bookId = bookId,
    name = name,
    sortOrder = sortOrder,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

internal fun BookChapterEntity.toBackup() = BackupBookChapter(
    id = id,
    bookId = bookId,
    number = number,
    name = name,
    doneAt = doneAt,
    archivedAt = archivedAt,
    updatedAt = updatedAt,
    sectionId = sectionId
)

internal fun ItemCategoryEntity.toBackup() = BackupItemCategory(
    id = id,
    name = name,
    sortOrder = sortOrder,
    kind = kind.name,
    updatedAt = updatedAt,
    archivedAt = archivedAt
)

internal fun PracticeItemEntity.toBackup() = BackupPracticeItem(
    id = id,
    categoryId = categoryId,
    name = name,
    type = type.name,
    defaultTargets = defaultTargets,
    restSeconds = restSeconds,
    memo = memo,
    songId = songId,
    bookId = bookId,
    sectionId = sectionId,
    xpPerRep = xpPerRep,
    lastBpm = lastBpm,
    lastBeats = lastBeats,
    lastSubdivision = lastSubdivision,
    lastBeatUnit = lastBeatUnit,
    lastRhythm = lastRhythm,
    lastAccents = lastAccents,
    lastSound = lastSound?.name,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

internal fun RoutineEntity.toBackup() = BackupRoutine(
    id = id,
    name = name,
    folder = folder,
    favorite = favorite,
    instrumentId = instrumentId,
    sortOrder = sortOrder,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

internal fun RoutineItemEntity.toBackup() = BackupRoutineItem(
    id = id,
    routineId = routineId,
    itemId = itemId,
    sortOrder = sortOrder,
    targets = targets,
    restSeconds = restSeconds,
    updatedAt = updatedAt
)

internal fun PracticeSessionEntity.toBackup() = BackupSession(
    id = id,
    instrumentId = instrumentId,
    routineId = routineId,
    startedAt = startedAt,
    endedAt = endedAt,
    activeSeconds = activeSeconds,
    status = status.name,
    source = source.name,
    routineCompleted = routineCompleted,
    memo = memo,
    updatedAt = updatedAt
)

internal fun SessionItemEntity.toBackup() = BackupSessionItem(
    id = id,
    sessionId = sessionId,
    itemId = itemId,
    sortOrder = sortOrder,
    activeSeconds = activeSeconds,
    metroBpm = metroBpm,
    metroBeats = metroBeats,
    metroSubdivision = metroSubdivision,
    metroBeatUnit = metroBeatUnit,
    metroRhythm = metroRhythm,
    metroAccents = metroAccents,
    chapterId = chapterId,
    memo = memo,
    restSeconds = restSeconds,
    updatedAt = updatedAt
)

internal fun SetLogEntity.toBackup() = BackupSetLog(
    id = id,
    sessionItemId = sessionItemId,
    setIndex = setIndex,
    target = target,
    actual = actual,
    bpm = bpm,
    doneAt = doneAt,
    updatedAt = updatedAt,
    timerRemainingMs = timerRemainingMs,
    chapterId = chapterId
)

internal fun AchievementEntity.toBackup() = BackupAchievement(
    id = id,
    type = type,
    refId = refId,
    achievedAt = achievedAt,
    updatedAt = updatedAt
)

internal fun ActiveSessionStateEntity.toBackup() = BackupActiveSession(
    id = id,
    sessionId = sessionId,
    currentItemIndex = currentItemIndex,
    restEndsAt = restEndsAt,
    pausedAt = pausedAt,
    pausedTotalMs = pausedTotalMs,
    itemStartedAt = itemStartedAt,
    setTimerSetId = setTimerSetId,
    setTimerEndsAt = setTimerEndsAt,
    updatedAt = updatedAt
)

private fun BackupInstrument.toEntity() = InstrumentEntity(
    id = id,
    name = name,
    color = color,
    archivedAt = archivedAt,
    updatedAt = updatedAt,
    key = InstrumentKey.entries.firstOrNull { it.name == key }
)

private fun BackupSong.toEntity() = SongEntity(
    id = id,
    title = title,
    composer = composer,
    memo = memo,
    bpm = bpm,
    targetBpm = targetBpm,
    beatsPerBar = beatsPerBar,
    beatUnit = beatUnit,
    bpmBasis = enumValueOf<BpmBasis>(bpmBasis),
    subdivision = subdivision,
    accentFirst = accentFirst,
    rhythm = rhythm,
    accents = accents,
    favorite = favorite,
    sections = sections,
    sound = enumValueOf<ClickSound>(sound),
    instrumentId = instrumentId,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

private fun BackupSongFolder.toEntity() = SongFolderEntity(
    id = id,
    name = name,
    memo = memo,
    sortOrder = sortOrder,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

private fun BackupSongFolderItem.toEntity() = SongFolderItemEntity(
    id = id,
    folderId = folderId,
    songId = songId,
    sortOrder = sortOrder,
    updatedAt = updatedAt
)

private fun BackupBook.toEntity() = BookEntity(
    id = id,
    title = title,
    author = author,
    memo = memo,
    instrumentId = instrumentId,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

private fun BackupBookSection.toEntity() = BookSectionEntity(
    id = id,
    bookId = bookId,
    name = name,
    sortOrder = sortOrder,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

private fun BackupBookChapter.toEntity() = BookChapterEntity(
    id = id,
    bookId = bookId,
    number = number,
    name = name,
    doneAt = doneAt,
    archivedAt = archivedAt,
    updatedAt = updatedAt,
    sectionId = sectionId
)

private fun BackupItemCategory.toEntity() = ItemCategoryEntity(
    id = id,
    name = name,
    sortOrder = sortOrder,
    kind = enumValueOf<CategoryKind>(kind),
    updatedAt = updatedAt,
    archivedAt = archivedAt
)

private fun BackupPracticeItem.toEntity() = PracticeItemEntity(
    id = id,
    categoryId = categoryId,
    name = name,
    type = enumValueOf<PracticeItemType>(type),
    defaultTargets = defaultTargets,
    restSeconds = restSeconds,
    memo = memo,
    songId = songId,
    bookId = bookId,
    sectionId = sectionId,
    xpPerRep = xpPerRep,
    lastBpm = lastBpm,
    lastBeats = lastBeats,
    lastSubdivision = lastSubdivision,
    lastBeatUnit = lastBeatUnit,
    lastRhythm = lastRhythm,
    lastAccents = lastAccents,
    lastSound = lastSound?.let { enumValueOf<ClickSound>(it) },
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

private fun BackupRoutine.toEntity() = RoutineEntity(
    id = id,
    name = name,
    folder = folder,
    favorite = favorite,
    instrumentId = instrumentId,
    sortOrder = sortOrder,
    archivedAt = archivedAt,
    updatedAt = updatedAt
)

private fun BackupRoutineItem.toEntity() = RoutineItemEntity(
    id = id,
    routineId = routineId,
    itemId = itemId,
    sortOrder = sortOrder,
    targets = targets,
    restSeconds = restSeconds,
    updatedAt = updatedAt
)

private fun BackupSession.toEntity() = PracticeSessionEntity(
    id = id,
    instrumentId = instrumentId,
    routineId = routineId,
    startedAt = startedAt,
    endedAt = endedAt,
    activeSeconds = activeSeconds,
    status = enumValueOf<SessionStatus>(status),
    source = enumValueOf<SessionSource>(source),
    routineCompleted = routineCompleted,
    memo = memo,
    updatedAt = updatedAt
)

private fun BackupSessionItem.toEntity() = SessionItemEntity(
    id = id,
    sessionId = sessionId,
    itemId = itemId,
    sortOrder = sortOrder,
    activeSeconds = activeSeconds,
    metroBpm = metroBpm,
    metroBeats = metroBeats,
    metroSubdivision = metroSubdivision,
    metroBeatUnit = metroBeatUnit,
    metroRhythm = metroRhythm,
    metroAccents = metroAccents,
    chapterId = chapterId,
    memo = memo,
    restSeconds = restSeconds,
    updatedAt = updatedAt
)

private fun BackupSetLog.toEntity() = SetLogEntity(
    id = id,
    sessionItemId = sessionItemId,
    setIndex = setIndex,
    target = target,
    actual = actual,
    bpm = bpm,
    doneAt = doneAt,
    updatedAt = updatedAt,
    timerRemainingMs = timerRemainingMs,
    chapterId = chapterId
)

private fun BackupAchievement.toEntity() = AchievementEntity(
    id = id,
    type = type,
    refId = refId,
    achievedAt = achievedAt,
    updatedAt = updatedAt
)

private fun BackupActiveSession.toEntity() = ActiveSessionStateEntity(
    id = id,
    sessionId = sessionId,
    currentItemIndex = currentItemIndex,
    restEndsAt = restEndsAt,
    pausedAt = pausedAt,
    pausedTotalMs = pausedTotalMs,
    itemStartedAt = itemStartedAt,
    setTimerSetId = setTimerSetId,
    setTimerEndsAt = setTimerEndsAt,
    updatedAt = updatedAt
)

private fun ItemNoteEntity.toBackup() = BackupItemNote(
    id = id,
    itemId = itemId,
    sessionItemId = sessionItemId,
    body = body,
    createdAt = createdAt,
    pinnedAt = pinnedAt,
    updatedAt = updatedAt
)

private fun BackupItemNote.toEntity() = ItemNoteEntity(
    id = id,
    itemId = itemId,
    sessionItemId = sessionItemId,
    body = body,
    createdAt = createdAt,
    pinnedAt = pinnedAt,
    updatedAt = updatedAt
)
