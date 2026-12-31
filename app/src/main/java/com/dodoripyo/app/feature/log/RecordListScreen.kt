package com.dodoripyo.app.feature.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoSegments
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.HeadingButton
import com.dodoripyo.app.core.designsystem.ListHeading
import com.dodoripyo.app.core.designsystem.dayText
import java.time.LocalDate
import java.time.YearMonth

/** 전체 기록. 달력으로 보다가 날짜순 목록으로 바꿀 수 있다. */
@Composable
fun RecordListScreen(
    onBack: () -> Unit,
    onOpenRecord: (String) -> Unit,
    onAddPast: (LocalDate) -> Unit,
    viewModel: RecordListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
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
        DodoSegments(
            options = listOf(
                RecordView.CALENDAR to stringResource(R.string.history_calendar),
                RecordView.LIST to stringResource(R.string.history_list)
            ),
            selected = uiState.view,
            onSelect = viewModel::onView
        )
        when (uiState.view) {
            RecordView.CALENDAR -> CalendarView(
                uiState = uiState,
                onMonth = viewModel::onMonth,
                onDay = viewModel::onDay,
                onFilter = viewModel::onFilter,
                onOpenRecord = onOpenRecord,
                onAddPast = onAddPast
            )

            RecordView.LIST -> ListView(uiState, viewModel::onFilter, onOpenRecord)
        }
    }
}

@Composable
private fun CalendarView(
    uiState: RecordListUiState,
    onMonth: (YearMonth) -> Unit,
    onDay: (LocalDate) -> Unit,
    onFilter: (String?) -> Unit,
    onOpenRecord: (String) -> Unit,
    onAddPast: (LocalDate) -> Unit
) {
    val month = uiState.month ?: return
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
        contentPadding = PaddingValues(bottom = DodoSpacing.large)
    ) {
        item(key = "calendar") {
            RecordCalendarCard(month, uiState.today, uiState.selectedDate, onMonth, onDay)
        }
        item(key = "totals") {
            InstrumentTotals(month, uiState.instruments.firstOrNull { it.id == uiState.instrumentId }, onFilter)
        }
        val date = uiState.selectedDate ?: return@LazyColumn
        item(key = "day") {
            ListHeading(dayText(date, uiState.today), uiState.selectedRecords.size.takeIf { it > 0 }) {
                AddPastButton { onAddPast(date) }
            }
        }
        if (uiState.selectedRecords.isEmpty()) {
            item(key = "empty") { Caption(stringResource(R.string.calendar_day_empty)) }
        }
        items(uiState.selectedRecords, key = { it.id }) { record ->
            RecentRecordCard(record, uiState.today, showsDate = false) { onOpenRecord(record.id) }
        }
    }
}

@Composable
private fun ListView(uiState: RecordListUiState, onFilter: (String?) -> Unit, onOpenRecord: (String) -> Unit) {
    // 달력에서 고른 날부터 보여 준다. 상세에서 돌아왔을 때는 보던 자리를 그대로 둔다.
    val listState = rememberLazyListState(uiState.selectedDate?.let { startIndexOf(uiState.days, it) } ?: 0)
    InstrumentFilter(uiState.instruments, uiState.instrumentId, onFilter)
    if (uiState.days.isEmpty()) {
        Text(text = stringResource(R.string.history_empty), style = MaterialTheme.typography.bodyMedium)
    }
    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
        contentPadding = PaddingValues(bottom = DodoSpacing.large)
    ) {
        uiState.days.forEach { day ->
            item(key = day.date.toString()) {
                Text(text = dayText(day.date, uiState.today), style = MaterialTheme.typography.titleSmall)
            }
            items(day.records, key = { it.id }) { record ->
                RecentRecordCard(record, uiState.today, showsDate = false) { onOpenRecord(record.id) }
            }
        }
    }
}

@Composable
internal fun AddPastButton(onClick: () -> Unit) =
    HeadingButton(stringResource(R.string.manual_entry), onClick, R.drawable.ic_add)
