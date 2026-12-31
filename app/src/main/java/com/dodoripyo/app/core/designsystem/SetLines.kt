package com.dodoripyo.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.ChapterRef
import com.dodoripyo.app.domain.model.DoneSet
import com.dodoripyo.app.domain.model.ItemType

/** 끝낸 세트 목록. 교재 항목이면 연습한 번호마다 묶고 세트 번호도 번호마다 1부터 센다. */
@Composable
fun SetLines(type: ItemType, sets: List<DoneSet>) {
    sets.groupBy { it.chapter }.forEach { (chapter, group) ->
        chapter?.let { ChapterTitle(it) }
        group.forEachIndexed { index, set ->
            Text(
                text = stringResource(R.string.record_set_line, index + 1, setText(type, set)),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun ChapterTitle(chapter: ChapterRef) {
    Text(
        text = chapterText(chapter),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}
