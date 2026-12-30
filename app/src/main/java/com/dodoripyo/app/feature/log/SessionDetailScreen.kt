package com.dodoripyo.app.feature.log

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.chapterText
import com.dodoripyo.app.core.designsystem.dayText
import com.dodoripyo.app.core.designsystem.setText
import com.dodoripyo.app.domain.model.PracticedItem
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers

/** 끝낸 연습 하나. 메모를 고치거나 기록을 지운다. */
@Composable
fun SessionDetailScreen(
    onClose: () -> Unit,
    onOpenItem: (String) -> Unit,
    viewModel: SessionDetailViewModel = hiltViewModel()
) {
    // 입력값이 늦게 돌아오면 한글 조합이 깨지므로 즉시 수집한다.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    var isConfirmingDelete by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SessionDetailEffect.Close -> onClose()
            }
        }
    }
    if (isConfirmingDelete) {
        AlertDialog(
            onDismissRequest = { isConfirmingDelete = false },
            title = { Text(stringResource(R.string.detail_delete_title)) },
            text = { Text(stringResource(R.string.detail_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        isConfirmingDelete = false
                        viewModel.onDelete()
                    }
                ) { Text(stringResource(R.string.detail_delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { isConfirmingDelete = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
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
            title = stringResource(R.string.detail_title),
            backDescription = stringResource(R.string.back),
            onBack = onClose
        )
        if (uiState.isLoading) return@Column
        SummaryCard(uiState)
        uiState.items.forEach { item -> ItemCard(item) { onOpenItem(item.itemId) } }
        DodoTextField(
            value = uiState.memo,
            onValueChange = viewModel::onMemoChange,
            label = stringResource(R.string.detail_memo),
            singleLine = false
        )
        DodoButton(
            onClick = viewModel::onSaveMemo,
            enabled = uiState.isMemoChanged,
            modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
        ) { Text(stringResource(R.string.detail_save_memo)) }
        DodoOutlinedButton(
            onClick = { isConfirmingDelete = true },
            modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
        ) { Text(stringResource(R.string.detail_delete)) }
    }
}

@Composable
private fun SummaryCard(uiState: SessionDetailUiState) {
    val time = DateTimeFormatter.ofPattern(stringResource(R.string.detail_time_pattern), Locale.KOREA)
        .format(uiState.startTime)
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
        ) {
            Text(
                text = stringResource(R.string.detail_date_time, dayText(uiState.date, uiState.today), time),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.detail_instrument_minutes, uiState.instrumentName, uiState.minutes),
                style = MaterialTheme.typography.bodyMedium
            )
            uiState.routineName?.let { Caption(stringResource(R.string.detail_routine, it)) }
            if (uiState.isManual) Caption(stringResource(R.string.record_manual))
            Text(
                text = stringResource(R.string.saved_xp, uiState.xp),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun ItemCard(item: PracticedItem, onClick: () -> Unit) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.clickable(onClick = onClick).padding(DodoSpacing.card),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)) {
                Text(text = item.name, style = MaterialTheme.typography.titleSmall)
                item.chapter?.let { Caption(chapterText(it)) }
                Caption(stringResource(R.string.duration_minutes, item.activeSeconds / 60))
                item.sets.forEachIndexed { index, set ->
                    Text(
                        text = stringResource(R.string.record_set_line, index + 1, setText(item.type, set)),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                item.memo?.let { Caption(it) }
            }
            Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.detail_item_history))
        }
    }
}
