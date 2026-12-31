package com.dodoripyo.app.feature.log

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.CoachTarget
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSelectButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.coachTarget
import com.dodoripyo.app.core.designsystem.toOption
import com.dodoripyo.app.domain.model.Routine

/** 악기를 골라 시작한다. 진행 중이면 하단 메뉴 위의 이어서 하기 바가 대신하므로 비워 둔다. */
@Composable
internal fun StartSection(uiState: HomeUiState, actions: HomeActions, onChooseRoutine: () -> Unit) {
    val height = Modifier.height(DodoSpacing.xLarge)
    when {
        uiState.hasActiveSession -> Unit

        uiState.instruments.isEmpty() -> Column(
            modifier = Modifier.coachTarget(CoachTarget.LOG_START),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Text(text = stringResource(R.string.log_need_instrument), style = MaterialTheme.typography.bodyMedium)
            DodoButton(onClick = actions.onOpenInstruments, modifier = height.fillMaxWidth()) {
                Text(stringResource(R.string.log_add_instrument))
            }
        }

        else -> Column(
            modifier = Modifier.coachTarget(CoachTarget.LOG_START),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Caption(stringResource(R.string.log_instrument))
                DodoSelectButton(
                    title = stringResource(R.string.log_instrument),
                    selected = uiState.selectedId,
                    options = uiState.instruments.map { it.toOption() },
                    onSelect = { id -> id?.let(actions.onPickInstrument) }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
                DodoButton(onClick = onChooseRoutine, modifier = height.weight(1f)) {
                    ButtonLabel(R.drawable.ic_tab_songs, R.string.log_start_routine)
                }
                DodoOutlinedButton(onClick = actions.onStartFree, modifier = height.weight(1f)) {
                    ButtonLabel(R.drawable.ic_add, R.string.log_start_free)
                }
            }
        }
    }
}

@Composable
private fun ButtonLabel(icon: Int, label: Int) {
    Icon(painterResource(icon), contentDescription = null)
    Text(text = stringResource(label), modifier = Modifier.padding(start = DodoSpacing.small))
}

@Composable
internal fun RoutineChoices(uiState: HomeUiState, onPick: (Routine) -> Unit) {
    LazyColumn {
        if (uiState.routines.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.routines_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(DodoSpacing.screen)
                )
            }
        }
        items(uiState.routines, key = { it.id }) { routine ->
            val instrument = uiState.instruments.firstOrNull { it.id == uiState.instrumentFor(routine) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(routine) }
                    .padding(horizontal = DodoSpacing.screen, vertical = DodoSpacing.medium)
            ) {
                Text(text = routine.name, style = MaterialTheme.typography.titleSmall)
                Caption(
                    listOfNotNull(
                        instrument?.name,
                        stringResource(R.string.categories_count, routine.entries.count { !it.isArchivedItem })
                    ).joinToString(" · ")
                )
            }
        }
    }
}
