package com.dodoripyo.app.feature.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoDialog
import com.dodoripyo.app.core.designsystem.DodoDialogAction
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.InstrumentSelectRow
import com.dodoripyo.app.domain.model.BookUsage
import kotlinx.coroutines.Dispatchers

@Composable
fun BookEditScreen(onClose: () -> Unit, viewModel: BookEditViewModel = hiltViewModel()) {
    // 입력값이 한 프레임 늦게 돌아오면 한글 조합이 깨지므로 즉시 수집한다.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                BookEditEffect.Close -> onClose()
            }
        }
    }
    if (uiState.isLoading) return

    uiState.deleting?.let {
        DeleteDialog(uiState.savedTitle, it, viewModel::onDeleteConfirm, viewModel::onDeleteCancel)
    }
    val form = uiState.form
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(if (uiState.isNew) R.string.books_add else R.string.book_edit_title),
                style = MaterialTheme.typography.headlineMedium
            )
            TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) }
        }
        DodoTextField(
            value = form.title,
            onValueChange = { viewModel.onFormChange(form.copy(title = it)) },
            label = stringResource(R.string.book_field_title),
            error = stringResource(R.string.song_error_title).takeIf { uiState.showErrors && !form.isTitleValid }
        )
        SplitCard(form.isSplit) { viewModel.onFormChange(form.copy(isSplit = it)) }
        if (form.isSplit) {
            SectionsEditor(uiState) { viewModel.onFormChange(form.copy(sections = it)) }
        } else {
            DodoTextField(
                value = form.chapterCount,
                onValueChange = { viewModel.onFormChange(form.copy(chapterCount = it)) },
                label = stringResource(R.string.book_field_chapters),
                error = stringResource(R.string.book_error_chapters, MAX_CHAPTERS)
                    .takeIf { uiState.showErrors && !form.isChapterCountValid },
                warning = stringResource(R.string.book_chapters_shrink).takeIf { uiState.isShrinking },
                keyboardType = KeyboardType.Number
            )
        }
        if (uiState.isRemovingSection) Caption(stringResource(R.string.book_split_removed))
        DodoTextField(
            value = form.author,
            onValueChange = { viewModel.onFormChange(form.copy(author = it)) },
            label = stringResource(R.string.book_field_author)
        )
        DodoCard(modifier = Modifier.fillMaxWidth()) {
            InstrumentSelectRow(
                label = stringResource(R.string.song_field_instrument),
                instruments = uiState.instruments,
                selectedId = form.instrumentId,
                noneLabel = stringResource(R.string.song_instrument_none),
                onSelect = { viewModel.onFormChange(form.copy(instrumentId = it)) }
            )
        }
        DodoTextField(
            value = form.memo,
            onValueChange = { viewModel.onFormChange(form.copy(memo = it)) },
            label = stringResource(R.string.song_field_memo),
            singleLine = false
        )
        DodoButton(onClick = viewModel::onSave, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(stringResource(R.string.save))
        }
        if (!uiState.isNew) {
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                DodoOutlinedButton(
                    onClick = if (uiState.isArchived) viewModel::onUnarchive else viewModel::onArchive,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(if (uiState.isArchived) R.string.song_unarchive else R.string.song_archive))
                }
                DodoOutlinedButton(
                    onClick = viewModel::onDeleteRequest,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.book_delete))
                }
            }
        }
    }
}

/** 사라지는 것과 남는 것을 알리고 묻는다. 연습 중인 교재는 지울 수 없다고만 알린다. */
@Composable
private fun DeleteDialog(title: String, usage: BookUsage, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    if (usage.isPracticing) {
        DodoDialog(
            onDismiss = onDismiss,
            title = stringResource(R.string.book_delete_practicing_title),
            confirm = DodoDialogAction(stringResource(R.string.confirm), onDismiss),
            icon = R.drawable.ic_timer,
            message = stringResource(R.string.instruments_delete_practicing)
        )
        return
    }
    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.book_delete_title, title),
        confirm = DodoDialogAction(stringResource(R.string.book_delete), onConfirm, isDanger = true),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss),
        icon = R.drawable.ic_delete,
        message = if (usage.recordCount == 0) {
            stringResource(R.string.book_delete_unused)
        } else {
            stringResource(R.string.book_delete_message, usage.recordCount)
        }
    )
}
