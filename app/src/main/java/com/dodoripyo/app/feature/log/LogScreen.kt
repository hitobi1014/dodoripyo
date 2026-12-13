package com.dodoripyo.app.feature.log

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.InstrumentChips
import com.dodoripyo.app.domain.model.Routine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(
    onOpenSettings: () -> Unit,
    onOpenInstruments: () -> Unit,
    onOpenSession: () -> Unit,
    viewModel: LogViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isChoosingRoutine by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                LogEffect.OpenSession -> onOpenSession()
            }
        }
    }
    if (isChoosingRoutine) {
        ModalBottomSheet(
            onDismissRequest = { isChoosingRoutine = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            RoutineChoices(uiState) { routine ->
                isChoosingRoutine = false
                viewModel.onStartRoutine(routine)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            IconButton(onClick = onOpenSettings) {
                Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings_title))
            }
        }
        val buttonModifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)
        when {
            uiState.isLoading -> Unit

            uiState.hasActiveSession -> {
                Text(text = stringResource(R.string.session_in_progress), style = MaterialTheme.typography.titleSmall)
                Button(onClick = onOpenSession, modifier = buttonModifier) {
                    Text(stringResource(R.string.session_continue))
                }
            }

            uiState.instruments.isEmpty() -> {
                Text(text = stringResource(R.string.log_need_instrument), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onOpenInstruments, modifier = buttonModifier) {
                    Text(stringResource(R.string.log_add_instrument))
                }
            }

            else -> {
                Text(text = stringResource(R.string.log_instrument), style = MaterialTheme.typography.titleSmall)
                InstrumentChips(uiState.instruments, uiState.selectedId, viewModel::onPickInstrument)
                Button(onClick = { isChoosingRoutine = true }, modifier = buttonModifier) {
                    Text(stringResource(R.string.log_start_routine))
                }
                OutlinedButton(onClick = viewModel::onStartFree, modifier = buttonModifier) {
                    Text(stringResource(R.string.log_start_free))
                }
            }
        }
        uiState.recent?.let {
            Text(text = stringResource(R.string.log_recent), style = MaterialTheme.typography.titleSmall)
            RecentSessionCard(it, uiState.recentInstrumentName)
        }
    }
}

@Composable
private fun RoutineChoices(uiState: LogUiState, onPick: (Routine) -> Unit) {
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
                Text(
                    text = listOfNotNull(
                        instrument?.name,
                        stringResource(R.string.categories_count, routine.entries.count { !it.isArchivedItem })
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
