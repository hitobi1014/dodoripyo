package com.dodoripyo.app.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoButton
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
                    text = numberText(formatClock((session.clock.elapsedMs(now) / 1000).toInt())),
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onPauseToggle) {
                    Icon(
                        painterResource(if (isPaused) R.drawable.ic_play else R.drawable.ic_pause),
                        stringResource(if (isPaused) R.string.session_resume else R.string.session_pause),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        DodoButton(
            onClick = onFinish,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.onSurface,
                contentColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Text(stringResource(R.string.session_finish))
        }
    }
}

/** 항목 진행 막대. 누르면 항목 목록을 연다. */
@Composable
internal fun ProgressRow(session: ActiveSession, onClick: () -> Unit) {
    val total = session.entries.size
    val position = if (total == 0) 0 else session.clock.currentIndex + 1
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.session_items_title), onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(bottom = DodoSpacing.small),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.session_progress, position, total),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        session.entries.forEachIndexed { index, entry ->
            val color = when {
                entry.isAllDone -> MaterialTheme.colorScheme.primary
                index == session.clock.currentIndex -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            Box(
                modifier = Modifier.weight(
                    1f
                ).height(DodoSpacing.small).background(color, RoundedCornerShape(DodoRadius.bar))
            )
        }
    }
}
