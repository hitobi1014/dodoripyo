package com.dodoripyo.app.feature.session

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.keepScreenOnWhile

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
    val context = LocalContext.current
    val resources = LocalResources.current
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SessionEffect.Close -> onClose()

                is SessionEffect.OpenSummary -> onOpenSummary(effect.resumeOnContinue)

                is SessionEffect.SavedToSong -> {
                    val message = if (effect.hasSections) {
                        R.string.metronome_saved_sections_song
                    } else {
                        R.string.metronome_saved_to_song
                    }
                    Toast.makeText(context, resources.getString(message, effect.title), Toast.LENGTH_LONG).show()
                }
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

    val tunerActions = rememberSessionTunerActions(
        tuner = viewModel.tuner,
        state = uiState.tuner,
        isPracticing = session.isRunning
    )

    // 위쪽 탭의 밑줄이 화면을 미는 손가락을 따라가도록 헤더와 함께 쓴다.
    val pagerState = rememberPagerState(initialPage = session.clock.currentIndex) { session.entries.size }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .keepScreenOnWhile(session.isRunning)
    ) {
        SessionHeader(
            session = session,
            now = uiState.now,
            instrumentName = uiState.instrument?.name.orEmpty(),
            pagerPosition = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            actions = HeaderActions(
                onCollapse = onCollapse,
                onPauseToggle = viewModel::onPauseToggle,
                onSelectEntry = viewModel::onSelectEntry,
                onOpenItems = { viewModel.onOpen(SessionDialog.Items) },
                onFinish = viewModel::onFinishRequest
            )
        )
        Column(
            modifier = Modifier.weight(1f).padding(
                start = DodoSpacing.screen,
                top = DodoSpacing.medium,
                end = DodoSpacing.screen
            )
        ) {
            val entry = uiState.currentEntry
            if (entry == null) {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
                ) {
                    Text(text = stringResource(R.string.session_empty), style = MaterialTheme.typography.bodyMedium)
                    DodoButton(
                        onClick = { viewModel.onOpen(SessionDialog.Picker()) },
                        modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
                    ) {
                        Text(stringResource(R.string.items_add))
                    }
                }
            } else {
                TunerArea(
                    uiState = uiState,
                    actions = tunerActions,
                    onMetronomeToggle = { viewModel.metronomeActions.onToggle() },
                    modifier = Modifier.weight(1f)
                ) { PracticeArea(uiState, viewModel, pagerState, it) }
            }
            if (entry != null) {
                SessionBottomBar(
                    session = session,
                    isTunerOn = uiState.tuner.isOn,
                    onTunerToggle = tunerActions.onToggle,
                    onCompleteSet = { viewModel.onSetDone(it, true) },
                    onSelectEntry = viewModel::onSelectEntry,
                    onFinish = viewModel::onFinishRequest
                )
            }
        }
    }
}
