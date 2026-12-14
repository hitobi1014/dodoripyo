package com.dodoripyo.app.feature.log

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.Routine

/** 진행 중이면 이어하기, 아니면 악기를 골라 시작한다. */
@Composable
internal fun StartSection(uiState: HomeUiState, actions: HomeActions, onChooseRoutine: () -> Unit) {
    val height = Modifier.height(DodoSpacing.xLarge)
    when {
        uiState.hasActiveSession -> DodoCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(DodoSpacing.card),
                verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
            ) {
                Text(text = stringResource(R.string.session_in_progress), style = MaterialTheme.typography.titleSmall)
                Button(onClick = actions.onOpenSession, modifier = height.fillMaxWidth()) {
                    Text(stringResource(R.string.session_continue))
                }
            }
        }

        uiState.instruments.isEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
            Text(text = stringResource(R.string.log_need_instrument), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = actions.onOpenInstruments, modifier = height.fillMaxWidth()) {
                Text(stringResource(R.string.log_add_instrument))
            }
        }

        else -> Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Caption(stringResource(R.string.log_instrument))
                InstrumentSelector(uiState.instruments, uiState.selectedId, actions.onPickInstrument)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
                val shape = RoundedCornerShape(DodoRadius.button)
                Button(onClick = onChooseRoutine, modifier = height.weight(1f), shape = shape) {
                    ButtonLabel(R.drawable.ic_tab_songs, R.string.log_start_routine)
                }
                OutlinedButton(
                    onClick = actions.onStartFree,
                    modifier = height.weight(1f),
                    shape = shape,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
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
private fun InstrumentSelector(instruments: List<Instrument>, selectedId: String?, onSelect: (String) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    val selected = instruments.firstOrNull { it.id == selectedId }
    Box {
        OutlinedButton(onClick = { isOpen = true }) {
            if (selected != null) {
                Box(
                    modifier = Modifier
                        .padding(end = DodoSpacing.small)
                        .size(DodoSpacing.medium)
                        .background(Color(selected.color), CircleShape)
                )
                Text(selected.name)
            }
            Icon(painterResource(R.drawable.ic_expand), contentDescription = null)
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            instruments.forEach { instrument ->
                DropdownMenuItem(
                    text = { Text(instrument.name) },
                    onClick = {
                        isOpen = false
                        onSelect(instrument.id)
                    }
                )
            }
        }
    }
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
