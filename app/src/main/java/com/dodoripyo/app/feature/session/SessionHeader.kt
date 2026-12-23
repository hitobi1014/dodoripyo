package com.dodoripyo.app.feature.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.ActiveSession

@Composable
internal fun SessionHeader(
    session: ActiveSession,
    now: Long,
    instrumentName: String,
    onCollapse: () -> Unit,
    onPauseToggle: () -> Unit,
    onFinish: () -> Unit
) {
    val isPaused = session.clock.pausedAt != null
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = DodoSpacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onCollapse) {
            Icon(painterResource(R.drawable.ic_expand), stringResource(R.string.session_collapse))
        }
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            val state = stringResource(if (isPaused) R.string.session_paused else R.string.session_title)
            Text(
                text = listOf(state, instrumentName).filter { it.isNotEmpty() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = numberText(formatClock((session.elapsedMs(now) / 1000).toInt())),
                    style = MaterialTheme.typography.titleLarge
                )
                if (session.entries.isEmpty()) {
                    // 항목을 고르기 전에는 멈출 시간이 없다. 시간이 가는 것처럼 보이지 않게 비워 두되 자리는 지킨다.
                    Spacer(Modifier.size(48.dp))
                } else {
                    IconButton(onClick = onPauseToggle) {
                        Icon(
                            painterResource(if (isPaused) R.drawable.ic_play else R.drawable.ic_pause),
                            stringResource(if (isPaused) R.string.session_resume else R.string.session_pause),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        DodoOutlinedButton(onClick = onFinish) {
            Text(stringResource(R.string.session_finish))
        }
    }
}

private const val MAX_DOTS = 10

/** 점을 [max]개까지만 그릴 때 보여 줄 첫 항목 번호. 지금 항목이 창의 가운데쯤 오게 한다. */
internal fun dotWindowStart(current: Int, total: Int, max: Int = MAX_DOTS): Int =
    (current - max / 2).coerceIn(0, (total - max).coerceAtLeast(0))

/** 항목 진행 표시. `2 / 4`와 점(지난 항목 ●, 지금 항목 ▬, 남은 항목 ○), 오른쪽 버튼으로 항목 목록을 연다. */
@Composable
internal fun ProgressRow(session: ActiveSession, onClick: () -> Unit) {
    val total = session.entries.size
    val current = session.clock.currentIndex
    val position = if (total == 0) 0 else current + 1
    val label = stringResource(R.string.session_progress, position, total)
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp).padding(bottom = DodoSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val start = dotWindowStart(current, total)
            session.entries.drop(start).take(MAX_DOTS).forEachIndexed { offset, entry ->
                val index = start + offset
                val dot = Modifier.height(8.dp)
                when {
                    index == current -> Box(dot.width(22.dp).background(colors.primary, CircleShape))
                    entry.isAllDone -> Box(dot.width(8.dp).background(colors.primary, CircleShape))
                    else -> Box(dot.width(8.dp).border(1.5.dp, colors.outline, CircleShape))
                }
            }
        }
        // 시안처럼 테두리 있는 정사각 버튼.
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(DodoRadius.button),
            color = colors.surfaceVariant,
            border = BorderStroke(1.dp, colors.outline)
        ) {
            Box(modifier = Modifier.clickable(onClick = onClick), contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(R.drawable.ic_list),
                    stringResource(R.string.session_items_title),
                    tint = colors.primary
                )
            }
        }
    }
}
