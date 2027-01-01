package com.dodoripyo.app.feature.session

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.util.lerp

private const val EXPAND_MS = 380

/** 연습 항목과, 그 위로 늘어나는 메트로놈. 헤더와 하단 버튼 사이만 덮어 세트를 바로 끝낼 수 있다. */
@Composable
internal fun PracticeArea(
    uiState: SessionUiState,
    viewModel: SessionViewModel,
    pagerState: PagerState,
    modifier: Modifier = Modifier
) {
    val session = uiState.session ?: return
    val current = uiState.currentEntry ?: return
    val actions = viewModel.metronomeActions

    // 직접 접거나 펼치면 화면을 나갈 때까지 모든 항목에서 그대로 둔다. 그전에는 설정값을 따른다.
    var expandedByUser by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val isMiniExpanded = expandedByUser ?: uiState.isMetronomeExpandedByDefault

    // 항목이 바뀌면 새 항목이 보이게 줄인다.
    var isPanelOpen by rememberSaveable(current.id) { mutableStateOf(false) }
    // 휴대폰에서 애니메이션을 꺼 두었으면 바로 바뀐다.
    val progress by animateFloatAsState(
        targetValue = if (isPanelOpen) 1f else 0f,
        animationSpec = tween(EXPAND_MS, easing = FastOutSlowInEasing),
        label = "metronomePanel"
    )
    val isPanelVisible = isPanelOpen || progress > 0f
    val anchor = remember { PanelAnchor() }
    BackHandler(enabled = isPanelOpen) { isPanelOpen = false }

    Box(modifier = modifier.onGloballyPositioned { anchor.area = it }) {
        ItemPager(
            uiState = uiState,
            viewModel = viewModel,
            pagerState = pagerState,
            // 덮인 항목은 화면 읽기에서도 뺀다.
            modifier = if (isPanelVisible) Modifier.fillMaxSize().clearAndSetSemantics {} else Modifier.fillMaxSize()
        ) { entry, isCurrent ->
            MiniMetronome(
                state = uiState.metronome,
                isSongItem = entry.isSongCategory,
                isExpanded = isMiniExpanded,
                onExpandToggle = { expandedByUser = !isMiniExpanded },
                onOpenPanel = { isPanelOpen = true },
                actions = actions,
                modifier = if (isCurrent) {
                    Modifier
                        .onGloballyPositioned { anchor.mini = it }
                        .graphicsLayer { alpha = if (isPanelVisible) 0f else 1f }
                } else {
                    Modifier
                }
            )
        }
        if (isPanelVisible) {
            MetronomePanel(
                state = uiState.metronome,
                entry = current,
                session = session,
                now = uiState.now,
                isMiniExpanded = isMiniExpanded,
                isOpen = isPanelOpen,
                progress = progress,
                onClose = { isPanelOpen = false },
                actions = actions,
                modifier = Modifier.growFrom(anchor, progress)
            )
        }
    }
}

/** 미니 메트로놈이 연습 영역의 어디에 있는지. 움직이는 동안 배치할 때마다 다시 읽는다. */
private class PanelAnchor {
    var area: LayoutCoordinates? = null
    var mini: LayoutCoordinates? = null

    /** 영역 안에서의 위쪽 위치와 높이(px). 아직 배치하지 않았으면 null. */
    fun bounds(): Pair<Float, Int>? {
        val area = area?.takeIf { it.isAttached } ?: return null
        val mini = mini?.takeIf { it.isAttached } ?: return null
        return area.localPositionOf(mini, Offset.Zero).y to mini.size.height
    }
}

/** [progress]가 0이면 미니 메트로놈의 자리와 크기, 1이면 영역 전체다. */
private fun Modifier.growFrom(anchor: PanelAnchor, progress: Float): Modifier =
    clipToBounds().fillMaxWidth().layout { measurable, constraints ->
        val fullHeight = constraints.maxHeight
        val (miniTop, miniHeight) = anchor.bounds() ?: (0f to fullHeight)
        val height = lerp(miniHeight, fullHeight, progress)
        val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
        layout(placeable.width, fullHeight) { placeable.place(0, lerp(miniTop, 0f, progress).toInt()) }
    }
