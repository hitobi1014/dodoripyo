package com.dodoripyo.app.core.backup

/** id가 겹치지 않고, 다른 행을 가리키는 값이 모두 파일 안에 있는지 확인한다. */
internal fun hasValidReferences(tables: BackupTables): Boolean = with(tables) {
    val idLists = listOf(
        instruments.map { it.id },
        songs.map { it.id },
        songFolders.map { it.id },
        songFolderItems.map { it.id },
        books.map { it.id },
        bookChapters.map { it.id },
        itemCategories.map { it.id },
        practiceItems.map { it.id },
        routines.map { it.id },
        routineItems.map { it.id },
        practiceSessions.map { it.id },
        sessionItems.map { it.id },
        setLogs.map { it.id },
        achievements.map { it.id },
        activeSessionStates.map { it.id }
    )
    if (idLists.any { it.size != it.toSet().size }) return false
    // 곡이나 교재 하나에 연습 항목 하나.
    val linkedSongs = practiceItems.mapNotNull { it.songId }
    if (linkedSongs.size != linkedSongs.toSet().size) return false
    val linkedBooks = practiceItems.mapNotNull { it.bookId }
    if (linkedBooks.size != linkedBooks.toSet().size) return false
    // 한 폴더에 같은 곡은 한 번.
    if (songFolderItems.distinctBy { it.folderId to it.songId }.size != songFolderItems.size) return false
    // 한 교재에 같은 번호의 챕터는 하나.
    if (bookChapters.distinctBy { it.bookId to it.number }.size != bookChapters.size) return false

    val instrumentIds = instruments.map { it.id }.toSet()
    val songIds = songs.map { it.id }.toSet()
    val folderIds = songFolders.map { it.id }.toSet()
    val bookIds = books.map { it.id }.toSet()
    val chapterIds = bookChapters.map { it.id }.toSet()
    val categoryIds = itemCategories.map { it.id }.toSet()
    val itemIds = practiceItems.map { it.id }.toSet()
    val routineIds = routines.map { it.id }.toSet()
    val sessionIds = practiceSessions.map { it.id }.toSet()
    val sessionItemIds = sessionItems.map { it.id }.toSet()

    songs.all { it.instrumentId == null || it.instrumentId in instrumentIds } &&
        songFolderItems.all { it.folderId in folderIds && it.songId in songIds } &&
        books.all { it.instrumentId == null || it.instrumentId in instrumentIds } &&
        bookChapters.all { it.bookId in bookIds } &&
        practiceItems.all {
            it.categoryId in categoryIds && (it.songId == null || it.songId in songIds) &&
                (it.bookId == null || it.bookId in bookIds)
        } &&
        routines.all { it.instrumentId == null || it.instrumentId in instrumentIds } &&
        routineItems.all { it.routineId in routineIds && it.itemId in itemIds } &&
        practiceSessions.all {
            it.instrumentId in instrumentIds && (it.routineId == null || it.routineId in routineIds)
        } &&
        sessionItems.all {
            it.sessionId in sessionIds && it.itemId in itemIds &&
                (it.chapterId == null || it.chapterId in chapterIds)
        } &&
        setLogs.all { it.sessionItemId in sessionItemIds } &&
        activeSessionStates.all { it.sessionId in sessionIds }
}
