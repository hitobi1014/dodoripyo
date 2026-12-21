package com.dodoripyo.app.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.Sand
import com.dodoripyo.app.core.designsystem.SandSoft
import com.dodoripyo.app.core.designsystem.durationText
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PreviousRecord
import com.dodoripyo.app.domain.model.SessionClock
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionPhase

@Composable
internal fun CurrentItemCard(
    entry: SessionEntry,
    seconds: Int,
    previous: PreviousRecord?,
    onReplace: () -> Unit,
    onRemove: () -> Unit
) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CategoryChip(entry.categoryName, entry.isSongCategory)
                Text(
                    text = stringResource(R.string.session_item_time, formatTime(seconds)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(text = entry.name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = onReplace) {
                    Icon(painterResource(R.drawable.ic_swap), stringResource(R.string.session_replace_item))
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        stringResource(R.string.session_remove_item),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            listOfNotNull(previous?.let { previousText(it, entry.type) }, entry.itemMemo, entry.memo).forEach {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
        style = MaterialTheme.typography.labelMedium,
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
