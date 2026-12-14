package com.dodoripyo.app.feature.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.domain.model.Routine
import java.time.LocalDate

/** 홈에서 할 수 있는 일. 미리보기는 빈 값을 쓴다. */
data class HomeActions(
    val onOpenSettings: () -> Unit = {},
    val onOpenInstruments: () -> Unit = {},
    val onOpenSession: () -> Unit = {},
    val onAddPast: () -> Unit = {},
    /** 기록 목록. 악기와 날짜가 null이면 전체를 처음부터 보여 준다. */
    val onOpenList: (String?, LocalDate?) -> Unit = { _, _ -> },
    val onOpenRecord: (String) -> Unit = {},
    val onPickInstrument: (String) -> Unit = {},
    val onGrassFilter: (String?) -> Unit = {},
    val onStartFree: () -> Unit = {},
    val onStartRoutine: (Routine) -> Unit = {}
)

@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenInstruments: () -> Unit,
    onOpenSession: () -> Unit,
    onAddPast: () -> Unit,
    onOpenList: (String?, LocalDate?) -> Unit,
    onOpenRecord: (String) -> Unit,
    onLoaded: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading) onLoaded()
    }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                HomeEffect.OpenSession -> onOpenSession()
            }
        }
    }
    HomeContent(
        uiState,
        HomeActions(
            onOpenSettings = onOpenSettings,
            onOpenInstruments = onOpenInstruments,
            onOpenSession = onOpenSession,
            onAddPast = onAddPast,
            onOpenList = onOpenList,
            onOpenRecord = onOpenRecord,
            onPickInstrument = viewModel::onPickInstrument,
            onGrassFilter = viewModel::onGrassFilter,
            onStartFree = viewModel::onStartFree,
            onStartRoutine = viewModel::onStartRoutine
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeContent(uiState: HomeUiState, actions: HomeActions) {
    var isChoosingRoutine by rememberSaveable { mutableStateOf(false) }
    if (isChoosingRoutine) {
        ModalBottomSheet(
            onDismissRequest = { isChoosingRoutine = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            RoutineChoices(uiState) { routine ->
                isChoosingRoutine = false
                actions.onStartRoutine(routine)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.card)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            IconButton(onClick = actions.onOpenSettings) {
                Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings_title))
            }
        }
        if (uiState.isLoading) return@Column
        if (uiState.hasRecords) {
            LevelCard(uiState)
            GrassCard(uiState, actions.onGrassFilter) { actions.onOpenList(uiState.grassInstrumentId, it) }
        } else {
            EmptyCard()
        }
        StartSection(uiState, actions) { isChoosingRoutine = true }
        if (uiState.instruments.isNotEmpty()) {
            TextButton(onClick = actions.onAddPast, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.manual_entry))
            }
        }
        if (!uiState.hasRecords) {
            // 기록이 없어도 받은 업적은 남는다.
            if (uiState.badges.any { it.count > 0 }) BadgeSection(uiState.badges)
            return@Column
        }

        if (uiState.growth.isNotEmpty()) {
            Text(text = stringResource(R.string.home_growth), style = MaterialTheme.typography.titleSmall)
            uiState.growth.forEach { GrowthCard(it) }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(R.string.log_recent), style = MaterialTheme.typography.titleSmall)
            TextButton(onClick = { actions.onOpenList(null, null) }) { Text(stringResource(R.string.home_see_all)) }
        }
        uiState.recent.forEach { record ->
            RecentRecordCard(record, uiState.today) { actions.onOpenRecord(record.id) }
        }
        BadgeSection(uiState.badges)
    }
}

@Composable
private fun EmptyCard() {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Icon(
                painterResource(R.drawable.ic_music_note),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(text = stringResource(R.string.home_empty_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(R.string.home_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
