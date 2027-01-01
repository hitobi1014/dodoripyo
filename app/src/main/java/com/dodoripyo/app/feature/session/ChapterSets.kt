package com.dodoripyo.app.feature.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoHaptic
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSheet
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.core.designsystem.rememberDodoHaptics
import com.dodoripyo.app.domain.model.BookChapter
import com.dodoripyo.app.domain.model.ChapterRef
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionSet

/** 교재 항목의 번호 하나. 번호와 이름, 끝낸 세트 수를 보여 주고 세트를 늘리거나 줄인다. */
@Composable
internal fun ChapterHeader(
    chapter: ChapterRef,
    sets: List<SessionSet>,
    actions: SetActions,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val chapterId = sets.first().chapterId
    val isDone = sets.all { it.isDone }
    val haptics = rememberDodoHaptics()
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(DodoRadius.button),
            color = if (isDone) colors.primary else colors.primaryContainer,
            contentColor = if (isDone) colors.onPrimary else colors.primary
        ) {
            Text(
                text = stringResource(R.string.book_chapter_number, chapter.number),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = DodoSpacing.medium, vertical = DodoSpacing.tiny)
            )
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = DodoSpacing.medium)) {
            chapter.name?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Caption(stringResource(R.string.session_sets_done, sets.count { it.isDone }, sets.size))
        }
        IconButton(onClick = { actions.onRemoveLastSet(chapterId) }) {
            Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.session_set_remove_last_cd))
        }
        IconButton(onClick = { actions.onAddSet(chapterId) }) {
            Icon(painterResource(R.drawable.ic_add), stringResource(R.string.session_set_add_cd))
        }
        IconButton(
            onClick = {
                haptics.perform(DodoHaptic.COMPLETE)
                actions.onCompleteAll(chapterId)
            },
            enabled = !isDone
        ) {
            Icon(
                painterResource(R.drawable.ic_done_all),
                contentDescription = stringResource(R.string.session_complete_all),
                tint = if (isDone) colors.outline else colors.primary
            )
        }
    }
}

/** 이번에 연습할 번호를 여러 개 고르는 창. */
@Composable
internal fun ChapterSheet(entry: SessionEntry, onConfirm: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    DodoSheet(onDismiss = onDismiss) {
        ChapterPicker(entry, onConfirm)
    }
}

/** 시트 안의 내용. 이미 세트를 끝낸 번호는 기록이 있어 뺄 수 없다. */
@Composable
fun ChapterPicker(entry: SessionEntry, onConfirm: (Set<String>) -> Unit) {
    val locked = remember(entry.id) { entry.sets.filter { it.isDone }.mapNotNull { it.chapterId }.toSet() }
    var picked by remember(entry.id) { mutableStateOf(entry.sets.mapNotNull { it.chapterId }.toSet()) }
    val hasNames = entry.bookChapters.any { it.name != null }
    Column(
        modifier = Modifier.padding(horizontal = DodoSpacing.screen).padding(bottom = DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        Text(text = stringResource(R.string.session_numbers_title), style = MaterialTheme.typography.titleLarge)
        Caption(entry.name)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(if (hasNames) WideTile else NumberTile),
            modifier = Modifier.weight(1f, fill = false),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            items(entry.bookChapters, key = { it.id }) { chapter ->
                ChapterTile(
                    chapter = chapter,
                    isPicked = chapter.id in picked,
                    onClick = {
                        if (chapter.id !in locked) {
                            picked = if (chapter.id in picked) picked - chapter.id else picked + chapter.id
                        }
                    }
                )
            }
        }
        Caption(
            stringResource(if (locked.isEmpty()) R.string.session_numbers_hint else R.string.session_numbers_locked)
        )
        DodoButton(
            onClick = { onConfirm(picked) },
            enabled = picked.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
        ) { Text(stringResource(R.string.session_numbers_confirm, picked.size)) }
    }
}

@Composable
private fun ChapterTile(chapter: BookChapter, isPicked: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val done = stringResource(R.string.book_chapter_done)
    Surface(
        selected = isPicked,
        onClick = onClick,
        modifier = Modifier.semantics { if (chapter.isDone) stateDescription = done },
        shape = RoundedCornerShape(DodoRadius.button),
        color = if (isPicked) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (isPicked) colors.primary else colors.onSurface,
        border = BorderStroke(1.dp, if (isPicked) colors.primary else colors.outline)
    ) {
        Column(
            modifier = Modifier.heightIn(min = NumberTile).padding(DodoSpacing.tiny),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = numberText(chapter.number.toString()), style = MaterialTheme.typography.titleMedium)
            chapter.name?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (chapter.isDone) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = colors.primary
                )
            }
        }
    }
}

private val NumberTile = 56.dp
private val WideTile = 104.dp
