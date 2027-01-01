package com.dodoripyo.app.feature.instruments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoDialog
import com.dodoripyo.app.core.designsystem.DodoDialogAction
import com.dodoripyo.app.core.designsystem.DodoFloatingButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.InstrumentDialog
import com.dodoripyo.app.core.designsystem.InstrumentPickerSheet
import com.dodoripyo.app.core.designsystem.color
import com.dodoripyo.app.core.designsystem.hoursText
import com.dodoripyo.app.core.designsystem.instrumentColor
import com.dodoripyo.app.core.designsystem.labelRes
import com.dodoripyo.app.core.designsystem.listMotion
import com.dodoripyo.app.core.designsystem.resolvedKey
import com.dodoripyo.app.domain.model.Instrument

@Composable
fun InstrumentsScreen(onBack: () -> Unit, viewModel: InstrumentsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var isAdding by rememberSaveable { mutableStateOf(false) }

    uiState.instruments.firstOrNull { it.id == editingId }?.let { target ->
        InstrumentDialog(
            instrument = target,
            isDefault = target.id == uiState.defaultInstrumentId,
            onSave = { name, color, key ->
                viewModel.onSave(target.id, name, color, key)
                editingId = null
            },
            onSetDefault = {
                viewModel.onSetDefault(target.id)
                editingId = null
            },
            onArchive = {
                viewModel.onArchive(target.id)
                editingId = null
            },
            onDelete = {
                viewModel.onDeleteRequest(target)
                editingId = null
            },
            onDismiss = { editingId = null }
        )
    }
    uiState.deleting?.let { DeleteDialog(it, viewModel::onDeleteConfirm, viewModel::onDeleteCancel) }
    if (isAdding) {
        InstrumentPickerSheet(
            title = stringResource(R.string.instruments_add),
            mine = uiState.instruments,
            selectedId = null,
            onAdd = viewModel::onAdd,
            // 이미 있는 악기를 누르면 바로 고칠 수 있게 연다.
            onSelect = { editingId = it },
            onDismiss = { isAdding = false }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = DodoSpacing.screen,
                end = DodoSpacing.screen,
                top = DodoSpacing.screen,
                bottom = DodoSpacing.fabClearance
            ),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            item {
                DodoTopBar(stringResource(R.string.instruments_title), stringResource(R.string.back), onBack)
            }
            if (!uiState.isLoading && uiState.instruments.isEmpty()) {
                item { Muted(stringResource(R.string.instruments_empty)) }
            }
            items(uiState.instruments, key = { it.id }) { instrument ->
                InstrumentRow(instrument, onClick = { editingId = instrument.id }, modifier = listMotion()) {
                    if (instrument.id == uiState.defaultInstrumentId) {
                        Muted(stringResource(R.string.instruments_default))
                    }
                }
            }
            if (uiState.archived.isNotEmpty()) {
                item { Muted(stringResource(R.string.instruments_archived)) }
                items(uiState.archived, key = { it.id }) { instrument ->
                    InstrumentRow(instrument, onClick = null, modifier = listMotion()) {
                        TextButton(onClick = { viewModel.onUnarchive(instrument.id) }) {
                            Text(stringResource(R.string.instruments_unarchive))
                        }
                        IconButton(onClick = { viewModel.onDeleteRequest(instrument) }) {
                            Icon(
                                painterResource(R.drawable.ic_delete),
                                stringResource(R.string.instruments_delete_named, instrument.name),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
        DodoFloatingButton(
            text = stringResource(R.string.instruments_add),
            onClick = { isAdding = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(DodoSpacing.screen)
        )
    }
}

/** 함께 사라지는 것을 알리고 묻는다. 연습 중인 악기는 지울 수 없다고만 알린다. */
@Composable
private fun DeleteDialog(target: InstrumentDeletion, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val usage = target.usage
    if (usage.isPracticing) {
        DodoDialog(
            onDismiss = onDismiss,
            title = stringResource(R.string.instruments_delete_practicing_title),
            confirm = DodoDialogAction(stringResource(R.string.confirm), onDismiss),
            icon = R.drawable.ic_timer,
            message = stringResource(R.string.instruments_delete_practicing)
        )
        return
    }
    DodoDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.instruments_delete_title, target.instrument.name),
        confirm = DodoDialogAction(stringResource(R.string.instruments_delete), onConfirm, isDanger = true),
        cancel = DodoDialogAction(stringResource(R.string.cancel), onDismiss),
        icon = R.drawable.ic_delete,
        message = if (usage.recordCount == 0) {
            stringResource(R.string.instruments_delete_unused)
        } else {
            stringResource(R.string.instruments_delete_message, usage.recordCount, hoursText(usage.minutes))
        }
    )
}

@Composable
private fun InstrumentRow(
    instrument: Instrument,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit
) {
    DodoCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .heightIn(min = 64.dp)
                .padding(horizontal = DodoSpacing.card),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(20.dp).background(instrumentColor(instrument.color), CircleShape))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = instrument.name, style = MaterialTheme.typography.titleSmall)
                Caption(stringResource(instrument.resolvedKey().labelRes))
            }
            trailing()
        }
    }
}

@Composable
private fun Muted(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
