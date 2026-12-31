package com.dodoripyo.app.feature.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.dodoripyo.app.core.designsystem.coachTarget
import com.dodoripyo.app.core.designsystem.dayText
import com.dodoripyo.app.core.designsystem.numberText
import java.time.LocalDate

/** 연속 연습일. */
@Composable
internal fun StreakCard(streak: Int) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.card),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Caption(stringResource(R.string.home_streak))
            Text(
                text = numberText(stringResource(R.string.home_streak_days, streak)),
                style = MaterialTheme.typography.titleLarge
            )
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
            GrassGrid(cells = cells, onClick = { onOpenDay(uiState.grass[it].date) })
            GrassLegend(modifier = Modifier.align(Alignment.End))
        }
    }
}
