package com.dodoripyo.app.core.database

import com.dodoripyo.app.core.database.entity.AchievementEntity
import com.dodoripyo.app.core.database.entity.ActiveSessionStateEntity
import com.dodoripyo.app.core.database.entity.BookChapterEntity
import com.dodoripyo.app.core.database.entity.BookEntity
import com.dodoripyo.app.core.database.entity.BpmBasis
import com.dodoripyo.app.core.database.entity.CategoryKind
import com.dodoripyo.app.core.database.entity.ClickSound
import com.dodoripyo.app.core.database.entity.InstrumentEntity
import com.dodoripyo.app.core.database.entity.ItemCategoryEntity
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

fun instrument(id: String = "instrument") =
    InstrumentEntity(id = id, name = "플루트", color = -1, archivedAt = null, updatedAt = 1)

fun song(id: String = "song") = SongEntity(
    id = id,
    title = "왕벌의 비행",
    composer = null,
    memo = null,
    bpm = 90,
    targetBpm = 140,
    beatsPerBar = 4,
    beatUnit = 4,
    bpmBasis = BpmBasis.BEAT,
    subdivision = 1,
    accentFirst = true,
    sound = ClickSound.WOOD,
    instrumentId = null,
    archivedAt = null,
    updatedAt = 1
)

fun songFolder(id: String = "folder") =
    SongFolderEntity(id = id, name = "봄 연주회", memo = null, sortOrder = 0, archivedAt = null, updatedAt = 1)

fun songFolderItem(id: String = "folderItem", folderId: String = "folder", songId: String = "song", order: Int = 0) =
    SongFolderItemEntity(id = id, folderId = folderId, songId = songId, sortOrder = order, updatedAt = 1)

fun book(id: String = "book") = BookEntity(
    id = id,
    title = "체르니 30",
    author = null,
    memo = null,
    instrumentId = null,
    archivedAt = null,
    updatedAt = 1
)

fun bookChapter(id: String = "chapter", number: Int = 1) = BookChapterEntity(
    id = id,
    bookId = "book",
    number = number,
    name = null,
    doneAt = null,
    archivedAt = null,
    updatedAt = 1
)

fun category(id: String = "category") =
    ItemCategoryEntity(id = id, name = "기본기", sortOrder = 0, kind = CategoryKind.CUSTOM, updatedAt = 1)

fun practiceItem(id: String = "item", songId: String? = null) = PracticeItemEntity(
    id = id,
    categoryId = "category",
    name = "롱톤",
    type = PracticeItemType.REPS,
    defaultTargets = listOf(5, 3, 2),
    restSeconds = 60,
    memo = null,
    songId = songId,
    xpPerRep = 1,
    lastBpm = null,
    lastBeats = null,
    lastSubdivision = null,
    lastSound = null,
    archivedAt = null,
    updatedAt = 1
)

fun routine(id: String = "routine") = RoutineEntity(
    id = id,
    name = "아침 기본기",
    folder = null,
    favorite = false,
    instrumentId = null,
    sortOrder = 0,
    archivedAt = null,
    updatedAt = 1
)

fun routineItem(id: String = "routineItem") = RoutineItemEntity(
    id = id,
    routineId = "routine",
    itemId = "item",
    sortOrder = 0,
    targets = listOf(3, 3),
    restSeconds = 30,
    updatedAt = 1
)

fun session(id: String = "session") = PracticeSessionEntity(
    id = id,
    instrumentId = "instrument",
    routineId = null,
    startedAt = 1_000,
    endedAt = null,
    activeSeconds = 0,
    status = SessionStatus.IN_PROGRESS,
    source = SessionSource.LIVE,
    routineCompleted = false,
    memo = null,
    updatedAt = 1
)

fun sessionItem(id: String = "sessionItem") = SessionItemEntity(
    id = id,
    sessionId = "session",
    itemId = "item",
    sortOrder = 0,
    activeSeconds = 0,
    metroBpm = null,
    metroBeats = null,
    metroSubdivision = null,
    memo = null,
    updatedAt = 1
)

fun setLog(id: String = "setLog", index: Int = 0, doneAt: Long? = null) = SetLogEntity(
    id = id,
    sessionItemId = "sessionItem",
    setIndex = index,
    target = 5,
    actual = 5,
    bpm = null,
    doneAt = doneAt,
    updatedAt = 1
)

fun achievement(id: String = "achievement") =
    AchievementEntity(id = id, type = "FIRST_SESSION", refId = null, achievedAt = 1, updatedAt = 1)

fun activeState(index: Int = 0) = ActiveSessionStateEntity(
    id = ActiveSessionStateEntity.SINGLE_ROW_ID,
    sessionId = "session",
    currentItemIndex = index,
    restEndsAt = null,
    pausedAt = null,
    updatedAt = 1
)

/** 세션 관련 테이블이 참조하는 부모 행. */
suspend fun AppDatabase.insertSessionParents() {
    instrumentDao().insert(instrument())
    itemCategoryDao().insert(category())
    practiceItemDao().insert(practiceItem())
}
