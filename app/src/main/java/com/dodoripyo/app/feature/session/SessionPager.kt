package com.dodoripyo.app.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.dodoripyo.app.core.designsystem.DodoSpacing

/**
 * 항목마다 한 쪽씩 넘기는 화면. 좌우로 밀면 이웃 항목이 옆에서 밀려 들어오고, 멈추면 그 항목이 현재 항목이 된다.
 * 아래 버튼이나 항목 목록으로 항목을 바꿔도 같은 방향으로 넘어간다.
 */
@Composable
internal fun ItemPager(uiState: SessionUiState, viewModel: SessionViewModel, modifier: Modifier = Modifier) {
    val session = uiState.session ?: return
    val entries = session.entries
    if (entries.isEmpty()) return
    val currentIndex = session.clock.currentIndex.coerceIn(0, entries.lastIndex)
    val pagerState = rememberPagerState(initialPage = currentIndex) { entries.size }
    val latestIndex by rememberUpdatedState(currentIndex)
    // 효과 안에서 쓰는 값이라 처음 그린 때의 값에 묶이지 않게 한다. (연습 중에 항목을 더하면 개수가 바뀐다.)
    val latestCount by rememberUpdatedState(entries.size)

    // 버튼이나 목록으로 바뀐 현재 항목을 따라간다.
    LaunchedEffect(currentIndex) {
        if (pagerState.currentPage != currentIndex) pagerState.animateScrollToPage(currentIndex)
    }
    // 밀어서 멈춘 쪽을 현재 항목으로 저장한다.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            if (page != latestIndex && page in 0 until latestCount) viewModel.onSelectEntry(page)
        }
    }

    // 직접 접거나 펼치면 화면을 나갈 때까지 모든 항목에서 그대로 둔다. 그전에는 설정값을 따른다.
    var expandedByUser by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val isMetronomeExpanded = expandedByUser ?: uiState.isMetronomeExpandedByDefault

    HorizontalPager(
        state = pagerState,
        modifier = modifier,
        pageSpacing = DodoSpacing.screen,
        // 기본값은 가운데 정렬이라 내용이 짧으면 헤더와 카드 사이가 벌어진다.
        verticalAlignment = Alignment.Top,
        key = { entries.getOrNull(it)?.id ?: it }
    ) { page ->
        val entry = entries.getOrNull(page) ?: return@HorizontalPager
        val isCurrent = page == currentIndex
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            val running = if (isCurrent) (session.clock.itemElapsedMs(uiState.now) / 1000).toInt() else 0
            CurrentItemCard(
                entry = entry,
                seconds = entry.activeSeconds + running,
                previous = uiState.previous.takeIf { isCurrent },
                onMemo = { viewModel.onOpen(SessionDialog.Memo(entry.id)) },
                onReplace = { viewModel.onOpen(SessionDialog.Picker(entry.id)) },
                onRemove = { viewModel.onOpen(SessionDialog.RemoveItem(entry.id)) }
            )
            // 항목을 바꾸면 세트 목록의 상태를 새로 만든다.
            key(entry.id) {
                SetList(
                    entry = entry,
                    clock = session.clock,
                    now = uiState.now,
                    actions = SetActions(
                        onSetDone = viewModel::onSetDone,
                        onStartTimer = viewModel::onStartSetTimer,
                        onCancelTimer = viewModel::onCancelSetTimer,
                        onEdit = { viewModel.onOpen(SessionDialog.EditSet(it)) },
                        onRemoveSet = viewModel::onRemoveSet,
                        onAddSet = { viewModel.onAddSet(entry.id) },
                        onRemoveLastSet = { viewModel.onRemoveLastSet(entry.id) },
                        onCompleteAll = { viewModel.onCompleteAll(entry.id) }
                    )
                )
            }
            RestBanner(session.clock, uiState.now, viewModel::onExtendRest, viewModel::onSkipRest)
            MiniMetronome(
                uiState.metronome,
                entry.isSongCategory,
                isMetronomeExpanded,
                { expandedByUser = !isMetronomeExpanded },
                viewModel::onBpmStep,
                viewModel::onBpmSet,
                viewModel::onMetronomeToggle,
                viewModel::onBeatTap,
                viewModel::onTimeSignatureChange,
                viewModel::onRhythmChange,
                viewModel::onSectionsOnChange,
                viewModel::onSectionSelect
            )
        }
    }
}
