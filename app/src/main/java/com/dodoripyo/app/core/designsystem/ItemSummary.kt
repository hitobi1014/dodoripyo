package com.dodoripyo.app.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.ChapterRef
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeItem

/** 예: "횟수형 · 5·3·2회", "시간형 · 10분". */
@Composable
fun itemSummary(item: PracticeItem): String = when (item.type) {
    ItemType.REPS -> stringResource(R.string.item_summary_reps, item.targets.joinToString("·"))
    ItemType.TIME -> stringResource(R.string.item_summary_time, item.targets.map { durationText(it) }.joinToString("·"))
}

/** 예: "12번", "12번 · 소나티네". */
@Composable
fun chapterText(chapter: ChapterRef): String {
    val number = stringResource(R.string.book_chapter_number, chapter.number)
    return listOfNotNull(number, chapter.name).joinToString(" · ")
}

/** 예: "10분", "1분 30초". */
@Composable
fun durationText(seconds: Int): String {
    val minutes = seconds / 60
    val rest = seconds % 60
    return when {
        minutes == 0 -> stringResource(R.string.duration_seconds, rest)
        rest == 0 -> stringResource(R.string.duration_minutes, minutes)
        else -> stringResource(R.string.duration_minutes_seconds, minutes, rest)
    }
}
