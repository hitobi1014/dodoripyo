package com.dodoripyo.app.feature.session

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.CheckMark
import com.dodoripyo.app.core.designsystem.DodoHaptic
import com.dodoripyo.app.core.designsystem.DodoMotion
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.durationText
import com.dodoripyo.app.core.designsystem.rememberDodoHaptics
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.SessionClock
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionSet
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val DeleteRevealWidth = 80.dp
private const val FLING_OPEN_SPEED = -800f
private val RoundSize = 48.dp

/** 세트를 끝냈을 때 원이 차고 색이 번지는 시간. */
private const val COMPLETE_MS = 260

/** 원이 이만큼 찼을 때 체크를 긋기 시작한다. */
private const val CHECK_FROM = 0.35f

/** 사용자가 고르는 세트 행 하나에 붙는 동작 모음. */
internal class SetActions(
    val onSetDone: (String, Boolean) -> Unit,
    val onStartTimer: (String) -> Unit,
    val onCancelTimer: () -> Unit,
    val onEdit: (String) -> Unit,
    val onRemoveSet: (String) -> Unit,
    // 교재 항목이면 어느 번호의 세트인지 함께 받는다.
    val onAddSet: (chapterId: String?) -> Unit,
    val onRemoveLastSet: (chapterId: String?) -> Unit,
    val onCompleteAll: (chapterId: String?) -> Unit,
    val onPickChapters: () -> Unit
)

/**
 * 현재 항목의 세트. 행을 누르면 값을 고치는 시트가 열리고, 왼쪽으로 밀면 삭제 버튼이 나온다.
 * 교재 항목이면 고른 번호마다 묶어서 보여 준다.
 */
@Composable
internal fun SetList(entry: SessionEntry, clock: SessionClock, now: Long, actions: SetActions) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberDodoHaptics()
    val currentId = entry.sets.firstOrNull { !it.isDone }?.id
    val frame = rememberCurrentSetFrame(currentId)
    val stagger = remember { CompletionStagger() }
    stagger.update(entry.sets.filter { it.isDone }.map { it.id })
    Column(modifier = Modifier.drawCurrentSetFrame(frame, colors.primary)) {
        if (entry.bookChapters.isNotEmpty()) PickChaptersButton(entry, actions.onPickChapters)
        Row(
            // 번호 바꾸기 버튼에 붙어 보이지 않게 아래 세트 쪽으로 띄운다.
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (entry.bookChapters.isEmpty()) 0.dp else DodoSpacing.medium + DodoSpacing.small),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(R.string.session_sets), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(R.string.session_sets_done, entry.sets.count { it.isDone }, entry.sets.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        entry.setsByChapter.forEachIndexed { group, sets ->
            sets.first().chapter?.let {
                // 버튼 높이만큼 이미 떨어져 있어 첫 번호 위에는 여백을 더 두지 않는다.
                val gap = if (group == 0) DodoSpacing.small else DodoSpacing.small * 2
                ChapterHeader(it, sets, actions, Modifier.padding(top = gap))
            }
            key(sets.first().chapterId) {
                ExpandingRows(sets, keyOf = { it.id }) { index, set ->
                    val isRunning = clock.setTimerSetId == set.id
                    SwipeRevealRow(
                        deleteLabel = stringResource(R.string.session_delete_set),
                        onDelete = { actions.onRemoveSet(set.id) },
                        onClick = { actions.onEdit(set.id) },
                        modifier = frame.row(set.id).bringIntoViewWhen(set.id == currentId)
                    ) {
                        SetRow(
                            number = index + 1,
                            set = set,
                            type = entry.type,
                            isCurrent = frame.isSettled(set.id),
                            completeDelay = stagger.delayOf(set.id),
                            remaining = if (isRunning) remainingSeconds(clock.setTimerRemainingMs(now)) else null,
                            onCheck = {
                                if (!set.isDone) haptics.perform(DodoHaptic.COMPLETE)
                                actions.onSetDone(set.id, !set.isDone)
                            },
                            onTimer = { if (isRunning) actions.onCancelTimer() else actions.onStartTimer(set.id) }
                        )
                    }
                }
            }
        }
        if (entry.chapters.isEmpty()) {
            SetEditBar(
                entry.sets.size,
                entry.sets.any {
                    !it.isDone
                },
                actions,
                Modifier.padding(top = DodoSpacing.small)
            )
        }
    }
}

/** 고른 번호와, 번호를 바꾸는 버튼. 예: "1·2·3·4번 연습 중". */
@Composable
private fun PickChaptersButton(entry: SessionEntry, onClick: () -> Unit) {
    val numbers = entry.chapters.joinToString("·") { it.number.toString() }
    DodoOutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(painterResource(R.drawable.ic_book), contentDescription = null, modifier = Modifier.size(18.dp))
        Text(
            text = if (numbers.isEmpty()) {
                stringResource(R.string.session_numbers_pick)
            } else {
                stringResource(R.string.session_numbers_change, numbers)
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = DodoSpacing.small)
        )
    }
}

/** 할 차례가 된 세트가 화면 밖이면 보이는 곳까지 굴린다. 화면을 처음 열 때는 굴리지 않는다. */
@Composable
private fun Modifier.bringIntoViewWhen(isCurrent: Boolean): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val wasCurrent = remember { booleanArrayOf(isCurrent) }
    LaunchedEffect(isCurrent) {
        if (isCurrent && !wasCurrent[0]) requester.bringIntoView()
        wasCurrent[0] = isCurrent
    }
    return bringIntoViewRequester(requester)
}

/** 행을 왼쪽으로 밀면 같은 높이 그대로 삭제 버튼만 드러난다. 열린 행을 누르면 닫는다. */
@Composable
private fun SwipeRevealRow(
    deleteLabel: String,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val revealPx = with(LocalDensity.current) { DeleteRevealWidth.toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DodoRadius.card))
    ) {
        if (offset.value < 0f) {
            Box(
                modifier = Modifier.matchParentSize().background(colors.error),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .width(DeleteRevealWidth)
                        .fillMaxHeight()
                        .clickable(onClickLabel = deleteLabel, onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painterResource(R.drawable.ic_delete), contentDescription = deleteLabel, tint = colors.onError)
                }
            }
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .background(colors.background)
                .pointerInput(revealPx) {
                    // 닫힌 행을 왼쪽으로, 열린 행을 오른쪽으로 밀 때만 가져간다. 나머지 좌우 드래그는 항목 넘기기에 맡긴다.
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val tracker = VelocityTracker()
                        val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                            val opens = over < 0 && offset.value == 0f
                            val closes = over > 0 && offset.value < 0f
                            if (opens || closes) change.consume()
                        } ?: return@awaitEachGesture
                        tracker.addPosition(slop.uptimeMillis, slop.position)
                        val finished = horizontalDrag(slop.id) { change ->
                            tracker.addPosition(change.uptimeMillis, change.position)
                            val target = (offset.value + change.positionChange().x).coerceIn(-revealPx, 0f)
                            scope.launch { offset.snapTo(target) }
                            change.consume()
                        }
                        if (finished) {
                            val velocity = tracker.calculateVelocity().x
                            val open = offset.value < -revealPx / 2 || velocity < FLING_OPEN_SPEED
                            scope.launch { offset.animateTo(if (open) -revealPx else 0f) }
                        }
                    }
                }
                .clickable {
                    if (offset.value < 0f) scope.launch { offset.animateTo(0f) } else onClick()
                }
        ) {
            content()
        }
    }
}

@Composable
private fun SetRow(
    number: Int,
    set: SessionSet,
    type: ItemType,
    isCurrent: Boolean,
    /** 한꺼번에 끝냈을 때 앞 세트를 기다리는 시간(ms). */
    completeDelay: Int,
    remaining: Int?,
    onCheck: () -> Unit,
    onTimer: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val done = animateFloatAsState(
        targetValue = if (set.isDone) 1f else 0f,
        animationSpec = if (set.isDone) tween(COMPLETE_MS, completeDelay) else DodoMotion.quick(),
        label = "setDone"
    )
    val wash = colors.primaryContainer.copy(alpha = 0.4f).compositeOver(colors.background)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DodoRadius.card),
        color = colors.surface,
        border = BorderStroke(
            if (isCurrent) 1.5.dp else 1.dp,
            if (isCurrent) colors.primary else colors.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .drawBehind {
                    // 체크한 자리에서 줄 전체로 색이 번진다.
                    if (done.value > 0f) {
                        val check = Offset(size.width - (DodoSpacing.card + RoundSize / 2).toPx(), size.height / 2)
                        drawCircle(wash, radius = size.width * done.value, center = check)
                    }
                }
                .heightIn(min = 64.dp)
                .padding(horizontal = DodoSpacing.card, vertical = DodoSpacing.small),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.session_set_number, number),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (type == ItemType.REPS) {
                        stringResource(R.string.session_reps, set.target)
                    } else {
                        durationText(set.target)
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                val actual = stringResource(R.string.session_actual, set.actual)
                    .takeIf { type == ItemType.REPS && set.actual != set.target }
                val bpm = set.bpm?.let { stringResource(R.string.session_bpm, it) }
                val held = set.timerRemainingMs
                val note = when {
                    remaining != null -> stringResource(R.string.session_timer_left, formatTime(remaining))
                    held != null -> stringResource(R.string.session_timer_held, formatTime(remainingSeconds(held)))
                    else -> listOfNotNull(actual, bpm).joinToString(" · ").ifEmpty { null }
                }
                if (note != null) {
                    Text(text = note, style = MaterialTheme.typography.bodySmall, color = colors.primary)
                }
            }
            // 시간형은 타이머 버튼 옆에 완료 체크도 둔다. 타이머를 잘못 멈춰도 체크로 끝낼 수 있다.
            if (type == ItemType.TIME && !set.isDone) {
                RoundButton(number, RoundKind.Timer(remaining != null), { 0f }, onTimer)
            }
            RoundButton(number, RoundKind.Check(set.isDone), { done.value }, onCheck)
        }
    }
}

private sealed interface RoundKind {
    data class Check(val isDone: Boolean) : RoundKind
    data class Timer(val isRunning: Boolean) : RoundKind
}

/** [done]은 완료 체크가 얼마나 채워졌는지(0~1). */
@Composable
private fun RoundButton(number: Int, kind: RoundKind, done: () -> Float, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(
        when (kind) {
            is RoundKind.Check -> if (kind.isDone) R.string.session_uncheck else R.string.session_check
            is RoundKind.Timer -> if (kind.isRunning) R.string.session_timer_stop else R.string.session_timer_start
        },
        number
    )
    val ring = if (kind is RoundKind.Timer) colors.primary else colors.outline
    Surface(modifier = Modifier.size(RoundSize), shape = CircleShape, color = colors.surface) {
        Box(
            // 이름을 누르는 곳에 붙여야 행에 합쳐지지 않는다.
            modifier = Modifier
                .clickable(onClick = onClick)
                .semantics { contentDescription = description }
                .drawBehind {
                    val line = 2.dp.toPx()
                    drawCircle(ring, radius = (size.minDimension - line) / 2, style = Stroke(line))
                    drawCircle(colors.primary, radius = size.minDimension / 2 * done())
                },
            contentAlignment = Alignment.Center
        ) {
            when (kind) {
                // 원이 어느 정도 찬 뒤에 획을 긋는다.
                is RoundKind.Check -> CheckMark(
                    progress = { (done() - CHECK_FROM) / (1f - CHECK_FROM) },
                    color = colors.onPrimary,
                    modifier = Modifier.size(24.dp)
                )

                is RoundKind.Timer -> Icon(
                    painterResource(if (kind.isRunning) R.drawable.ic_stop else R.drawable.ic_play),
                    contentDescription = null,
                    tint = colors.primary
                )
            }
        }
    }
}

/** 왼쪽은 세트 늘리기·줄이기, 오른쪽은 전체 완료. */
@Composable
private fun SetEditBar(count: Int, hasPending: Boolean, actions: SetActions, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberDodoHaptics()
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        val dash = colors.outline
        Row(
            modifier = Modifier
                .weight(1f)
                .height(DodoSpacing.xLarge)
                .drawBehind {
                    drawRoundRect(
                        color = dash,
                        cornerRadius = CornerRadius(DodoRadius.card.toPx()),
                        style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f)))
                    )
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { actions.onRemoveLastSet(null) }, enabled = count > 0) {
                Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.session_set_remove_last_cd))
            }
            Text(
                text = stringResource(R.string.session_set_count, count),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center
            )
            IconButton(onClick = { actions.onAddSet(null) }) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.session_set_add_cd))
            }
        }
        Surface(
            modifier = Modifier.size(width = 52.dp, height = DodoSpacing.xLarge),
            shape = RoundedCornerShape(DodoRadius.card),
            color = colors.primaryContainer.copy(alpha = 0.4f),
            border = BorderStroke(1.dp, if (hasPending) colors.primary else colors.outlineVariant)
        ) {
            Box(
                modifier = Modifier.clickable(enabled = hasPending) {
                    haptics.perform(DodoHaptic.COMPLETE)
                    actions.onCompleteAll(null)
                },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_done_all),
                    contentDescription = stringResource(R.string.session_complete_all),
                    tint = if (hasPending) colors.primary else colors.outline
                )
            }
        }
    }
}
