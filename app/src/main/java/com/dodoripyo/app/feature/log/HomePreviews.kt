package com.dodoripyo.app.feature.log

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.tooling.preview.Preview
import com.dodoripyo.app.core.designsystem.DODORIPYOTheme
import com.dodoripyo.app.core.designsystem.NeonMint
import com.dodoripyo.app.core.designsystem.Sand
import com.dodoripyo.app.domain.model.DoneSet
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.model.PracticedItem
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

private val previewClock: Clock = Clock.fixed(Instant.parse("2026-03-10T12:00:00Z"), ZoneOffset.UTC)

private val previewInstruments = listOf(
    Instrument("piano", "Piano", NeonMint.toArgb()),
    Instrument("guitar", "Guitar", Sand.toArgb())
)

private fun previewState(records: List<PracticeRecord>) = homeUiState(
    HomeData(records, previewInstruments, emptyList(), "piano", emptyList(), false, 10),
    pickedId = null,
    grassInstrumentId = null,
    clock = previewClock
)

private val previewRecords = (0..90 step 2).map { ago ->
    PracticeRecord(
        id = "record$ago",
        instrumentId = if (ago % 6 == 0) "guitar" else "piano",
        startedAt = previewClock.instant().minus(Duration.ofDays(ago.toLong())).toEpochMilli(),
        activeSeconds = (10 + ago % 7 * 10) * 60,
        routineCompleted = ago % 4 == 0,
        memo = null,
        items = listOf(PracticedItem("hanon", "Hanon 1", ItemType.REPS, 1, 540, listOf(DoneSet(5, 80), DoneSet(3, 84))))
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF0E1012, heightDp = 1300)
@Composable
private fun HomeWithRecordsPreview() {
    DODORIPYOTheme { HomeContent(previewState(previewRecords), HomeActions()) }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E1012)
@Composable
private fun HomeEmptyPreview() {
    DODORIPYOTheme { HomeContent(previewState(emptyList()), HomeActions()) }
}
