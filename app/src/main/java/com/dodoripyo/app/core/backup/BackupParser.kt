package com.dodoripyo.app.core.backup

import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.hasKnownValues
import java.io.IOException
import java.io.InputStream
import kotlinx.serialization.SerializationException

enum class BackupError { UNREADABLE, INVALID_FORMAT, UNSUPPORTED_VERSION, BROKEN_DATA }

sealed interface ParseResult {
    data class Valid(val data: BackupData) : ParseResult

    data class Invalid(val error: BackupError) : ParseResult
}

/**
 * 파일을 읽고 검증한다. 데이터는 건드리지 않는다.
 * 새 형식은 필드가 다를 수 있어 버전을 먼저 읽으므로 [open]을 두 번 부른다.
 */
fun parseBackup(open: () -> InputStream): ParseResult = try {
    val version = open().use { BackupJson.readFormatVersion(it) }
    // 1은 리듬과 박별 강세가 없던 형식이라 그대로 읽을 수 있다.
    if (version !in 1..BackupData.FORMAT_VERSION) {
        ParseResult.Invalid(BackupError.UNSUPPORTED_VERSION)
    } else {
        validate(open().use { BackupJson.read(it) })
    }
} catch (e: SerializationException) {
    ParseResult.Invalid(BackupError.INVALID_FORMAT)
} catch (e: IOException) {
    ParseResult.Invalid(BackupError.UNREADABLE)
} catch (e: SecurityException) {
    ParseResult.Invalid(BackupError.UNREADABLE)
}

private fun validate(data: BackupData): ParseResult = when {
    data.dbSchemaVersion > AppDatabase.VERSION -> ParseResult.Invalid(BackupError.UNSUPPORTED_VERSION)
    !hasKnownValues(data.tables) || !hasValidReferences(data.tables) -> ParseResult.Invalid(BackupError.BROKEN_DATA)
    else -> ParseResult.Valid(data)
}
