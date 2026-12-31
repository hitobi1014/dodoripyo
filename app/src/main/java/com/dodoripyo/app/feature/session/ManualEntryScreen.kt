package com.dodoripyo.app.feature.session

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.dodoripyo.app.core.designsystem.DodoDateDialog
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.DodoTimeDialog
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.InstrumentChips
import com.dodoripyo.app.core.designsystem.ItemPickerSheet
import com.dodoripyo.app.core.designsystem.dayText
import com.dodoripyo.app.core.designsystem.timeText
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
        DodoTimeDialog(uiState.time, viewModel::onTime) { isPickingTime = false }
    }
    if (uiState.isPickerOpen) {
        ItemPickerSheet(uiState.pickerGroups, viewModel::onPick) { viewModel.onPickerOpenChange(false) }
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
            title = stringResource(R.string.manual_entry),
            backDescription = stringResource(R.string.back),
            onBack = onClose
        )
        val button = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
        DodoOutlinedButton(onClick = { isPickingDate = true }, modifier = button) {
            Text(stringResource(R.string.manual_date, dayText(uiState.date, uiState.today)))
        }
        DodoOutlinedButton(onClick = { isPickingTime = true }, modifier = button) {
            Text(stringResource(R.string.manual_time, timeText(uiState.time)))
        }
        DodoTextField(
            value = uiState.minutes,
            onValueChange = viewModel::onMinutes,
            label = stringResource(R.string.manual_minutes),
            error = stringResource(R.string.manual_error_no_duration)
                .takeIf { uiState.showErrors && uiState.minutes.toIntOrNull() == null },
            keyboardType = KeyboardType.Number
        )
        InstrumentChips(uiState.instruments, uiState.instrumentId, viewModel::onInstrument)
        uiState.items.forEach { ManualItemCard(it, uiState.showErrors, viewModel) }
        DodoOutlinedButton(onClick = { viewModel.onPickerOpenChange(true) }, modifier = button) {
            Text(stringResource(R.string.session_add_item))
        }
        DodoTextField(
            value = uiState.memo,
            onValueChange = viewModel::onMemo,
            label = stringResource(R.string.detail_memo),
            singleLine = false
        )
        uiState.error?.let {
            Text(
                text = errorText(it, uiState.minutesThatDay),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        DodoButton(onClick = viewModel::onSave, modifier = button) { Text(stringResource(R.string.save)) }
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
