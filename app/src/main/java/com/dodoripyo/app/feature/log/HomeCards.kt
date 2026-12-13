package com.dodoripyo.app.feature.log

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.GrassCell
import com.dodoripyo.app.core.designsystem.GrassGrid
import com.dodoripyo.app.core.designsystem.GrassLegend
import com.dodoripyo.app.core.designsystem.XpBar
import com.dodoripyo.app.domain.progress.LevelCalculator
import com.dodoripyo.app.domain.progress.Title
import java.time.LocalDate

@Composable
private fun titleText(level: Int): String = stringResource(
    when (LevelCalculator.title(level)) {
        Title.BEGINNER -> R.string.title_beginner
        Title.STUDENT -> R.string.title_student
        Title.PERFORMER -> R.string.title_performer
        Title.SKILLED -> R.string.title_skilled
        Title.MAESTRO -> R.string.title_maestro
    }
)

/** 전체 레벨, 칭호, 연속 연습일, XP 바. */
@Composable
internal fun LevelCard(uiState: HomeUiState) {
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
                            text = stringResource(R.string.home_level, level.level),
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
                Column(horizontalAlignment = Alignment.End) {
                    Caption(stringResource(R.string.home_streak))
                    Text(
                        text = stringResource(R.string.home_streak_days, uiState.streak),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
            XpBar(level.fraction)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Caption(stringResource(R.string.home_xp, level.xp, level.nextLevelXp))
                Caption(stringResource(R.string.home_next_level, level.level + 1, level.remainingXp))
            }
        }
    }
}

/** 연습 잔디와 악기 필터. */
@Composable
internal fun GrassCard(uiState: HomeUiState, onFilter: (String?) -> Unit, onOpenDay: (LocalDate) -> Unit) {
    val cells = uiState.grass.map {
        GrassCell(it.level, stringResource(R.string.home_grass_day, dayText(it.date, uiState.today), it.minutes))
    }
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = stringResource(R.string.home_grass), style = MaterialTheme.typography.titleSmall)
                Caption(stringResource(R.string.home_grass_range))
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
            ) {
                FilterChip(
                    selected = uiState.grassInstrumentId == null,
                    onClick = { onFilter(null) },
                    label = { Text(stringResource(R.string.home_grass_all)) },
                    colors = mintChipColors()
                )
                uiState.instruments.forEach { instrument ->
                    FilterChip(
                        selected = uiState.grassInstrumentId == instrument.id,
                        onClick = { onFilter(instrument.id) },
                        label = { Text(instrument.name) },
                        colors = mintChipColors()
                    )
                }
            }
            GrassGrid(cells = cells, onClick = { onOpenDay(uiState.grass[it].date) })
            GrassLegend(modifier = Modifier.align(Alignment.End))
        }
    }
}

@Composable
private fun mintChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
)

/** 악기 색을 쓰는 레벨 카드. */
@Composable
internal fun GrowthCard(growth: InstrumentGrowth) {
    val color = Color(growth.instrument.color)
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
                    Text(text = growth.instrument.name, style = MaterialTheme.typography.titleSmall)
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
        modifier = Modifier.size(DodoSpacing.xLarge).background(color, CircleShape),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
internal fun Caption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
