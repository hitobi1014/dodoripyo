package com.dodoripyo.app.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.dodoripyo.app.core.designsystem.chapterText
import com.dodoripyo.app.core.designsystem.durationText
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PreviousRecord
import com.dodoripyo.app.domain.model.SessionClock
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionPhase

/** 글자가 줄 높이의 한가운데 오게 한다. 글꼴마다 위아래 여백이 달라 같은 줄의 글자가 어긋나 보이는 것을 막는다. */
private fun TextStyle.centered() = copy(
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
)

/** UI 테스트가 항목 카드를 찾는 표시. */
const val ITEM_CARD_TAG = "session_item_card"

/** 지금 항목. 제목, 요약, 메모를 한 줄씩 두고, 대체·삭제는 더보기 메뉴에 둔다. */
@Composable
internal fun CurrentItemCard(
    entry: SessionEntry,
    seconds: Int,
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
                Text(
                    text = formatTime(seconds),
                    style = MaterialTheme.typography.bodySmall.centered(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ItemMenu(onReplace, onRemove)
            }
            entry.chapter?.let {
                Text(
                    text = chapterText(it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = DodoSpacing.card)
                )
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
            MemoRow(entry.memo, onMemo)
        }
    }
}

/** 이번 연습의 항목 메모. 누르면 고치는 창이 열리고, 비어 있으면 쓰라고 안내한다. */
@Composable
private fun MemoRow(memo: String?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val hasMemo = !memo.isNullOrBlank()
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
            painterResource(R.drawable.ic_edit),
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = if (hasMemo) memo.orEmpty() else stringResource(R.string.session_memo_add),
            style = MaterialTheme.typography.bodyMedium,
            color = if (hasMemo) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ItemMenu(onReplace: () -> Unit, onRemove: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(painterResource(R.drawable.ic_more), stringResource(R.string.session_item_menu))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.session_replace_item)) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_swap), null) },
                onClick = {
                    expanded = false
                    onReplace()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.session_remove_item), color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_delete), null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = {
                    expanded = false
                    onRemove()
                }
            )
        }
    }
}

/** 예: "지난번: 5·3·2회 · 84 BPM · 메모". */
@Composable
private fun previousText(record: PreviousRecord, type: ItemType): String? {
    val values = when {
        record.values.isEmpty() -> null
        type == ItemType.REPS -> stringResource(R.string.session_previous_reps, record.values.joinToString("·"))
        else -> record.values.map { durationText(it) }.joinToString("·")
    }
    val parts = listOfNotNull(values, record.bpm?.let { stringResource(R.string.session_bpm, it) }, record.memo)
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
