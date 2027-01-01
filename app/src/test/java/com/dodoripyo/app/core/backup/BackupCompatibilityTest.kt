package com.dodoripyo.app.core.backup

import com.dodoripyo.app.domain.model.decodeSections
import com.dodoripyo.app.domain.progress.homeIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 예전 버전 앱이 내보낸 실제 파일(`test/resources/backup/format-N.json`)을 지금 코드로 읽는다. */
class BackupCompatibilityTest {
    private fun sample(name: String) = checkNotNull(javaClass.getResource("/backup/$name")) { name }.readText()

    private fun parse(text: String) = parseBackup { text.byteInputStream() }

    @Test
    fun `1 형식 실제 파일을 읽는다`() {
        val result = parse(sample("format-1.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val data = (result as ParseResult.Valid).data
        // 새로 생긴 필드는 기본값으로 채운다.
        assertEquals(null, data.settings.metronomeRhythm)
        assertEquals(0, data.settings.countInBars)
        assertEquals(null, data.tables.songs.firstOrNull()?.rhythm)
        assertEquals(null, data.tables.practiceItems.single().lastRhythm)
    }

    @Test
    fun `2 형식 파일을 읽는다`() {
        val result = parse(sample("format-2.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val tables = (result as ParseResult.Valid).data.tables
        assertEquals("QUARTER", tables.practiceItems.single().lastRhythm)
        assertEquals(listOf(null, 90), tables.setLogs.map { it.bpm })
        assertEquals(listOf(null, null), tables.setLogs.map { it.timerRemainingMs })
    }

    @Test
    fun `3 형식 파일을 읽으면 미니 메트로놈은 펼침이고 나머지 설정은 그대로다`() {
        val result = parse(sample("format-3.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val settings = (result as ParseResult.Valid).data.settings
        assertEquals(true, settings.miniMetronomeExpanded)
        assertEquals(1, settings.countInBars)
    }

    @Test
    fun `4 형식 파일을 읽으면 교재는 비어 있다`() {
        val result = parse(sample("format-4.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val tables = (result as ParseResult.Valid).data.tables
        assertEquals(listOf(4_000L, null), tables.setLogs.map { it.timerRemainingMs })
        assertTrue(tables.books.isEmpty() && tables.bookChapters.isEmpty())
        assertEquals(null, tables.practiceItems.single().bookId)
    }

    @Test
    fun `5 형식 파일을 읽으면 교재는 그대로고 곡은 즐겨찾기가 꺼져 있다`() {
        val result = parse(sample("format-5.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val tables = (result as ParseResult.Valid).data.tables
        assertEquals("체르니 30", tables.books.single().title)
        assertEquals(listOf(null, "chapter"), tables.sessionItems.map { it.chapterId })
        assertEquals(false, tables.songs.single().favorite)
    }

    @Test
    fun `6 형식 파일을 읽으면 즐겨찾기는 그대로고 곡 폴더는 비어 있다`() {
        val result = parse(sample("format-6.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val tables = (result as ParseResult.Valid).data.tables
        assertEquals(true, tables.songs.single().favorite)
        assertTrue(tables.songFolders.isEmpty() && tables.songFolderItems.isEmpty())
    }

    @Test
    fun `7 형식 파일을 읽으면 곡 폴더는 그대로고 구간은 없다`() {
        val result = parse(sample("format-7.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val data = (result as ParseResult.Valid).data
        assertEquals("봄 연주회", data.tables.songFolders.single().name)
        assertEquals(null, data.tables.songs.single().sections)
        assertEquals(true, data.settings.sectionLoop)
    }

    @Test
    fun `8 형식 파일을 읽으면 구간은 그대로고 폴리리듬은 기본값이다`() {
        val result = parse(sample("format-8.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val data = (result as ParseResult.Valid).data
        assertEquals(listOf(90, 120), decodeSections(data.tables.songs.single().sections).map { it.bpm })
        assertEquals(false, data.settings.sectionLoop)
        assertEquals(BackupPolyrhythm(), data.settings.polyrhythm)
    }

    @Test
    fun `9 형식 파일을 읽으면 폴리리듬은 그대로고 홈 악기는 지금 레벨을 따라간다`() {
        val result = parse(sample("format-9.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val settings = (result as ParseResult.Valid).data.settings
        assertEquals(5, settings.polyrhythm.upper.count)
        assertEquals(null, settings.homeIcon)
    }

    @Test
    fun `10 형식 파일을 읽으면 홈 악기는 그대로고 연습 알림은 꺼져 있다`() {
        val result = parse(sample("format-10.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val settings = (result as ParseResult.Valid).data.settings
        assertEquals("VIOLIN", settings.homeIcon)
        assertEquals(BackupReminder(on = false, minuteOfDay = null), settings.reminder)
    }

    @Test
    fun `11 형식 파일을 읽으면 교재는 섹션 없이 그대로고 세트의 챕터는 비어 있다`() {
        val result = parse(sample("format-11.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val data = (result as ParseResult.Valid).data
        assertEquals(BackupReminder(on = true, minuteOfDay = 1200), data.settings.reminder)
        assertEquals(emptyList<BackupBookSection>(), data.tables.bookSections)
        assertEquals(listOf(null), data.tables.bookChapters.map { it.sectionId })
        assertEquals("chapter", data.tables.sessionItems.last().chapterId)
        assertTrue(data.tables.setLogs.all { it.chapterId == null })
    }

    @Test
    fun `12 형식 파일을 읽으면 항목 메모가 이력으로 옮겨진다`() {
        val result = parse(sample("format-12.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val tables = (result as ParseResult.Valid).data.tables
        assertEquals("스케일", tables.bookSections.single().name)
        assertEquals(
            listOf(BackupItemNote("sessionItem", "item", "sessionItem", "손목 힘 빼기", createdAt = 7, updatedAt = 7)),
            tables.itemNotes
        )
        assertTrue(tables.sessionItems.all { it.memo == null })
    }

    @Test
    fun `13 형식 파일을 읽으면 메모 이력은 그대로고 튜너의 조는 기본 악기를 따라간다`() {
        val result = parse(sample("format-13.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val data = (result as ParseResult.Valid).data
        assertEquals("손목 힘 빼기", data.tables.itemNotes.single().body)
        assertEquals(442, data.settings.a4Hz)
        assertEquals(null, data.settings.tunerKey)
    }

    @Test
    fun `14 형식 파일을 읽으면 튜너의 조는 그대로고 악기의 조는 비어 있다`() {
        val result = parse(sample("format-14.json"))

        assertTrue(result.toString(), result is ParseResult.Valid)
        val data = (result as ParseResult.Valid).data
        assertEquals("F", data.settings.tunerKey)
        assertEquals(false, data.settings.sessionTunerOn)
        assertEquals(listOf(null), data.tables.instruments.map { it.key })
    }

    @Test
    fun `모르는 필드가 있어도 읽는다`() {
        val withExtra = sample("format-1.json")
            .replaceFirst("\"formatVersion\":1", "\"formatVersion\":1,\"futureField\":{\"a\":[1,2]}")
            .replaceFirst("\"name\":\"플루트\"", "\"name\":\"플루트\",\"newColumn\":7")

        assertTrue(parse(withExtra) is ParseResult.Valid)
    }

    @Test
    fun `appVersion은 검사에 쓰지 않는다`() {
        val odd = sample("format-1.json").replace("\"appVersion\":\"1.0\"", "\"appVersion\":\"99.0.0-beta\"")

        val result = parse(odd) as ParseResult.Valid

        assertEquals("99.0.0-beta", result.data.appVersion)
    }

    @Test
    fun `현재보다 높은 formatVersion만 거부한다`() {
        val future = sample(
            "format-1.json"
        ).replace("\"formatVersion\":1", "\"formatVersion\":${BackupData.FORMAT_VERSION + 1}")

        assertEquals(ParseResult.Invalid(BackupError.UNSUPPORTED_VERSION), parse(future))
    }

    @Test
    fun `읽은 데이터는 항상 현재 형식으로 바뀐다`() {
        val data = (parse(sample("format-1.json")) as ParseResult.Valid).data

        assertEquals(BackupData.FORMAT_VERSION, data.formatVersion)
    }

    // 형식을 바꿔 FORMAT_VERSION을 올리면 변환과 샘플 파일을 함께 더하도록 강제한다.
    @Test
    fun `지난 형식마다 변환과 샘플 파일이 있다`() {
        for (from in 1 until BackupData.FORMAT_VERSION) {
            assertTrue("format $from 변환이 없다", backupMigrations.containsKey(from))
            assertTrue("format-$from.json 샘플이 없다", javaClass.getResource("/backup/format-$from.json") != null)
        }
    }
}
