package com.dodoripyo.app.feature.session

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.durationText
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.SessionClock
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionSet

/** 현재 항목의 세트. 줄을 길게 누르면 고치거나 지운다. */
@Composable
internal fun SetList(
    entry: SessionEntry,
    clock: SessionClock,
    now: Long,
    onSetDone: (String, Boolean) -> Unit,
    onStartTimer: (String) -> Unit,
    onCancelTimer: () -> Unit,
    onEdit: (String) -> Unit,
    onAddSet: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = stringResource(R.string.session_sets), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(R.string.session_sets_done, entry.sets.count { it.isDone }, entry.sets.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val currentId = entry.sets.firstOrNull { !it.isDone }?.id
        entry.sets.forEachIndexed { index, set ->
            val isRunning = clock.setTimerSetId == set.id
            SetRow(
                number = index + 1,
                set = set,
                type = entry.type,
                isCurrent = set.id == currentId,
                remaining = if (isRunning) remainingSeconds(clock.setTimerRemainingMs(now)) else null,
                onButton = {
                    when {
                        set.isDone -> onSetDone(set.id, false)
                        entry.type == ItemType.REPS -> onSetDone(set.id, true)
                        isRunning -> onCancelTimer()
                        else -> onStartTimer(set.id)
                    }
                },
                onEdit = { onEdit(set.id) }
            )
        }
        AddSetButton(onAddSet)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SetRow(
    number: Int,
    set: SessionSet,
    type: ItemType,
    isCurrent: Boolean,
    remaining: Int?,
    onButton: () -> Unit,
    onEdit: () -> Unit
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
                .combinedClickable(
                    onClick = {},
                    onLongClickLabel = stringResource(R.string.session_edit_set),
                    onLongClick = onEdit
                )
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
                val note = if (remaining != null) {
                    stringResource(R.string.session_timer_left, formatTime(remaining))
                } else {
                    listOfNotNull(actual, bpm).joinToString(" · ").ifEmpty { null }
                }
                if (note != null) {
                    Text(text = note, style = MaterialTheme.typography.bodySmall, color = colors.primary)
                }
            }
            SetButton(number, set.isDone, type, remaining != null, onButton)
        }
    }
}

@Composable
private fun SetButton(number: Int, isDone: Boolean, type: ItemType, isRunning: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(
        when {
            isDone -> R.string.session_uncheck
            type == ItemType.REPS -> R.string.session_check
            isRunning -> R.string.session_timer_stop
            else -> R.string.session_timer_start
        },
        number
    )
    Surface(
        modifier = Modifier.size(48.dp),
        shape = CircleShape,
        color = if (isDone) colors.primary else colors.surface,
        border = if (isDone) null else BorderStroke(2.dp, colors.outline)
    ) {
        Box(
            // 이름을 누르는 곳에 붙여야 행에 합쳐지지 않는다.
            modifier = Modifier.clickable(onClick = onClick).semantics { contentDescription = description },
            contentAlignment = Alignment.Center
        ) {
            val icon = when {
                isDone -> R.drawable.ic_check
                type == ItemType.REPS -> null
                isRunning -> R.drawable.ic_stop
                else -> R.drawable.ic_play
            }
            if (icon != null) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = if (isDone) colors.onPrimary else colors.primary
                )
            }
        }
    }
}

@Composable
private fun AddSetButton(onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .drawBehind {
                drawRoundRect(
                    color = color,
                    cornerRadius = CornerRadius(DodoRadius.card.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f)))
                )
            }
            .heightIn(min = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.session_add_set),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
