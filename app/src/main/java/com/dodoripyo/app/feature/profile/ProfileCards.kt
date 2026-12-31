package com.dodoripyo.app.feature.profile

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoValueText
import com.dodoripyo.app.core.designsystem.LevelBadge
import com.dodoripyo.app.core.designsystem.XpBar
import com.dodoripyo.app.core.designsystem.instrumentColor
import com.dodoripyo.app.core.designsystem.levelIconName
import com.dodoripyo.app.core.designsystem.numberText

private val TotalBadgeWidth = 96.dp
private val RowMinHeight = 56.dp
private val DotSize = 12.dp

/** 레벨, 레벨 아이콘, XP 바, 누적 연습. 누르면 내 오케스트라를 연다. */
@Composable
internal fun LevelCard(uiState: ProfileUiState, onOpenOrchestra: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val level = uiState.level
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onOpenOrchestra)
                .padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LevelBadge(level.level, Modifier.width(TotalBadgeWidth))
                Column(modifier = Modifier.weight(1f)) {
                    Caption(stringResource(R.string.profile_level))
                    Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                        Text(
                            text = numberText(stringResource(R.string.home_level, level.level)),
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.alignByBaseline()
                        )
                        Text(
                            text = levelIconName(level.level),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primary,
                            modifier = Modifier.alignByBaseline()
                        )
                    }
                }
            }
            XpBar(level.fraction)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Caption(stringResource(R.string.home_xp, level.xp, level.nextLevelXp))
                Caption(stringResource(R.string.home_next_level, level.level + 1, level.remainingXp))
            }
            HorizontalDivider(color = colors.outlineVariant)
            Row(modifier = Modifier.fillMaxWidth()) {
                Total(R.string.profile_total_time, totalTimeText(uiState.totalMinutes), Modifier.weight(1f))
                Total(
                    R.string.profile_session_count,
                    stringResource(R.string.profile_session_count_value, uiState.sessionCount),
                    Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = colors.outlineVariant)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.orchestra_title),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                DodoValueText(stringResource(R.string.orchestra_short_count, uiState.metCount, uiState.seatCount))
                Icon(painterResource(R.drawable.ic_chevron_right), null, tint = colors.onSurfaceVariant)
            }
        }
    }
}

/** 악기 색 점, 이름, 누적 연습 시간. 레벨은 전체 하나뿐이라 여기에 두지 않는다. */
@Composable
internal fun InstrumentRow(practice: InstrumentPractice, isDefault: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = RowMinHeight).padding(horizontal = DodoSpacing.card),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(DotSize).background(instrumentColor(practice.instrument.color), CircleShape))
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
            Text(
                text = practice.instrument.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).alignByBaseline()
            )
            if (isDefault) {
                Text(
                    text = stringResource(R.string.profile_default),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.alignByBaseline()
                )
            }
        }
        DodoValueText(totalTimeText(practice.minutes))
    }
}

@Composable
private fun Total(label: Int, value: String, modifier: Modifier) {
    Column(modifier = modifier) {
        Caption(stringResource(label))
        Text(text = numberText(value), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun totalTimeText(minutes: Int): String = if (minutes < 60) {
    stringResource(R.string.duration_minutes, minutes)
} else {
    stringResource(R.string.profile_hours_minutes, minutes / 60, minutes % 60)
}
