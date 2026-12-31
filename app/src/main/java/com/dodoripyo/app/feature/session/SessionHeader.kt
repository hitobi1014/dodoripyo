package com.dodoripyo.app.feature.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.ActiveSession

private val ProgressWidth = 88.dp
private val FinishPadding = PaddingValues(horizontal = 14.dp)

/** 화면 맨 위 한 줄. 접기, 시간(누르면 멈춤), 항목 진행(누르면 목록), 종료. */
@Composable
internal fun SessionHeader(
    session: ActiveSession,
    now: Long,
    instrumentName: String,
    onCollapse: () -> Unit,
    onPauseToggle: () -> Unit,
    onOpenItems: () -> Unit,
    onFinish: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = DodoSpacing.tiny, bottom = DodoSpacing.small),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 아이콘 둘레의 빈 곳만큼 왼쪽으로 당겨 아래 카드와 줄을 맞춘다.
        IconButton(onClick = onCollapse, modifier = Modifier.width(36.dp).offset(x = (-6).dp)) {
            Icon(painterResource(R.drawable.ic_expand), stringResource(R.string.session_collapse))
        }
        SessionTime(session, now, instrumentName, onPauseToggle, Modifier.weight(1f))
        ProgressButton(session, onOpenItems)
        DodoOutlinedButton(onClick = onFinish, contentPadding = FinishPadding) {
            Text(stringResource(R.string.session_finish))
        }
    }
}

/** 흐른 시간. 줄 전체가 일시정지 버튼이다. 항목을 고르기 전에는 멈출 시간이 없어 누를 수 없다. */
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

private const val MAX_DOTS = 10

/** 점을 [max]개까지만 그릴 때 보여 줄 첫 항목 번호. 지금 항목이 창의 가운데쯤 오게 한다. */
internal fun dotWindowStart(current: Int, total: Int, max: Int = MAX_DOTS): Int =
    (current - max / 2).coerceIn(0, (total - max).coerceAtLeast(0))

/** 몇 번째 항목인지 보여 주고, 누르면 항목 목록을 여는 버튼. 위에는 `2 / 4`, 아래에는 항목마다 한 칸씩. */
@Composable
private fun ProgressButton(session: ActiveSession, onClick: () -> Unit) {
    val total = session.entries.size
    val position = if (total == 0) 0 else session.clock.currentIndex + 1
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.session_items_title)
    Surface(
        onClick = onClick,
        modifier = Modifier.width(ProgressWidth).semantics { contentDescription = description },
        shape = RoundedCornerShape(DodoRadius.button),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline)
    ) {
        Column(
            modifier = Modifier.height(DodoSpacing.xLarge).padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(R.drawable.ic_setlist),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = numberText(stringResource(R.string.session_progress, position, total)),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    modifier = Modifier.weight(1f).padding(start = DodoSpacing.tiny)
                )
            }
            ProgressCells(session)
        }
    }
}

/** 끝낸 항목은 채우고, 지금 항목은 길게, 남은 항목은 빈 칸으로 그린다. */
@Composable
private fun ProgressCells(session: ActiveSession) {
    val current = session.clock.currentIndex
    val start = dotWindowStart(current, session.entries.size)
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth().height(5.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        session.entries.drop(start).take(MAX_DOTS).forEachIndexed { offset, entry ->
            val isCurrent = start + offset == current
            val cell = Modifier.weight(if (isCurrent) 2.5f else 1f).height(5.dp)
            if (isCurrent || entry.isAllDone) {
                Box(cell.background(colors.primary.copy(alpha = if (isCurrent) 1f else DONE_ALPHA), CircleShape))
            } else {
                Box(cell.border(1.dp, colors.outline, CircleShape))
            }
        }
    }
}

private const val DONE_ALPHA = 0.55f
