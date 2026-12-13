package com.dodoripyo.app.feature.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.HistoryRepository
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.PracticeItemRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class ItemHistoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    historyRepository: HistoryRepository,
    itemRepository: PracticeItemRepository,
    instrumentRepository: InstrumentRepository,
    clock: Clock
) : ViewModel() {
    // 라우트 인자 이름과 같다.
    private val itemId: String = checkNotNull(savedStateHandle["itemId"])

    val uiState: StateFlow<ItemHistoryUiState> = combine(
        historyRepository.observeRecords(),
        itemRepository.observeItem(itemId),
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeArchivedInstruments()
    ) { records, item, active, archived ->
        val names = (active + archived).associate { it.id to it.name }
        val entries = itemHistory(records, itemId, names) {
            Instant.ofEpochMilli(it.startedAt).atZone(clock.zone).toLocalDate()
        }
        ItemHistoryUiState(
            isLoading = item == null,
            today = LocalDate.now(clock),
            itemName = item?.name.orEmpty(),
            type = item?.type ?: ItemHistoryUiState().type,
            entries = entries
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), ItemHistoryUiState())
}
