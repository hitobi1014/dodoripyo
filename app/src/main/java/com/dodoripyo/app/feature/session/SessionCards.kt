package com.dodoripyo.app.feature.session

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

/** 쉬는 동안의 남은 시간. */
@Composable
internal fun RestBanner(clock: SessionClock, now: Long, onExtend: () -> Unit, onSkip: () -> Unit) {
    if (clock.phase(now) != SessionPhase.RESTING) return
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.primaryContainer, RoundedCornerShape(DodoRadius.card))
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
            Text(
                text = numberText(formatTime(remainingSeconds(clock.restRemainingMs(now)))),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onPrimaryContainer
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
