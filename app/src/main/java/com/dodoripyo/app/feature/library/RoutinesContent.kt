package com.dodoripyo.app.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.InstrumentChips
import com.dodoripyo.app.domain.model.Routine
import com.dodoripyo.app.domain.model.estimatedSeconds

/** 곡 탭의 "루틴" 세그먼트. */
@Composable
fun RoutinesContent(
    onAddRoutine: () -> Unit,
    onEditRoutine: (String) -> Unit,
    onOpenSession: () -> Unit,
    viewModel: RoutinesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var archivingId by rememberSaveable { mutableStateOf<String?>(null) }
    archivingId?.let { id ->
        AlertDialog(
            onDismissRequest = { archivingId = null },
            title = { Text(stringResource(R.string.routine_archive_title)) },
            text = { Text(stringResource(R.string.routine_archive_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onArchive(id)
                    archivingId = null
                }) { Text(stringResource(R.string.item_archive)) }
            },
            dismissButton = {
                TextButton(onClick = { archivingId = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    var startingId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                RoutinesEffect.OpenSession -> onOpenSession()
            }
        }
    }
    val starting = uiState.sections.flatMap { it.routines }.firstOrNull { it.id == startingId }
    if (starting != null) {
        StartDialog(
            routine = starting,
            uiState = uiState,
            onStart = { instrumentId ->
                startingId = null
                viewModel.onStart(starting.id, instrumentId)
            },
            onContinue = {
                startingId = null
                onOpenSession()
            },
            onDismiss = { startingId = null }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small),
            contentPadding = PaddingValues(bottom = DodoSpacing.fabClearance)
        ) {
            if (!uiState.isLoading && uiState.sections.isEmpty()) {
                item { Muted(stringResource(R.string.routines_empty)) }
            }
            uiState.sections.forEach { section ->
                // 폴더도 즐겨찾기도 없으면 제목 없이 늘어놓는다.
                val needsTitle = section.isFavorite || section.folder != null || uiState.sections.size > 1
                if (needsTitle) {
                    item(key = "s-${section.isFavorite}-${section.folder}") {
                        val title = when {
                            section.isFavorite -> stringResource(R.string.routines_favorites)
                            else -> section.folder ?: stringResource(R.string.routines_no_folder)
                        }
                        Text(text = title, style = MaterialTheme.typography.titleSmall)
                    }
                }
                section.routines.forEach { routine ->
                    item(key = routine.id) {
                        val copyName = stringResource(R.string.routine_copy_name, routine.name)
                        RoutineCard(
                            routine = routine,
                            instrumentName = uiState.instruments.firstOrNull { it.id == routine.instrumentId }?.name,
                            onClick = { onEditRoutine(routine.id) },
                            onToggleFavorite = { viewModel.onToggleFavorite(routine.id, !routine.favorite) },
                            onDuplicate = { viewModel.onDuplicate(routine.id, copyName) },
                            onArchive = { archivingId = routine.id },
                            onStart = { startingId = routine.id }
                        )
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onAddRoutine,
            icon = { Icon(painterResource(R.drawable.ic_add), stringResource(R.string.routines_add)) },
            text = { Text(stringResource(R.string.routines_add)) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = DodoSpacing.screen)
        )
    }
}

@Composable
private fun RoutineCard(
    routine: Routine,
    instrumentName: String?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDuplicate: () -> Unit,
    onArchive: () -> Unit,
    onStart: () -> Unit
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val count = routine.entries.count { !it.isArchivedItem }
    val estimate = estimatedSeconds(routine.entries)
    val summary = listOfNotNull(
        instrumentName,
        stringResource(R.string.categories_count, count),
        estimate?.let { stringResource(R.string.routine_estimate, (it + 59) / 60) }
            ?: stringResource(R.string.routine_no_estimate)
    ).joinToString(" · ")

    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        painterResource(if (routine.favorite) R.drawable.ic_star else R.drawable.ic_star_outline),
                        contentDescription = stringResource(
                            if (routine.favorite) R.string.routine_unfavorite else R.string.routine_favorite
                        ),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Box {
                    IconButton(onClick = { isMenuOpen = true }) {
                        Icon(painterResource(R.drawable.ic_more), stringResource(R.string.routine_more))
                    }
                    DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.routine_duplicate)) },
                            onClick = {
                                isMenuOpen = false
                                onDuplicate()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.item_archive)) },
                            onClick = {
                                isMenuOpen = false
                                onArchive()
                            }
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) { Muted(summary) }
                DodoButton(onClick = onStart, enabled = count > 0) { Text(stringResource(R.string.routine_start)) }
            }
        }
    }
}

/** 악기를 확인하고 시작한다. 이미 연습 중이면 이어서 할지 묻는다. */
@Composable
private fun StartDialog(
    routine: Routine,
    uiState: RoutinesUiState,
    onStart: (String) -> Unit,
    onContinue: () -> Unit,
    onDismiss: () -> Unit
) {
    var pickedId by rememberSaveable { mutableStateOf<String?>(null) }
    val ids = uiState.instruments.map { it.id }
    val selectedId = pickedId ?: routine.instrumentId?.takeIf { it in ids } ?: uiState.defaultInstrumentId
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (uiState.hasActiveSession) stringResource(R.string.session_in_progress) else routine.name)
        },
        text = {
            when {
                uiState.hasActiveSession -> Text(stringResource(R.string.session_already))
                ids.isEmpty() -> Text(stringResource(R.string.log_need_instrument))
                else -> InstrumentChips(uiState.instruments, selectedId) { pickedId = it }
            }
        },
        confirmButton = {
            if (uiState.hasActiveSession) {
                TextButton(onClick = onContinue) { Text(stringResource(R.string.session_continue)) }
            } else {
                TextButton(onClick = { selectedId?.let(onStart) }, enabled = selectedId != null) {
                    Text(stringResource(R.string.routine_start))
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun Muted(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
