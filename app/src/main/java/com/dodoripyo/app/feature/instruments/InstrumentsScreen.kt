package com.dodoripyo.app.feature.instruments

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.instrumentColor
import com.dodoripyo.app.domain.model.Instrument

// 편집 창이 새 악기를 만드는 중이라는 표시.
private const val NEW_INSTRUMENT = ""

@Composable
fun InstrumentsScreen(onBack: () -> Unit, viewModel: InstrumentsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }

    editingId?.let { id ->
        val target = uiState.instruments.firstOrNull { it.id == id }
        InstrumentDialog(
            instrument = target,
            isDefault = target != null && target.id == uiState.defaultInstrumentId,
            onSave = { name, color ->
                viewModel.onSave(target?.id, name, color)
                editingId = null
            },
            onSetDefault = {
                viewModel.onSetDefault(id)
                editingId = null
            },
            onArchive = {
                viewModel.onArchive(id)
                editingId = null
            },
            onDismiss = { editingId = null }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = DodoSpacing.screen,
                end = DodoSpacing.screen,
                top = DodoSpacing.screen,
                bottom = DodoSpacing.fabClearance
            ),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            item {
                DodoTopBar(stringResource(R.string.instruments_title), stringResource(R.string.back), onBack)
            }
            if (!uiState.isLoading && uiState.instruments.isEmpty()) {
                item { Muted(stringResource(R.string.instruments_empty)) }
            }
            items(uiState.instruments, key = { it.id }) { instrument ->
                InstrumentRow(instrument, onClick = { editingId = instrument.id }) {
                    if (instrument.id == uiState.defaultInstrumentId) {
                        Muted(stringResource(R.string.instruments_default))
                    }
                }
            }
            if (uiState.archived.isNotEmpty()) {
                item { Muted(stringResource(R.string.instruments_archived)) }
                items(uiState.archived, key = { it.id }) { instrument ->
                    InstrumentRow(instrument, onClick = null) {
                        TextButton(onClick = { viewModel.onUnarchive(instrument.id) }) {
                            Text(stringResource(R.string.instruments_unarchive))
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { editingId = NEW_INSTRUMENT },
            // 확장 버튼은 글자의 접근성 정보를 지우므로 아이콘에 이름을 준다.
            icon = { Icon(painterResource(R.drawable.ic_add), stringResource(R.string.instruments_add)) },
            text = { Text(stringResource(R.string.instruments_add)) },
            containerColor = MaterialTheme.colorScheme.onSurface,
            contentColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.align(Alignment.BottomEnd).padding(DodoSpacing.screen)
        )
    }
}

@Composable
private fun InstrumentRow(instrument: Instrument, onClick: (() -> Unit)?, trailing: @Composable () -> Unit) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .clickable(enabled = onClick != null) { onClick?.invoke() }
                .heightIn(min = 64.dp)
                .padding(horizontal = DodoSpacing.card),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(20.dp).background(instrumentColor(instrument.color), CircleShape))
            Text(
                text = instrument.name,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            trailing()
        }
    }
}

@Composable
private fun Muted(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
