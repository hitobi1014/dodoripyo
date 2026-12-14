package com.dodoripyo.app.feature.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.dayText

/** 날짜별로 묶은 연습 목록. */
@Composable
fun RecordListScreen(
    onBack: () -> Unit,
    onOpenRecord: (String) -> Unit,
    viewModel: RecordListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    // 상세에서 돌아왔을 때는 보던 자리를 그대로 둔다.
    var hasScrolled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.isLoading) {
        val date = uiState.startDate
        if (!uiState.isLoading && !hasScrolled && date != null) {
            listState.scrollToItem(startIndexOf(uiState.days, date))
            hasScrolled = true
        }
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        DodoTopBar(
            title = stringResource(R.string.history_title),
            backDescription = stringResource(R.string.back),
            onBack = onBack
        )
        if (uiState.isLoading) return@Column
        InstrumentFilter(uiState.instruments, uiState.instrumentId, viewModel::onFilter)
        if (uiState.days.isEmpty()) {
            Text(text = stringResource(R.string.history_empty), style = MaterialTheme.typography.bodyMedium)
        }
        LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
            uiState.days.forEach { day ->
                item(key = day.date.toString()) {
                    Text(text = dayText(day.date, uiState.today), style = MaterialTheme.typography.titleSmall)
                }
                items(day.records, key = { it.id }) { record ->
                    RecentRecordCard(record, uiState.today) { onOpenRecord(record.id) }
                }
            }
        }
    }
}
