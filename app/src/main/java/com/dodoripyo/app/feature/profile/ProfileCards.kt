package com.dodoripyo.app.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.XpBar
import com.dodoripyo.app.core.designsystem.instrumentColor
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.core.designsystem.titleText

/** 전체 레벨, 칭호, XP 바, 누적 연습. */
@Composable
internal fun LevelCard(uiState: ProfileUiState) {
    val colors = MaterialTheme.colorScheme
    val level = uiState.level
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleBadge(colors.primaryContainer) {
                    Icon(painterResource(R.drawable.ic_music_note), contentDescription = null, tint = colors.primary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Caption(stringResource(R.string.home_total_level))
                    Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                        Text(
                            text = numberText(stringResource(R.string.home_level, level.level)),
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.alignByBaseline()
                        )
                        Text(
                            text = titleText(level.level),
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
        }
    }
}

/** 악기 색을 쓰는 레벨 카드. */
@Composable
internal fun GrowthCard(growth: InstrumentGrowth, isDefault: Boolean) {
    val color = instrumentColor(growth.instrument.color)
    val level = growth.progress.level
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(DodoSpacing.card),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleBadge(color.copy(alpha = 0.18f)) {
                Text(text = growth.instrument.name.take(1), style = MaterialTheme.typography.titleMedium)
            }
            Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                        Text(text = growth.instrument.name, style = MaterialTheme.typography.titleSmall)
                        if (isDefault) {
                            Text(
                                text = stringResource(R.string.profile_default),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Caption(stringResource(R.string.home_growth_level, level, titleText(level)))
                }
                XpBar(growth.progress.fraction, color = color)
            }
        }
    }
}

@Composable
private fun CircleBadge(color: Color, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.size(DodoSpacing.xLarge).background(color, RoundedCornerShape(DodoRadius.card)),
        contentAlignment = Alignment.Center
    ) { content() }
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
