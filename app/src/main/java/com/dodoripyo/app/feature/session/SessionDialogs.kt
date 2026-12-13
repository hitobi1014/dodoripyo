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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.ItemPickerSheet
import com.dodoripyo.app.core.designsystem.REORDER_ROW_HEIGHT
import com.dodoripyo.app.core.designsystem.ReorderableColumn
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.SessionSet

/** 지금 열린 시트나 창을 그린다. */
@Composable
internal fun SessionDialogs(uiState: SessionUiState, viewModel: SessionViewModel) {
    val session = uiState.session ?: return
    when (val dialog = uiState.dialog) {
        null -> Unit

        SessionDialog.Picker -> ItemPickerSheet(uiState.pickerGroups, viewModel::onPick, viewModel::onDismiss)

        SessionDialog.Items -> ItemsSheet(session, viewModel)

        SessionDialog.Finish ->
            FinishDialog(session, uiState.now, viewModel::onFinishConfirm, viewModel::onFinishCancel)

        is SessionDialog.EditSet -> {
            val entry = session.entries.firstOrNull { e -> e.sets.any { it.id == dialog.setId } } ?: return
            val set = entry.sets.first { it.id == dialog.setId }
            SetDialog(set, entry.type, viewModel)
        }

        is SessionDialog.Memo -> {
            val entry = session.entries.firstOrNull { it.id == dialog.entryId } ?: return
            MemoDialog(entry.memo.orEmpty(), { viewModel.onMemoSave(entry.id, it) }, viewModel::onDismiss)
        }
    }
}

@Composable
private fun SetDialog(set: SessionSet, type: ItemType, viewModel: SessionViewModel) {
    var actual by rememberSaveable(set.id) { mutableStateOf(set.actual.toString()) }
    val value = actual.toIntOrNull()?.takeIf { it in 1..999 }
    AlertDialog(
        onDismissRequest = viewModel::onDismiss,
        title = { Text(stringResource(R.string.session_edit_set)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
                if (type == ItemType.REPS) {
                    OutlinedTextField(
                        value = actual,
                        onValueChange = { actual = it },
                        label = { Text(stringResource(R.string.session_actual_label)) },
                        isError = value == null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                } else if (!set.isDone) {
                    OutlinedButton(onClick = {
                        viewModel.onSetDone(set.id, true)
                        viewModel.onDismiss()
                    }) { Text(stringResource(R.string.session_complete_now)) }
                }
                TextButton(onClick = { viewModel.onRemoveSet(set.id) }) {
                    Text(stringResource(R.string.session_delete_set), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (type == ItemType.REPS) {
                TextButton(
                    onClick = { value?.let { viewModel.onActualChange(set.id, it) } },
                    enabled = value != null
                ) { Text(stringResource(R.string.save)) }
            }
        },
        dismissButton = { TextButton(onClick = viewModel::onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun MemoDialog(initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var memo by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.session_memo_title)) },
        text = { OutlinedTextField(value = memo, onValueChange = { memo = it }, minLines = 3) },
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
                    }
                }
            }
            OutlinedButton(
                onClick = { viewModel.onOpen(SessionDialog.Picker) },
                modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
            ) {
                Text(stringResource(R.string.items_add))
            }
        }
    }
}

@Composable
private fun FinishDialog(session: ActiveSession, now: Long, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val time = formatTime((session.clock.elapsedMs(now) / 1000).toInt())
    val incomplete = session.incompleteSetCount
    val message = stringResource(R.string.session_finish_time, time) + if (incomplete > 0) {
        "\n" + stringResource(R.string.session_finish_incomplete, incomplete)
    } else {
        ""
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.session_finish_title)) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.session_finish)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.session_back)) } }
    )
}
