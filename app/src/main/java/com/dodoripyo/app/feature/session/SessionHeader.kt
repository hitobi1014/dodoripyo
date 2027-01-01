package com.dodoripyo.app.feature.session

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.CheckMark
import com.dodoripyo.app.core.designsystem.DodoMotion
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.SessionEntry
import kotlin.math.roundToInt

private val TabHeight = 48.dp
private val TabMaxWidth = 200.dp
private val FadeWidth = 24.dp
private val PeekWidth = 40.dp
private val FinishPadding = PaddingValues(horizontal = 18.dp)

/** 누르면 할 일. */
internal class HeaderActions(
    val onCollapse: () -> Unit,
    val onPauseToggle: () -> Unit,
    val onSelectEntry: (Int) -> Unit,
    val onOpenItems: () -> Unit,
    val onFinish: () -> Unit
)

/** 화면 위쪽. 첫 줄은 접기, 항목 탭, 몇 번째 항목인지(누르면 목록). 둘째 줄은 시간, 끝낸 세트, 종료. */
@Composable
internal fun SessionHeader(
    session: ActiveSession,
    now: Long,
    instrumentName: String,
    /** 지금 보이는 쪽. 미는 동안에는 두 항목 사이의 값이다. */
    pagerPosition: () -> Float,
    actions: HeaderActions
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
        Row(modifier = Modifier.fillMaxWidth().height(TabHeight), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = actions.onCollapse, modifier = Modifier.padding(start = DodoSpacing.tiny)) {
                Icon(painterResource(R.drawable.ic_expand), stringResource(R.string.session_collapse))
            }
            EntryTabs(session, pagerPosition, actions.onSelectEntry, Modifier.weight(1f))
            if (session.entries.isNotEmpty()) ItemCount(session, actions.onOpenItems)
        }
        HorizontalDivider(color = colors.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DodoSpacing.screen, vertical = DodoSpacing.small),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SessionTime(session, now, instrumentName, actions.onPauseToggle, Modifier.weight(3f))
            DoneSets(session, Modifier.weight(2f))
            DodoOutlinedButton(onClick = actions.onFinish, contentPadding = FinishPadding) {
                Text(stringResource(R.string.session_finish))
            }
        }
    }
}

/** 항목 이름 탭. 지금 항목이 늘 보이게 따라 굴러가고, 더 있는 쪽의 끝을 흐린다. */
@Composable
private fun EntryTabs(session: ActiveSession, pagerPosition: () -> Float, onSelect: (Int) -> Unit, modifier: Modifier) {
    val scroll = rememberScrollState()
    val currentIndex = session.clock.currentIndex
    val currentId = session.entries.getOrNull(currentIndex)?.id
    // 탭마다의 왼쪽 끝과 너비.
    val bounds = remember { mutableStateMapOf<String, TabBounds>() }
    val target = currentId?.let { bounds[it] }?.start
    // 앞 항목의 끝을 조금 남겨, 되돌아갈 항목이 있음을 보인다.
    val peek = with(LocalDensity.current) { PeekWidth.roundToPx() }
    LaunchedEffect(target) { if (target != null) scroll.animateScrollTo((target - peek).coerceAtLeast(0)) }
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxHeight()
            .fadingEdges(scroll)
            .horizontalScroll(scroll)
            .drawBehind {
                // 화면을 미는 만큼 밑줄도 옆 탭으로 가고 길이가 바뀐다.
                val tabs = session.entries.map { bounds[it.id] ?: return@drawBehind }
                val under = tabUnderline(tabs, pagerPosition()) ?: return@drawBehind
                val line = 3.dp.toPx()
                drawRect(
                    color = accent,
                    topLeft = Offset(under.start.toFloat(), size.height - line),
                    size = Size(under.width.toFloat(), line)
                )
            }
    ) {
        session.entries.forEachIndexed { index, entry ->
            EntryTab(
                entry = entry,
                isCurrent = index == currentIndex,
                onClick = { onSelect(index) },
                modifier = Modifier.onGloballyPositioned {
                    bounds[entry.id] = TabBounds(it.positionInParent().x.toInt(), it.size.width)
                }
            )
        }
    }
}

@Composable
private fun EntryTab(entry: SessionEntry, isCurrent: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val color = if (isCurrent) colors.onSurface else colors.onSurfaceVariant
    val done = animateFloatAsState(if (entry.isAllDone) 1f else 0f, DodoMotion.base(), label = "tabDone")
    val doneText = stringResource(R.string.session_tab_done, entry.name)
    Box(
        modifier = modifier
            .fillMaxHeight()
            .selectable(selected = isCurrent, role = Role.Tab, onClick = onClick)
            .semantics { if (entry.isAllDone) contentDescription = doneText }
    ) {
        Row(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CheckMark({ done.value }, colors.primary, Modifier.unfoldWidth(DodoSpacing.tiny) { done.value }.size(16.dp))
            Text(
                text = entry.name,
                style = MaterialTheme.typography.titleSmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = TabMaxWidth)
            )
        }
    }
}

/** [fraction]만큼만 자리를 차지한다. 다 펼쳐지면 뒤에 [gap]만큼 띄운다. */
private fun Modifier.unfoldWidth(gap: Dp, fraction: () -> Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val width = ((placeable.width + gap.toPx()) * fraction()).roundToInt()
    layout(width, placeable.height) { placeable.place(0, 0) }
}

internal data class TabBounds(val start: Int, val width: Int)

/** [position]번째(사이면 소수) 탭 아래에 그을 밑줄. */
internal fun tabUnderline(tabs: List<TabBounds>, position: Float): TabBounds? {
    if (tabs.isEmpty()) return null
    val at = position.coerceIn(0f, tabs.lastIndex.toFloat())
    val from = tabs[at.toInt()]
    val to = tabs[(at.toInt() + 1).coerceAtMost(tabs.lastIndex)]
    val fraction = at - at.toInt()
    return TabBounds(lerp(from.start, to.start, fraction), lerp(from.width, to.width, fraction))
}

private fun Modifier.fadingEdges(scroll: ScrollState): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        if (scroll.canScrollForward) {
            val end = Brush.horizontalGradient(
                listOf(Color.Black, Color.Transparent),
                startX = size.width - FadeWidth.toPx(),
                endX = size.width
            )
            drawRect(end, blendMode = BlendMode.DstIn)
        }
        if (scroll.canScrollBackward) {
            val start = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), endX = FadeWidth.toPx())
            drawRect(start, blendMode = BlendMode.DstIn)
        }
    }

/** 몇 번째 항목인지. 누르면 항목 목록이 열린다. */
@Composable
private fun ItemCount(session: ActiveSession, onClick: () -> Unit) {
    val description = stringResource(R.string.session_items_title)
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(start = DodoSpacing.medium, end = DodoSpacing.card),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = numberText(
                stringResource(R.string.session_progress, session.clock.currentIndex + 1, session.entries.size)
            ),
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1
        )
        Icon(painterResource(R.drawable.ic_expand), contentDescription = null, modifier = Modifier.size(20.dp))
    }
}

/** 이번 연습에서 끝낸 세트. 모든 항목을 합친 수다. */
@Composable
private fun DoneSets(session: ActiveSession, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val sets = session.entries.flatMap { it.sets }
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = stringResource(R.string.session_sets),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
        Row {
            Text(
                text = numberText(sets.count { it.isDone }.toString()),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.alignByBaseline()
            )
            Text(
                text = numberText("/${sets.size}"),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.alignByBaseline()
            )
        }
    }
}

/** 흐른 시간. 칸 전체가 일시정지 버튼이다. 항목을 고르기 전에는 멈출 시간이 없어 누를 수 없다. */
@Composable
private fun SessionTime(
    session: ActiveSession,
    now: Long,
    instrumentName: String,
    onPauseToggle: () -> Unit,
    modifier: Modifier
) {
    val isPaused = session.clock.pausedAt != null
    val canPause = session.entries.isNotEmpty()
    val colors = MaterialTheme.colorScheme
    val state = stringResource(if (isPaused) R.string.session_paused else R.string.session_title)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(DodoRadius.button))
            .clickable(enabled = canPause, role = Role.Button, onClick = onPauseToggle)
            .heightIn(min = DodoSpacing.xLarge),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = listOf(state, instrumentName).filter { it.isNotEmpty() }.joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = if (isPaused) colors.primary else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.tiny),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = numberText(formatClock((session.elapsedMs(now) / 1000).toInt())),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1
            )
            if (canPause) {
                Icon(
                    painterResource(if (isPaused) R.drawable.ic_play else R.drawable.ic_pause),
                    stringResource(if (isPaused) R.string.session_resume else R.string.session_pause),
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
