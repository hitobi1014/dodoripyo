package com.dodoripyo.app.feature.session

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.ItemPickerSheet
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionPhase

/** 연습 진행 화면. 뒤로 가도 세션은 계속된다. */
@Composable
fun SessionScreen(onClose: () -> Unit, viewModel: SessionViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SessionEffect.Close -> onClose()
            }
        }
    }
    val session = uiState.session ?: return
    if (uiState.isPickerOpen) {
        ItemPickerSheet(
            groups = uiState.pickerGroups,
            onPick = viewModel::onPick,
            onDismiss = { viewModel.onPickerOpenChange(false) }
        )
    }
    if (uiState.isConfirmingFinish) {
        FinishDialog(session, uiState.now, viewModel::onFinishConfirm, viewModel::onFinishCancel)
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        DodoTopBar(
            title = stringResource(R.string.session_title),
            backDescription = stringResource(R.string.back),
            onBack = onClose
        )
        SessionTimer(session, uiState.now, viewModel::onPauseToggle, viewModel::onEndRest)
        session.entries.forEachIndexed { index, entry ->
            val isCurrent = index == session.clock.currentIndex
            val running = if (isCurrent) (session.clock.itemElapsedMs(uiState.now) / 1000).toInt() else 0
            EntryCard(
                entry = entry,
                isCurrent = isCurrent,
                seconds = entry.activeSeconds + running,
                onSelect = { viewModel.onSelectEntry(index) },
                onSetDone = viewModel::onSetDone
            )
        }
        val buttonModifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
        OutlinedButton(onClick = { viewModel.onPickerOpenChange(true) }, modifier = buttonModifier) {
            Text(stringResource(R.string.items_add))
        }
        Button(onClick = viewModel::onFinishRequest, modifier = buttonModifier) {
            Text(stringResource(R.string.session_finish))
        }
    }
}

@Composable
private fun SessionTimer(session: ActiveSession, now: Long, onPauseToggle: () -> Unit, onEndRest: () -> Unit) {
    val clock = session.clock
    val phase = clock.phase(now)
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = formatTime((clock.elapsedMs(now) / 1000).toInt()),
                style = MaterialTheme.typography.headlineLarge
            )
            val status = when (phase) {
                SessionPhase.PRACTICING -> stringResource(R.string.session_practicing)

                SessionPhase.PAUSED -> stringResource(R.string.session_paused)

                SessionPhase.RESTING -> stringResource(
                    R.string.session_resting,
                    formatTime(((clock.restRemainingMs(now) + 999) / 1000).toInt())
                )
            }
            Text(text = status, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                OutlinedButton(onClick = onPauseToggle) {
                    Text(
                        stringResource(
                            if (phase == SessionPhase.PAUSED) R.string.session_resume else R.string.session_pause
                        )
                    )
                }
                if (phase == SessionPhase.RESTING) {
                    OutlinedButton(onClick = onEndRest) { Text(stringResource(R.string.session_end_rest)) }
                }
            }
        }
    }
}

@Composable
private fun EntryCard(
    entry: SessionEntry,
    isCurrent: Boolean,
    seconds: Int,
    onSelect: () -> Unit,
    onSetDone: (String, Boolean) -> Unit
) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect).padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isCurrent) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f)
                )
                Text(text = formatTime(seconds), style = MaterialTheme.typography.bodySmall)
            }
            entry.sets.forEachIndexed { index, set ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = set.isDone, onCheckedChange = { onSetDone(set.id, it) })
                    val label = if (entry.type == ItemType.REPS) {
                        stringResource(R.string.session_set_reps, index + 1, set.target)
                    } else {
                        stringResource(R.string.session_set_time, index + 1, formatTime(set.target))
                    }
                    Text(text = label, style = MaterialTheme.typography.bodyMedium)
                }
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
