package com.dodoripyo.app.feature.session

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.WarnBg
import com.dodoripyo.app.core.designsystem.WarnText
import com.dodoripyo.app.core.designsystem.durationText

/** 세션 요약. 저장하기 전까지 세션은 진행 중이다. */
@Composable
fun SummaryScreen(onContinue: () -> Unit, onSaved: () -> Unit, viewModel: SummaryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SummaryEffect.Continue -> onContinue()
                SummaryEffect.Saved -> onSaved()
            }
        }
    }
    BackHandler(onBack = viewModel::onContinue)
    if (uiState.isLoading) return
    if (uiState.isAskingRoutine) {
        RoutineDialog(viewModel::onRoutineAnswer, viewModel::onRoutineDismiss)
    }

    Column(modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = DodoSpacing.screen)) {
        DodoTopBar(
            title = stringResource(R.string.summary_title),
            backDescription = stringResource(R.string.summary_continue),
            onBack = viewModel::onContinue
        )
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = DodoSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            if (uiState.incompleteCount > 0) IncompleteWarning(uiState)
            StatRow(uiState)
            // 레벨 업·칭호 카드 자리. M5에서 채운다.
            DodoCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.summary_level_soon),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(DodoSpacing.card)
                )
            }
            Text(text = stringResource(R.string.summary_items), style = MaterialTheme.typography.titleSmall)
            uiState.items.forEach { SummaryRow(it) }
            Text(text = stringResource(R.string.summary_memo), style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = uiState.memo,
                onValueChange = viewModel::onMemoChange,
                placeholder = { Text(stringResource(R.string.summary_memo_hint)) },
                minLines = 3,
                shape = RoundedCornerShape(DodoRadius.card),
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = DodoSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            val height = Modifier.height(DodoSpacing.xLarge)
            OutlinedButton(onClick = viewModel::onContinue, modifier = height) {
                Text(stringResource(R.string.summary_continue))
            }
            Button(onClick = viewModel::onSave, modifier = height.weight(1f)) {
                Text(stringResource(R.string.summary_save))
            }
        }
    }
}

@Composable
private fun IncompleteWarning(uiState: SummaryUiState) {
    val only = uiState.onlyIncomplete
    Text(
        text = if (only != null) {
            stringResource(R.string.summary_incomplete_one, only.itemName, only.number)
        } else {
            stringResource(R.string.summary_incomplete, uiState.incompleteCount)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = WarnText,
        modifier = Modifier
            .fillMaxWidth()
            .background(WarnBg, RoundedCornerShape(DodoRadius.card))
            .padding(DodoSpacing.card)
    )
}

@Composable
private fun StatRow(uiState: SummaryUiState) {
    Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
        val colors = MaterialTheme.colorScheme
        Stat(
            label = R.string.summary_time,
            value = stringResource(R.string.duration_minutes, uiState.activeSeconds / 60),
            modifier = Modifier.weight(1f)
        )
        Stat(
            label = R.string.summary_sets,
            value = stringResource(R.string.summary_set_count, uiState.doneSetCount),
            modifier = Modifier.weight(1f)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .background(colors.primaryContainer, RoundedCornerShape(DodoRadius.card))
                .padding(DodoSpacing.card)
        ) {
            Text(
                text = stringResource(R.string.summary_xp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onPrimaryContainer
            )
            Text(
                text = stringResource(R.string.summary_xp_value, uiState.xp),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun Stat(label: Int, value: String, modifier: Modifier) {
    DodoCard(modifier = modifier) {
        Column(modifier = Modifier.padding(DodoSpacing.card)) {
            Text(
                text = stringResource(label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(text = value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun SummaryRow(item: SummaryItem) {
    // 1분이 넘으면 분까지만 보여 준다.
    val time = durationText(if (item.seconds < 60) item.seconds else item.seconds / 60 * 60)
    val detail = listOfNotNull(
        item.setCount.takeIf { it > 0 }?.let { stringResource(R.string.summary_item_sets, it) },
        item.reps?.takeIf { it > 0 }?.let { stringResource(R.string.session_previous_reps, it.toString()) },
        time,
        item.bpm?.let { stringResource(R.string.session_bpm, it) }
    ).joinToString(" · ")
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.card),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryChip(item.categoryName, item.isSongCategory)
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RoutineDialog(onAnswer: (Boolean) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.summary_routine_title)) },
        text = { Text(stringResource(R.string.summary_routine_message)) },
        confirmButton = {
            TextButton(onClick = { onAnswer(true) }) { Text(stringResource(R.string.summary_routine_apply)) }
        },
        dismissButton = {
            TextButton(onClick = { onAnswer(false) }) { Text(stringResource(R.string.summary_routine_skip)) }
        }
    )
}
