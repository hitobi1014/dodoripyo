package com.dodoripyo.app.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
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
import com.dodoripyo.app.domain.model.ItemType
import kotlinx.coroutines.Dispatchers

@Composable
fun ItemEditScreen(
    onClose: () -> Unit,
    onOpenHistory: (String) -> Unit,
    viewModel: ItemEditViewModel = hiltViewModel()
) {
    // 입력값이 늦게 돌아오면 한글 조합이 깨지므로 즉시 수집한다.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    var isConfirmingArchive by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ItemEditEffect.Close -> onClose()
            }
        }
    }
    if (uiState.isLoading) return
    if (isConfirmingArchive) {
        AlertDialog(
            onDismissRequest = { isConfirmingArchive = false },
            title = { Text(stringResource(R.string.item_archive_title)) },
            text = { Text(stringResource(R.string.item_archive_message)) },
            confirmButton = {
                TextButton(onClick = viewModel::onArchive) { Text(stringResource(R.string.item_archive)) }
            },
            dismissButton = {
                TextButton(onClick = { isConfirmingArchive = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    val form = uiState.form
    val showErrors = uiState.showErrors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        DodoTopBar(
            title = stringResource(if (uiState.isNew) R.string.items_add else R.string.item_edit_title),
            backDescription = stringResource(R.string.back),
            onBack = onClose
        )
        viewModel.itemId?.let { id ->
            DodoOutlinedButton(
                onClick = { onOpenHistory(id) },
                modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
            ) { Text(stringResource(R.string.detail_item_history)) }
        }
        DodoTextField(
            value = form.name,
            onValueChange = { viewModel.onFormChange(form.copy(name = it)) },
            label = stringResource(R.string.item_field_name),
            error = stringResource(R.string.item_error_name).takeIf { showErrors && !form.isNameValid },
            warning = stringResource(R.string.item_warning_duplicate).takeIf { uiState.isDuplicateName }
        )
        if (uiState.categories.isEmpty()) {
            Text(
                text = stringResource(R.string.item_no_category),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        } else {
            DodoCard(modifier = Modifier.fillMaxWidth()) {
                DodoMenuRow(
                    label = stringResource(R.string.item_field_category),
                    selected = form.categoryId,
                    options = uiState.categories.map { it.id to it.name },
                    onSelect = { viewModel.onFormChange(form.copy(categoryId = it)) }
                )
            }
        }
        ItemSetsCard(form, showErrors, viewModel::onFormChange, isTypeLocked = uiState.isTypeLocked)
        DodoTextField(
            value = form.restSeconds,
            onValueChange = { viewModel.onFormChange(form.copy(restSeconds = it)) },
            label = stringResource(R.string.item_field_rest),
            error = stringResource(R.string.item_error_range, 0, MAX_REST_SECONDS)
                .takeIf { showErrors && !form.isRestValid },
            keyboardType = KeyboardType.Number
        )
        if (form.type == ItemType.REPS) {
            DodoTextField(
                value = form.xpPerRep,
                onValueChange = { viewModel.onFormChange(form.copy(xpPerRep = it)) },
                label = stringResource(R.string.item_field_xp),
                error = stringResource(R.string.item_error_range, 1, MAX_XP_PER_REP)
                    .takeIf { showErrors && !form.isXpValid },
                warning = stringResource(R.string.item_hint_xp),
                keyboardType = KeyboardType.Number
            )
        }
        DodoTextField(
            value = form.memo,
            onValueChange = { viewModel.onFormChange(form.copy(memo = it)) },
            label = stringResource(R.string.item_field_memo),
            singleLine = false
        )
        DodoButton(onClick = viewModel::onSave, modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)) {
            Text(stringResource(R.string.save))
        }
        if (!uiState.isNew) {
            DodoOutlinedButton(
                onClick = { isConfirmingArchive = true },
                modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
            ) {
                Text(stringResource(R.string.item_archive))
            }
        }
    }
}
