package com.dodoripyo.app.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoMenuRow
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.ItemMultiPickerSheet
import com.dodoripyo.app.core.designsystem.ItemPickerPurpose
import com.dodoripyo.app.core.designsystem.REORDER_ROW_HEIGHT
import com.dodoripyo.app.core.designsystem.ReorderableColumn
import com.dodoripyo.app.core.designsystem.itemSummary
import com.dodoripyo.app.domain.model.PracticeItem
import com.dodoripyo.app.domain.model.RoutineEntry
import kotlinx.coroutines.Dispatchers

@Composable
fun RoutineEditScreen(onClose: () -> Unit, viewModel: RoutineEditViewModel = hiltViewModel()) {
    // 입력값이 늦게 돌아오면 한글 조합이 깨지므로 즉시 수집한다.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                RoutineEditEffect.Close -> onClose()
            }
        }
    }
    if (uiState.isLoading) return
    if (uiState.isPickerOpen) {
        ItemMultiPickerSheet(
            groups = uiState.pickerGroups,
            purpose = ItemPickerPurpose.ADD_TO_ROUTINE,
            onConfirm = viewModel::onPickMany,
            onDismiss = { viewModel.onPickerOpenChange(false) },
            addedIds = uiState.entries.map { it.itemId }.toSet()
        )
    }
    uiState.entryEdit?.let { edit ->
        EntryDialog(edit, viewModel::onEntryFormChange, viewModel::onEntryConfirm, viewModel::onEntryDismiss)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        DodoTopBar(
            title = stringResource(if (uiState.isNew) R.string.routines_add else R.string.routine_edit_title),
            backDescription = stringResource(R.string.back),
            onBack = onClose
        )
        DodoTextField(
            value = uiState.name,
            onValueChange = viewModel::onNameChange,
            label = stringResource(R.string.item_field_name),
            error = stringResource(R.string.item_error_name)
                .takeIf { uiState.showErrors && uiState.name.isBlank() }
        )
        DodoTextField(
            value = uiState.folder,
            onValueChange = viewModel::onFolderChange,
            label = stringResource(R.string.routine_field_folder)
        )
        if (uiState.folders.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
            ) {
                uiState.folders.forEach { folder ->
                    FilterChip(
                        selected = uiState.folder.trim() == folder,
                        onClick = { viewModel.onFolderChange(folder) },
                        label = { Text(folder) }
                    )
                }
            }
        }
        DodoCard(modifier = Modifier.fillMaxWidth()) {
            val none = stringResource(R.string.routine_no_instrument)
            DodoMenuRow(
                label = stringResource(R.string.routine_field_instrument),
                selected = uiState.instrumentId,
                options = listOf<Pair<String?, String>>(null to none) + uiState.instruments.map { it.id to it.name },
                onSelect = viewModel::onInstrumentChange
            )
        }
        ReorderableColumn(
            items = uiState.entries,
            keyOf = { it.id },
            handleDescription = { stringResource(R.string.categories_reorder, it.name) },
            onReorder = viewModel::onReorder
        ) { entry, modifier, handle ->
            EntryCard(entry, modifier, handle, { viewModel.onEntryClick(entry.id) }) { viewModel.onRemove(entry.id) }
        }
        DodoOutlinedButton(
            onClick = { viewModel.onPickerOpenChange(true) },
            modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
        ) {
            Text(stringResource(R.string.items_add))
        }
        DodoButton(onClick = viewModel::onSave, modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)) {
            Text(stringResource(R.string.save))
        }
    }
}

@Composable
private fun EntryCard(
    entry: RoutineEntry,
    modifier: Modifier,
    handle: @Composable () -> Unit,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val summary = itemSummary(PracticeItem("", "", entry.name, entry.type, entry.targets))
    DodoCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.clickable(onClick = onClick).height(REORDER_ROW_HEIGHT),
            verticalAlignment = Alignment.CenterVertically
        ) {
            handle()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (entry.isArchivedItem) stringResource(R.string.routine_archived_item) else summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRemove) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.routine_remove_item, entry.name))
            }
        }
    }
}

@Composable
private fun EntryDialog(edit: EntryEdit, onChange: (ItemForm) -> Unit, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(edit.name) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
            ) {
                ItemSetsCard(edit.form, edit.showErrors, onChange, showType = false)
                DodoTextField(
                    value = edit.form.restSeconds,
                    onValueChange = { onChange(edit.form.copy(restSeconds = it)) },
                    label = stringResource(R.string.item_field_rest),
                    error = stringResource(R.string.item_error_range, 0, MAX_REST_SECONDS)
                        .takeIf { edit.showErrors && !edit.form.isRestValid },
                    keyboardType = KeyboardType.Number
                )
            }
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.routine_apply)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
