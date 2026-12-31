package com.dodoripyo.app.feature.session

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoDialog
import com.dodoripyo.app.core.designsystem.DodoDialogAction
import com.dodoripyo.app.core.designsystem.ItemMultiPickerSheet
import com.dodoripyo.app.core.designsystem.ItemPickerPurpose
import com.dodoripyo.app.core.designsystem.ItemPickerSheet

/** 지금 열린 시트나 창을 그린다. */
@Composable
internal fun SessionDialogs(uiState: SessionUiState, viewModel: SessionViewModel) {
    val session = uiState.session ?: return
    when (val dialog = uiState.dialog) {
        null -> Unit

        is SessionDialog.Picker -> if (dialog.replaceEntryId != null) {
            // 바꿀 항목은 하나만 고른다.
            ItemPickerSheet(uiState.pickerGroups, viewModel::onPick, viewModel::onDismiss)
        } else {
            ItemMultiPickerSheet(
                groups = uiState.pickerGroups,
                purpose = if (session.entries.isEmpty()) {
                    ItemPickerPurpose.START_PRACTICE
                } else {
                    ItemPickerPurpose.ADD_TO_PRACTICE
                },
                onConfirm = viewModel::onPickMany,
                onDismiss = viewModel::onDismiss
            )
        }

        SessionDialog.Items -> ItemsSheet(session, viewModel)

        is SessionDialog.EditSet -> {
            val entry = session.entries.firstOrNull { e -> e.sets.any { it.id == dialog.setId } } ?: return
            val set = entry.sets.first { it.id == dialog.setId }
            SetSheet(
                entry.setNumber(set.id),
                set,
                entry,
                dialog.recentOf,
                uiState.recentRecords,
                uiState.previous,
                viewModel
            )
        }

        SessionDialog.NothingToSave ->
            NothingToSaveDialog(session.entries.isNotEmpty(), viewModel::onDiscard, viewModel::onDismiss)

        is SessionDialog.RemoveItem -> {
            val entry = session.entries.firstOrNull { it.id == dialog.entryId } ?: return
            RemoveItemDialog(entry.name, { viewModel.onRemoveItem(entry.id) }, viewModel::onDismiss)
        }

        is SessionDialog.Chapters -> {
            val entry = session.entries.firstOrNull { it.id == dialog.entryId } ?: return
            ChapterSheet(entry, { viewModel.onChaptersPicked(entry.id, it) }, viewModel::onDismiss)
        }

        is SessionDialog.Memo -> {
            val entry = session.entries.firstOrNull { it.id == dialog.entryId } ?: return
            NotesSheet(
                itemName = entry.name,
                notes = uiState.notes[entry.itemId].orEmpty(),
                actions = NoteActions(
                    onAdd = { viewModel.onNoteAdd(entry, it) },
                    onEdit = viewModel::onNoteEdit,
                    onPin = viewModel::onNotePin,
                    onDelete = viewModel::onNoteDelete
                ),
                onDismiss = viewModel::onDismiss
            )
        }
    }
}

@Composable
private fun NothingToSaveDialog(hasItems: Boolean, onDiscard: () -> Unit, onDismiss: () -> Unit) {
    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.session_nothing_title),
        confirm = DodoDialogAction(stringResource(R.string.session_nothing_back), onDismiss),
        cancel = DodoDialogAction(stringResource(R.string.session_nothing_discard), onDiscard, isDanger = true),
        icon = R.drawable.ic_music_note,
        message = stringResource(
            if (hasItems) R.string.session_nothing_message_items else R.string.session_nothing_message_empty
        )
    )
}

@Composable
private fun RemoveItemDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.session_remove_item_title),
        confirm = DodoDialogAction(stringResource(R.string.session_remove_item_confirm), onConfirm, isDanger = true),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss),
        icon = R.drawable.ic_delete,
        message = stringResource(R.string.session_remove_item_message, name)
    )
}
