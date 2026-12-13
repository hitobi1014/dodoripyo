package com.dodoripyo.app.feature.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.domain.model.SessionClock
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionPhase

@Composable
internal fun CurrentItemCard(entry: SessionEntry, seconds: Int) {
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
            Text(text = entry.name, style = MaterialTheme.typography.headlineSmall)
            listOfNotNull(entry.itemMemo, entry.memo).forEach {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CategoryChip(name: String, isSong: Boolean) {
    if (name.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    Text(
        text = name,
        style = MaterialTheme.typography.labelMedium,
        color = if (isSong) colors.onPrimaryContainer else colors.onSecondaryContainer,
        modifier = Modifier
            .background(
                if (isSong) colors.primaryContainer else colors.secondaryContainer,
                RoundedCornerShape(DodoRadius.chip)
            )
            .padding(horizontal = DodoSpacing.small, vertical = DodoSpacing.tiny)
    )
}

/** 휴식 배너 자리. 남은 시간과 건너뛰기만 있고 나머지는 M4-3에서 채운다. */
@Composable
internal fun RestSlot(clock: SessionClock, now: Long, onSkip: () -> Unit) {
    if (clock.phase(now) != SessionPhase.RESTING) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(DodoRadius.card))
            .padding(horizontal = DodoSpacing.card, vertical = DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.session_resting, formatTime(remainingSeconds(clock.restRemainingMs(now)))),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onSkip) { Text(stringResource(R.string.session_skip_rest)) }
    }
}

/** 미니 메트로놈 자리. M4-4에서 채운다. */
@Composable
internal fun MetronomeSlot() {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
        ) {
            Text(text = stringResource(R.string.session_metronome), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(R.string.session_metronome_soon),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
