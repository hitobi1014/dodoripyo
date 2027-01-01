package com.dodoripyo.app.feature.log

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.CoachTarget
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSheet
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.HeadingButton
import com.dodoripyo.app.core.designsystem.LevelBadge
import com.dodoripyo.app.core.designsystem.LevelMood
import com.dodoripyo.app.core.designsystem.ListHeading
import com.dodoripyo.app.core.designsystem.coachTarget
import com.dodoripyo.app.domain.model.Routine
import com.dodoripyo.app.domain.progress.ProgressRules
import java.time.LocalDate

/** 홈에서 할 수 있는 일. 미리보기는 빈 값을 쓴다. */
data class HomeActions(
    val onOpenInstruments: () -> Unit = {},
    val onAddPast: () -> Unit = {},
    /** 기록 목록. 악기와 날짜가 null이면 전체를 처음부터 보여 준다. */
    val onOpenList: (String?, LocalDate?) -> Unit = { _, _ -> },
    val onOpenRecord: (String) -> Unit = {},
    val onPickInstrument: (String) -> Unit = {},
    val onGrassFilter: (String?) -> Unit = {},
    val onStartFree: () -> Unit = {},
    val onStartRoutine: (Routine) -> Unit = {}
)

@Composable
fun HomeScreen(
    onOpenInstruments: () -> Unit,
    onOpenSession: () -> Unit,
    onAddPast: () -> Unit,
    onOpenList: (String?, LocalDate?) -> Unit,
    onOpenRecord: (String) -> Unit,
    onLoaded: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading) onLoaded()
    }
    LaunchedEffect(uiState.seen) { uiState.seen?.let(viewModel::onShown) }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                HomeEffect.OpenSession -> onOpenSession()
            }
        }
    }
    HomeContent(
        uiState,
        HomeActions(
            onOpenInstruments = onOpenInstruments,
            onAddPast = onAddPast,
            onOpenList = onOpenList,
            onOpenRecord = onOpenRecord,
            onPickInstrument = viewModel::onPickInstrument,
            onGrassFilter = viewModel::onGrassFilter,
            onStartFree = viewModel::onStartFree,
            onStartRoutine = viewModel::onStartRoutine
        )
    )
}

@Composable
internal fun HomeContent(uiState: HomeUiState, actions: HomeActions) {
    var isChoosingRoutine by rememberSaveable { mutableStateOf(false) }
    if (isChoosingRoutine) {
        DodoSheet(onDismiss = { isChoosingRoutine = false }) {
            RoutineChoices(uiState) { routine ->
                isChoosingRoutine = false
                actions.onStartRoutine(routine)
            }
        }
    }

    val scrollState = rememberScrollState()
    val threshold = with(LocalDensity.current) { DodoSpacing.medium.roundToPx() }
    val startBar = remember(threshold) { ScrollReveal(threshold) }
    LaunchedEffect(scrollState, startBar) { snapshotFlow { scrollState.value }.collect(startBar::onScroll) }
    val canStart = !uiState.isLoading && !uiState.hasActiveSession && uiState.instruments.isNotEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(DodoSpacing.screen)
                // 맨 아래 기록이 떠 있는 시작 버튼에 가리지 않게 한다.
                .padding(bottom = if (canStart) DodoSpacing.xLarge + DodoSpacing.card else 0.dp),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.card)
        ) {
            Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            if (uiState.isLoading) return@Column
            InstrumentCard(uiState, actions)
            if (uiState.hasRecords) {
                uiState.character?.let { CharacterCard(it, uiState.today, uiState.hasActiveSession) }
                StreakCard(uiState.streak, uiState.celebration?.streakFrom)
                GrassCard(uiState, actions.onGrassFilter) { actions.onOpenList(uiState.grassInstrumentId, it) }
            } else {
                EmptyCard()
            }
            RecentHeading(uiState, actions)
            uiState.recent.forEach { record ->
                RecentRecordCard(record, uiState.today) { actions.onOpenRecord(record.id) }
            }
        }
        AnimatedVisibility(
            visible = canStart && startBar.isShown,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut()
        ) {
            StartBar(onChooseRoutine = { isChoosingRoutine = true }, onStartFree = actions.onStartFree)
        }
    }
}

/** 최근 기록의 제목 줄. 악기가 없으면 지난 연습도 넣을 수 없어 숨긴다. */
@Composable
private fun RecentHeading(uiState: HomeUiState, actions: HomeActions) {
    if (uiState.instruments.isEmpty() && !uiState.hasRecords) return
    ListHeading(stringResource(R.string.log_recent), null, Modifier.coachTarget(CoachTarget.LOG_RECENT)) {
        if (uiState.instruments.isNotEmpty()) AddPastButton(actions.onAddPast)
        if (uiState.hasRecords) {
            HeadingButton(
                stringResource(R.string.home_see_all),
                { actions.onOpenList(null, null) },
                R.drawable.ic_calendar
            )
        }
    }
    if (!uiState.hasRecords) Caption(stringResource(R.string.log_recent_empty))
}

@Composable
private fun EmptyCard() {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            LevelBadge(ProgressRules.MIN_LEVEL, Modifier.width(DodoSpacing.fabClearance), LevelMood.SLEEPY)
            Text(text = stringResource(R.string.home_empty_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.home_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
