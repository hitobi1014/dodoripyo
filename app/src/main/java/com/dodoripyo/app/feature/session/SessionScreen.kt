package com.dodoripyo.app.feature.session

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoSpacing

/** 연습 진행 화면. 접거나 뒤로 가도 세션은 계속된다. */
@Composable
fun SessionScreen(
    onCollapse: () -> Unit,
    onClose: () -> Unit,
    onOpenSummary: (resumeOnContinue: Boolean) -> Unit,
    onLoaded: () -> Unit,
    viewModel: SessionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SessionEffect.Close -> onClose()
                is SessionEffect.OpenSummary -> onOpenSummary(effect.resumeOnContinue)
            }
        }
    }
    BackHandler(onBack = onCollapse)
    val session = uiState.session ?: return
    LaunchedEffect(Unit) { onLoaded() }
    SessionDialogs(uiState, viewModel)
    NotificationPermissionRequest(
        shouldAsk = uiState.shouldAskNotification,
        onAsked = viewModel::onNotificationPermissionAsked,
        onResult = viewModel::onNotificationPermissionResult
    )

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = DodoSpacing.screen)) {
        SessionHeader(
            session = session,
            now = uiState.now,
            instrumentName = uiState.instrumentName,
            onCollapse = onCollapse,
            onPauseToggle = viewModel::onPauseToggle,
            onFinish = viewModel::onFinishRequest
        )
        ProgressRow(session) { viewModel.onOpen(SessionDialog.Items) }

        val entry = uiState.currentEntry
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            if (entry == null) {
                Text(text = stringResource(R.string.session_empty), style = MaterialTheme.typography.bodyMedium)
                DodoButton(
                    onClick = { viewModel.onOpen(SessionDialog.Picker) },
                    modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
                ) {
                    Text(stringResource(R.string.items_add))
                }
            } else {
                val running = (session.clock.itemElapsedMs(uiState.now) / 1000).toInt()
                CurrentItemCard(entry, entry.activeSeconds + running, uiState.previous)
                // 항목을 바꾸면 세트 목록의 상태를 새로 만든다.
                key(entry.id) {
                    SetList(
                        entry = entry,
                        clock = session.clock,
                        now = uiState.now,
                        onSetDone = viewModel::onSetDone,
                        onStartTimer = viewModel::onStartSetTimer,
                        onCancelTimer = viewModel::onCancelSetTimer,
                        onEdit = { viewModel.onOpen(SessionDialog.EditSet(it)) },
                        onAddSet = { viewModel.onAddSet(entry.id) }
                    )
                }
                RestBanner(session.clock, uiState.now, viewModel::onExtendRest, viewModel::onSkipRest)
                MiniMetronome(
                    uiState.metronome,
                    entry.isSongCategory,
                    viewModel::onBpmStep,
                    viewModel::onMetronomeToggle,
                    viewModel::onBeatTap,
                    viewModel::onTimeSignatureChange,
                    viewModel::onRhythmChange
                )
            }
        }
        if (entry != null) {
            SessionBottomBar(
                session = session,
                onMemo = { viewModel.onOpen(SessionDialog.Memo(entry.id)) },
                onSelectEntry = viewModel::onSelectEntry,
                onFinish = viewModel::onFinishRequest
            )
        }
    }
}
