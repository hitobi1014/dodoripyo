package com.dodoripyo.app.feature.session

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.ItemMultiPickerSheet
import com.dodoripyo.app.core.designsystem.ItemPickerPurpose
import com.dodoripyo.app.core.designsystem.ItemPickerSheet
import com.dodoripyo.app.core.designsystem.REORDER_ROW_HEIGHT
import com.dodoripyo.app.core.designsystem.ReorderableColumn
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.SessionSet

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
            val number = entry.sets.indexOfFirst { it.id == dialog.setId } + 1
            val set = entry.sets[number - 1]
            SetSheet(number, set, entry, dialog.recentOf, uiState.recentRecords, uiState.previous, viewModel)
        }

        SessionDialog.NothingToSave ->
            NothingToSaveDialog(session.entries.isNotEmpty(), viewModel::onDiscard, viewModel::onDismiss)

        is SessionDialog.RemoveItem -> {
            val entry = session.entries.firstOrNull { it.id == dialog.entryId } ?: return
            RemoveItemDialog(entry.name, { viewModel.onRemoveItem(entry.id) }, viewModel::onDismiss)
        }

        is SessionDialog.Memo -> {
            val entry = session.entries.firstOrNull { it.id == dialog.entryId } ?: return
            MemoDialog(entry.memo.orEmpty(), { viewModel.onMemoSave(entry.id, it) }, viewModel::onDismiss)
        }
    }
}

@Composable
private fun NothingToSaveDialog(hasItems: Boolean, onDiscard: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.session_nothing_title)) },
        text = {
            Text(
                stringResource(
                    if (hasItems) R.string.session_nothing_message_items else R.string.session_nothing_message_empty
                )
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.session_nothing_back)) } },
        dismissButton = {
            TextButton(onClick = onDiscard) {
                Text(stringResource(R.string.session_nothing_discard), color = MaterialTheme.colorScheme.error)
            }
        }
    )
}

@Composable
private fun RemoveItemDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.session_remove_item_title)) },
        text = { Text(stringResource(R.string.session_remove_item_message, name)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.session_remove_item_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun MemoDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var memo by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.session_memo_title)) },
        text = {
            OutlinedTextField(shape = MaterialTheme.shapes.medium, value = memo, onValueChange = {
                memo = it
            }, minLines = 3)
        },
        confirmButton = { TextButton(onClick = { onSave(memo) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** 항목 목록. 눌러서 옮겨 가고, 끌어서 순서를 바꾸고, 항목을 더한다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemsSheet(session: ActiveSession, viewModel: SessionViewModel) {
    ModalBottomSheet(
        onDismissRequest = viewModel::onDismiss,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(DodoSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Text(text = stringResource(R.string.session_items_title), style = MaterialTheme.typography.titleLarge)
            val currentId = session.entries.getOrNull(session.clock.currentIndex)?.id
            ReorderableColumn(
                items = session.entries,
                keyOf = { it.id },
                handleDescription = { stringResource(R.string.categories_reorder, it.name) },
                onReorder = viewModel::onReorder
            ) { entry, modifier, handle ->
                DodoCard(modifier = modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .clickable { viewModel.onSelectEntry(session.entries.indexOfFirst { it.id == entry.id }) }
                            .height(REORDER_ROW_HEIGHT)
                            .padding(end = DodoSpacing.card),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        handle()
                        Text(
                            text = entry.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (entry.id == currentId) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(
                                R.string.session_sets_done,
                                entry.sets.count { it.isDone },
                                entry.sets.size
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconButton(onClick = { viewModel.onOpen(SessionDialog.Picker(entry.id)) }) {
                            Icon(painterResource(R.drawable.ic_swap), stringResource(R.string.session_replace_item))
                        }
                        IconButton(onClick = { viewModel.onOpen(SessionDialog.RemoveItem(entry.id)) }) {
                            Icon(
                                painterResource(R.drawable.ic_delete),
                                stringResource(R.string.session_remove_item),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
            DodoOutlinedButton(
                onClick = { viewModel.onOpen(SessionDialog.Picker()) },
                modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
            ) {
                Text(stringResource(R.string.items_add))
            }
        }
    }
}
