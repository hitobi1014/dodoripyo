package com.dodoripyo.app.feature.session

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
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
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.durationText
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.SessionClock
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionSet
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val DeleteRevealWidth = 80.dp
private const val FLING_OPEN_SPEED = -800f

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
    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        if (entry.bookChapters.isNotEmpty()) PickChaptersButton(entry, actions.onPickChapters)
        Row(
            // 번호 바꾸기 버튼에 붙어 보이지 않게 아래 세트 쪽으로 띄운다.
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (entry.bookChapters.isEmpty()) 0.dp else DodoSpacing.medium),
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
        val currentId = entry.sets.firstOrNull { !it.isDone }?.id
        entry.setsByChapter.forEachIndexed { group, sets ->
            sets.first().chapter?.let {
                // 버튼 높이만큼 이미 떨어져 있어 첫 번호 위에는 여백을 더하지 않는다.
                ChapterHeader(it, sets, actions, Modifier.padding(top = if (group == 0) 0.dp else DodoSpacing.small))
            }
            sets.forEachIndexed { index, set ->
                val isRunning = clock.setTimerSetId == set.id
                SwipeRevealRow(
                    deleteLabel = stringResource(R.string.session_delete_set),
                    onDelete = { actions.onRemoveSet(set.id) },
                    onClick = { actions.onEdit(set.id) }
                ) {
                    SetRow(
                        number = index + 1,
                        set = set,
                        type = entry.type,
                        isCurrent = set.id == currentId,
                        remaining = if (isRunning) remainingSeconds(clock.setTimerRemainingMs(now)) else null,
                        onCheck = { actions.onSetDone(set.id, !set.isDone) },
                        onTimer = { if (isRunning) actions.onCancelTimer() else actions.onStartTimer(set.id) }
                    )
                }
            }
        }
        if (entry.chapters.isEmpty()) SetEditBar(entry.sets.size, entry.sets.any { !it.isDone }, actions)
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

/** 행을 왼쪽으로 밀면 같은 높이 그대로 삭제 버튼만 드러난다. 열린 행을 누르면 닫는다. */
@Composable
private fun SwipeRevealRow(
    deleteLabel: String,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val revealPx = with(LocalDensity.current) { DeleteRevealWidth.toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier = Modifier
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
    remaining: Int?,
    onCheck: () -> Unit,
    onTimer: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DodoRadius.card),
        color = if (set.isDone) colors.primaryContainer.copy(alpha = 0.4f) else colors.surface,
        border = BorderStroke(
            if (isCurrent) 1.5.dp else 1.dp,
            if (isCurrent) colors.primary else colors.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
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
                RoundButton(number, RoundKind.Timer(remaining != null), onTimer)
            }
            RoundButton(number, RoundKind.Check(set.isDone), onCheck)
        }
    }
}

private sealed interface RoundKind {
    data class Check(val isDone: Boolean) : RoundKind
    data class Timer(val isRunning: Boolean) : RoundKind
}

@Composable
private fun RoundButton(number: Int, kind: RoundKind, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(
        when (kind) {
            is RoundKind.Check -> if (kind.isDone) R.string.session_uncheck else R.string.session_check
            is RoundKind.Timer -> if (kind.isRunning) R.string.session_timer_stop else R.string.session_timer_start
        },
        number
    )
    val isFilled = kind is RoundKind.Check && kind.isDone
    val isTimer = kind is RoundKind.Timer
    Surface(
        modifier = Modifier.size(48.dp),
        shape = CircleShape,
        color = if (isFilled) colors.primary else colors.surface,
        border = if (isFilled) null else BorderStroke(2.dp, if (isTimer) colors.primary else colors.outline)
    ) {
        Box(
            // 이름을 누르는 곳에 붙여야 행에 합쳐지지 않는다.
            modifier = Modifier.clickable(onClick = onClick).semantics { contentDescription = description },
            contentAlignment = Alignment.Center
        ) {
            val icon = when (kind) {
                is RoundKind.Check -> R.drawable.ic_check.takeIf { kind.isDone }
                is RoundKind.Timer -> if (kind.isRunning) R.drawable.ic_stop else R.drawable.ic_play
            }
            if (icon != null) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = if (isFilled) colors.onPrimary else colors.primary
                )
            }
        }
    }
}

/** 왼쪽은 세트 늘리기·줄이기, 오른쪽은 전체 완료. */
@Composable
private fun SetEditBar(count: Int, hasPending: Boolean, actions: SetActions) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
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
                modifier = Modifier.clickable(enabled = hasPending, onClick = { actions.onCompleteAll(null) }),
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
