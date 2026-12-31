package com.dodoripyo.app.feature.log

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.HistoryRepository
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.domain.progress.XpCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val KEY_MEMO = "memo"

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SessionDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val historyRepository: HistoryRepository,
    instrumentRepository: InstrumentRepository,
    private val clock: Clock
) : ViewModel() {
    // 라우트 인자 이름과 같다.
    private val sessionId: String = checkNotNull(savedStateHandle["sessionId"])

    private val effectChannel = Channel<SessionDetailEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    private val record = historyRepository.observeRecords().map { records -> records.find { it.id == sessionId } }

    private val routineName = record.map { it?.routineId }.flatMapLatest {
        if (it == null) flowOf(null) else historyRepository.observeRoutineName(it)
    }

    private val instruments = combine(
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeArchivedInstruments()
    ) { active, archived -> active + archived }

    val uiState: StateFlow<SessionDetailUiState> = combine(
        record,
        routineName,
        instruments,
        savedStateHandle.getStateFlow<String?>(KEY_MEMO, null)
    ) { record, routine, instruments, draft ->
        // 지우는 동안에는 빈 화면이다.
        if (record == null) return@combine SessionDetailUiState()
        val start = Instant.ofEpochMilli(record.startedAt).atZone(clock.zone)
        val saved = record.memo.orEmpty()
        SessionDetailUiState(
            isLoading = false,
            today = LocalDate.now(clock),
            date = start.toLocalDate(),
            startTime = start.toLocalTime(),
            minutes = record.activeSeconds / 60,
            instrumentName = instruments.find { it.id == record.instrumentId }?.name.orEmpty(),
            routineName = routine,
            isManual = record.isManual,
            xp = XpCalculator.sessionXp(record.activeSeconds, record.routineCompleted),
            items = record.items.filter { it.isPracticed || it.notes.isNotEmpty() },
            memo = draft ?: saved,
            isMemoChanged = draft != null && draft.trim() != saved
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SessionDetailUiState())

    init {
        viewModelScope.launch {
            if (record.first() == null) effectChannel.send(SessionDetailEffect.Close)
        }
    }

    fun onMemoChange(memo: String) {
        savedStateHandle[KEY_MEMO] = memo
    }

    fun onSaveMemo() {
        val memo: String = savedStateHandle[KEY_MEMO] ?: return
        viewModelScope.launch { historyRepository.updateMemo(sessionId, memo, clock.millis()) }
    }

    fun onDelete() {
        viewModelScope.launch {
            historyRepository.delete(sessionId)
            effectChannel.send(SessionDetailEffect.Close)
        }
    }
}
