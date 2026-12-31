package com.dodoripyo.app.feature.session

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoDateDialog
import com.dodoripyo.app.core.designsystem.DodoSelectRow
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.DodoTimeSheet
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.HeadingButton
import com.dodoripyo.app.core.designsystem.ItemPickerSheet
import com.dodoripyo.app.core.designsystem.ListHeading
import com.dodoripyo.app.core.designsystem.SelectValue
import com.dodoripyo.app.core.designsystem.dayText
import com.dodoripyo.app.core.designsystem.timeText
import com.dodoripyo.app.core.designsystem.toOption
import com.dodoripyo.app.domain.progress.ManualEntryError
import com.dodoripyo.app.domain.progress.ProgressRules
import kotlinx.coroutines.Dispatchers

/** 지난 연습을 직접 적는 화면. */
@Composable
fun ManualEntryScreen(onClose: () -> Unit, viewModel: ManualEntryViewModel = hiltViewModel()) {
    // 입력값이 늦게 돌아오면 한글 조합이 깨지므로 즉시 수집한다.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ManualEntryEffect.Close -> onClose()
            }
        }
    }
    val result = uiState.result
    if (result != null) {
        BackHandler(onBack = viewModel::onDone)
        SavedContent(result, viewModel::onStandHome, viewModel::onReminderOn, viewModel::onDone)
        return
    }
    if (uiState.isLoading) return
    var isPickingDate by rememberSaveable { mutableStateOf(false) }
    var isPickingTime by rememberSaveable { mutableStateOf(false) }
    if (isPickingDate) {
        DodoDateDialog(uiState.date, uiState.today, viewModel::onDate) { isPickingDate = false }
    }
    if (isPickingTime) {
        DodoTimeSheet(stringResource(R.string.manual_time), uiState.time, viewModel::onTime) { isPickingTime = false }
    }
    if (uiState.isPickerOpen) {
        ItemPickerSheet(uiState.pickerGroups, viewModel::onPick) { viewModel.onPickerOpenChange(false) }
    }
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(DodoSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            DodoTopBar(
                title = stringResource(R.string.manual_entry),
                backDescription = stringResource(R.string.back),
                onBack = onClose
            )
            ManualDuration(
                minutes = uiState.minutes,
                time = uiState.time,
                isError = uiState.showErrors && uiState.minutes.toIntOrNull() == null,
                onMinutes = viewModel::onMinutes
            )
            DodoCard(modifier = Modifier.fillMaxWidth()) {
                PickRow(stringResource(R.string.manual_date), dayText(uiState.date, uiState.today)) {
                    isPickingDate = true
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PickRow(stringResource(R.string.manual_time), timeText(uiState.time)) { isPickingTime = true }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DodoSelectRow(
                    label = stringResource(R.string.manual_instrument),
                    selected = uiState.instrumentId,
                    options = uiState.instruments.map { it.toOption() },
                    onSelect = { id -> id?.let(viewModel::onInstrument) }
                )
            }
            ListHeading(
                title = stringResource(R.string.manual_items),
                count = uiState.items.size.takeIf { it > 0 }
            ) {
                HeadingButton(
                    text = stringResource(R.string.session_add_item),
                    onClick = { viewModel.onPickerOpenChange(true) },
                    icon = R.drawable.ic_add
                )
            }
            if (uiState.items.isEmpty()) Caption(stringResource(R.string.manual_items_empty))
            uiState.items.forEach { item ->
                key(item.key) { ManualItemCard(item, uiState.showErrors, viewModel) }
            }
            DodoTextField(
                value = uiState.memo,
                onValueChange = viewModel::onMemo,
                label = stringResource(R.string.detail_memo),
                singleLine = false,
                minLines = 2
            )
        }
        SaveBar(uiState, viewModel::onSave)
    }
}

/** 날짜와 시각처럼 누르면 창이 열리는 줄. */
@Composable
private fun PickRow(label: String, value: String, onClick: () -> Unit) {
    DodoSettingRow(label, Modifier.clickable(role = Role.Button, onClick = onClick)) { SelectValue(value) }
}

/** 화면 아래에 고정한 저장 버튼. 저장하지 못한 까닭을 바로 위에 적는다. */
@Composable
private fun SaveBar(uiState: ManualEntryUiState, onSave: () -> Unit) {
    val message = when {
        uiState.error != null -> errorText(uiState.error, uiState.minutesThatDay)
        uiState.hasInvalidInput -> stringResource(R.string.manual_error_input)
        else -> null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DodoSpacing.screen, vertical = DodoSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        message?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        DodoButton(onClick = onSave, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(stringResource(R.string.save))
        }
    }
}

@Composable
private fun errorText(error: ManualEntryError, minutesThatDay: Int): String = when (error) {
    ManualEntryError.FUTURE -> stringResource(R.string.manual_error_future)

    ManualEntryError.NO_DURATION -> stringResource(R.string.manual_error_no_duration)

    ManualEntryError.SETS_LONGER_THAN_TOTAL -> stringResource(R.string.manual_error_sets_too_long)

    ManualEntryError.DAILY_LIMIT ->
        stringResource(R.string.manual_error_daily_limit, ProgressRules.DAILY_LIMIT_MINUTES, minutesThatDay)
}
