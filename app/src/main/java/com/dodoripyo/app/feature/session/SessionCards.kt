package com.dodoripyo.app.feature.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoMotion
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.Sand
import com.dodoripyo.app.core.designsystem.SandSoft
import com.dodoripyo.app.core.designsystem.durationText
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.ItemNote
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PreviousRecord
import com.dodoripyo.app.domain.model.SessionClock
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionPhase
import com.dodoripyo.app.domain.model.shownNote

/** 글자가 줄 높이의 한가운데 오게 한다. 글꼴마다 위아래 여백이 달라 같은 줄의 글자가 어긋나 보이는 것을 막는다. */
private fun TextStyle.centered() = copy(
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
)

/** UI 테스트가 항목 카드를 찾는 표시. */
const val ITEM_CARD_TAG = "session_item_card"

/** 지금 항목. 제목, 요약, 메모를 한 줄씩 두고, 대체·삭제는 제목 옆 작은 버튼이다. */
@Composable
internal fun CurrentItemCard(
    entry: SessionEntry,
    notes: List<ItemNote>,
    previous: PreviousRecord?,
    onMemo: () -> Unit,
    onReplace: () -> Unit,
    onRemove: () -> Unit
) {
    DodoCard(modifier = Modifier.fillMaxWidth().testTag(ITEM_CARD_TAG)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(
                start = DodoSpacing.card,
                top = DodoSpacing.small,
                bottom = DodoSpacing.small
            ),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryChip(entry.categoryName, entry.isSongCategory)
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleLarge.centered(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(modifier = Modifier.padding(end = DodoSpacing.small)) {
                    MiniButton(R.drawable.ic_replace, R.string.session_replace_item, onReplace)
                    MiniButton(R.drawable.ic_delete, R.string.session_remove_item, onRemove)
                }
            }
            val summary = listOfNotNull(previous?.let { previousText(it, entry.type) }, entry.itemMemo)
                .joinToString(" · ")
            if (summary.isNotEmpty()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = DodoSpacing.card)
                )
            }
            MemoRow(notes, onMemo)
        }
    }
}

/** 고정한 메모, 없으면 가장 최근 메모. 누르면 메모 이력이 열리고, 하나도 없으면 쓰라고 안내한다. */
@Composable
private fun MemoRow(notes: List<ItemNote>, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val note = notes.shownNote()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.session_memo_title), onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(end = DodoSpacing.card),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painterResource(if (note?.isPinned == true) R.drawable.ic_pin_filled else R.drawable.ic_edit),
            contentDescription = if (note?.isPinned == true) stringResource(R.string.note_pinned) else null,
            tint = colors.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = note?.body ?: stringResource(R.string.session_memo_add),
            style = MaterialTheme.typography.bodyMedium,
            color = if (note != null) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (notes.isNotEmpty()) {
            Text(
                text = numberText(notes.size.toString()),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** 항목 이름 옆의 작은 그림 버튼. 보이는 칸은 작아도 누르는 자리는 48dp다. */
@Composable
internal fun MiniButton(
    icon: Int,
    label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface
) {
    val colors = MaterialTheme.colorScheme
    IconButton(onClick = onClick, modifier = modifier.width(44.dp)) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(colors.surfaceContainerHigh, RoundedCornerShape(DodoRadius.button))
                .border(1.dp, colors.outline, RoundedCornerShape(DodoRadius.button)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painterResource(icon),
                contentDescription = stringResource(label),
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** 예: "지난번: 5·3·2회 · 84 BPM". */
@Composable
private fun previousText(record: PreviousRecord, type: ItemType): String? {
    val values = when {
        // 여러 번호를 연습했으면 값 대신 번호를 보여 준다. 값은 세트의 최근 기록에 번호마다 있다.
        record.numbers.size > 1 -> stringResource(R.string.session_previous_numbers, record.numbers.joinToString("·"))

        record.values.isEmpty() -> null

        type == ItemType.REPS -> stringResource(R.string.session_previous_reps, record.values.joinToString("·"))

        else -> record.values.map { durationText(it) }.joinToString("·")
    }
    val parts = listOfNotNull(values, record.bpm?.let { stringResource(R.string.session_bpm, it) })
    return if (parts.isEmpty()) null else stringResource(R.string.session_last_time, parts.joinToString(" · "))
}

@Composable
internal fun CategoryChip(name: String, isSong: Boolean) {
    if (name.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    Text(
        text = name,
        style = MaterialTheme.typography.labelMedium.centered(),
        color = if (isSong) colors.onPrimaryContainer else Sand,
        modifier = Modifier
            .background(
                if (isSong) colors.primaryContainer else SandSoft,
                RoundedCornerShape(DodoRadius.chip)
            )
            .padding(horizontal = DodoSpacing.small, vertical = DodoSpacing.tiny)
    )
}

/**
 * 쉬는 동안의 남은 시간. 펼쳐지며 나오고, 끝나면 접힌다. 바탕은 저장된 끝 시각으로 계산한 남은 시간만큼만 칠한다.
 * 접히는 동안에도 간격이 남지 않게 위 여백을 안에 둔다.
 */
@Composable
internal fun RestBanner(clock: SessionClock, now: Long, restSeconds: Int, onExtend: () -> Unit, onSkip: () -> Unit) {
    val isResting = clock.phase(now) == SessionPhase.RESTING
    AnimatedVisibility(
        visible = isResting,
        enter = expandVertically(DodoMotion.expand()) + fadeIn(DodoMotion.expand()),
        exit = shrinkVertically(DodoMotion.expand()) + fadeOut(DodoMotion.expand())
    ) {
        // 건너뛰어 접히는 동안에는 마지막으로 보이던 시간을 둔다.
        val shown = remember { longArrayOf(0L) }
        if (isResting) shown[0] = clock.restRemainingMs(now)
        RestContent(shown[0], restSeconds, onExtend, onSkip, Modifier.padding(top = DodoSpacing.medium))
    }
}

@Composable
private fun RestContent(
    remainingMs: Long,
    restSeconds: Int,
    onExtend: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    // 화면을 다시 그리는 사이를 이어 준다.
    val left = animateFloatAsState(
        restFraction(remainingMs, restSeconds),
        tween(REST_TICK_MS, easing = LinearEasing),
        label = "rest"
    )
    val track = colors.primaryContainer.copy(alpha = 0.4f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DodoRadius.card))
            .background(track)
            .drawBehind { drawRect(colors.primaryContainer, size = Size(size.width * left.value, size.height)) }
            .padding(horizontal = DodoSpacing.card, vertical = DodoSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(R.drawable.ic_timer), contentDescription = null, tint = colors.onPrimaryContainer)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.session_rest),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onPrimaryContainer
            )
            val seconds = remainingSeconds(remainingMs)
            Text(
                text = numberText(formatTime(seconds)),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onPrimaryContainer,
                modifier = Modifier.popOnLastSeconds(seconds)
            )
        }
        DodoButton(
            onClick = onExtend,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.surface,
                contentColor = colors.onPrimaryContainer
            )
        ) { Text(stringResource(R.string.session_extend_rest)) }
        DodoButton(
            onClick = onSkip,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.onPrimaryContainer,
                contentColor = colors.surface
            )
        ) { Text(stringResource(R.string.session_skip_rest)) }
    }
}

/** 마지막 3초는 1초마다 한 번 커졌다 돌아온다. */
@Composable
private fun Modifier.popOnLastSeconds(seconds: Int): Modifier {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(seconds) {
        if (seconds in 1..LAST_SECONDS) {
            scale.snapTo(LAST_SECOND_SCALE)
            scale.animateTo(1f, DodoMotion.expand())
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        transformOrigin = TransformOrigin(0f, 0.5f)
    }
}

private const val LAST_SECONDS = 3
private const val LAST_SECOND_SCALE = 1.2f

/** 연습 화면이 시각을 다시 읽는 간격. */
private const val REST_TICK_MS = 250

/** 휴식이 얼마나 남았는지(0~1). 휴식을 늘려 처음보다 길어지면 가득 찬 것으로 본다. */
internal fun restFraction(remainingMs: Long, restSeconds: Int): Float {
    val total = restSeconds * 1000L
    return if (total <= 0) 1f else (remainingMs.toFloat() / total).coerceIn(0f, 1f)
}
