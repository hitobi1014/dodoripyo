package com.dodoripyo.app.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.amountText
import com.dodoripyo.app.core.designsystem.chapterText
import com.dodoripyo.app.core.designsystem.dayText
import com.dodoripyo.app.core.designsystem.setText
import com.dodoripyo.app.domain.model.ItemType
import java.time.LocalDate

/** 항목 하나의 지난 기록. */
@Composable
fun ItemHistoryScreen(onBack: () -> Unit, viewModel: ItemHistoryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        DodoTopBar(
            title = uiState.itemName,
            backDescription = stringResource(R.string.back),
            onBack = onBack
        )
        if (uiState.isLoading) return@Column
        if (uiState.entries.isEmpty()) {
            Text(text = stringResource(R.string.history_empty), style = MaterialTheme.typography.bodyMedium)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
            items(uiState.entries, key = { it.sessionId }) { EntryCard(it, uiState.type, uiState.today) }
        }
    }
}

@Composable
private fun EntryCard(entry: ItemHistoryEntry, type: ItemType, today: LocalDate) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
        ) {
            Text(
                text = stringResource(R.string.item_history_head, dayText(entry.date, today), entry.instrumentName),
                style = MaterialTheme.typography.titleSmall
            )
            if (entry.chapters.isNotEmpty()) {
                Text(
                    text = entry.chapters.map { chapterText(it) }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            entry.maxBpm?.let { bpm ->
                val change = entry.bpmChange
                Text(
                    text = if (change == null || change == 0) {
                        stringResource(R.string.item_history_bpm, bpm)
                    } else {
                        stringResource(R.string.item_history_bpm_change, bpm, change)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            entry.sets.forEachIndexed { index, set ->
                Text(
                    text = stringResource(R.string.record_set_line, index + 1, setText(type, set)),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Text(
                text = stringResource(
                    R.string.item_history_total,
                    amountText(type, entry.total),
                    entry.seconds / 60
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
