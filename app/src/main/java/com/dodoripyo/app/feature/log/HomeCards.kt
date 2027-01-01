package com.dodoripyo.app.feature.log

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.CoachTarget
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.GrassCell
import com.dodoripyo.app.core.designsystem.GrassGrid
import com.dodoripyo.app.core.designsystem.GrassLegend
import com.dodoripyo.app.core.designsystem.GrassPop
import com.dodoripyo.app.core.designsystem.RollingNumber
import com.dodoripyo.app.core.designsystem.coachTarget
import com.dodoripyo.app.core.designsystem.dayText
import com.dodoripyo.app.core.designsystem.numberText
import java.time.LocalDate

/** 연속 연습일. 저장하고 처음 왔을 때 [from]에서 한 번 굴러간다. */
@Composable
internal fun StreakCard(streak: Int, from: Int? = null) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.card),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Caption(stringResource(R.string.home_streak))
            // 값이 바뀔 때마다 새로 만들어, 따로 알려 줄 때만 굴린다.
            key(streak) {
                var shown by remember { mutableIntStateOf(from ?: streak) }
                LaunchedEffect(Unit) { shown = streak }
                RollingNumber(shown, MaterialTheme.typography.titleLarge) {
                    numberText(stringResource(R.string.home_streak_days, it))
                }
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
    DodoCard(modifier = Modifier.fillMaxWidth().coachTarget(CoachTarget.LOG_GRASS)) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = stringResource(R.string.home_grass), style = MaterialTheme.typography.titleSmall)
                Caption(stringResource(R.string.home_grass_range))
            }
            InstrumentFilter(uiState.instruments, uiState.grassInstrumentId, onFilter)
            GrassGrid(
                cells = cells,
                onClick = { onOpenDay(uiState.grass[it].date) },
                lastCellPop = rememberTodayPop(uiState)
            )
            GrassLegend(modifier = Modifier.align(Alignment.End))
        }
    }
}

private const val TODAY_POP_MS = 350

/** 저장하고 처음 왔을 때 오늘 칸이 튀어 오르며 진해지는 움직임. 없으면 null. */
@Composable
private fun rememberTodayPop(uiState: HomeUiState): GrassPop? {
    // 보여 준 뒤 축하가 사라져도 하던 움직임은 끝까지 한다.
    val from = remember(uiState.todayGrass) { uiState.celebration?.grassLevelFrom } ?: return null
    val progress = remember(uiState.todayGrass) { Animatable(0f) }
    LaunchedEffect(progress) { progress.animateTo(1f, tween(TODAY_POP_MS)) }
    return remember(progress) { GrassPop(from) { progress.value } }
}
