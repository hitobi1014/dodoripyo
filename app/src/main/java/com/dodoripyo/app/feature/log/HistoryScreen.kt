package com.dodoripyo.app.feature.log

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
import java.time.LocalDate

/** 끝낸 연습 목록. 읽기만 한다. */
@Composable
fun HistoryScreen(onBack: () -> Unit, viewModel: HistoryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val date = uiState.date
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = DodoSpacing.screen)) {
        DodoTopBar(
            title = if (date == null || uiState.isLoading) {
                stringResource(R.string.history_title)
            } else {
                stringResource(R.string.history_day_title, dayText(date, uiState.today))
            },
            backDescription = stringResource(R.string.history_back),
            onBack = onBack
        )
        if (uiState.isLoading) return@Column
        if (uiState.records.isEmpty()) {
            Text(
                text = stringResource(R.string.history_empty),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = DodoSpacing.medium)
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
            items(uiState.records, key = { it.id }) { HistoryCard(it, uiState.today) }
        }
    }
}

@Composable
private fun HistoryCard(record: RecordSummary, today: LocalDate) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)
        ) {
            Text(
                text = stringResource(
                    R.string.log_recent_line,
                    dayText(record.date, today),
                    record.instrumentName,
                    record.minutes
                ),
                style = MaterialTheme.typography.titleSmall
            )
            record.items.forEach {
                Text(
                    text = stringResource(R.string.history_item, it.name, it.setCount, it.minutes),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            record.memo?.let { Caption(it) }
        }
    }
}
