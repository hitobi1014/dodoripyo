package com.dodoripyo.app.feature.session

import androidx.compose.foundation.layout.size
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.ManualSaveResult
import com.dodoripyo.app.data.repository.PracticeItemRepository
import com.dodoripyo.app.data.repository.SaveSessionUseCase
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.ManualEntry
import com.dodoripyo.app.domain.model.PracticeItem
import com.dodoripyo.app.domain.progress.LevelIcon
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ManualEntryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    instrumentRepository: InstrumentRepository,
    itemRepository: PracticeItemRepository,
    private val saveSession: SaveSessionUseCase,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock
) : ViewModel() {
    private val state = MutableStateFlow(ManualEntryUiState())
    val uiState: StateFlow<ManualEntryUiState> = state.asStateFlow()

    private val effectChannel = Channel<ManualEntryEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    private var isSaving = false

    init {
        // 한 시간 전에 시작한 것으로 채워 둔다.
        val start = LocalDateTime.now(clock).minusHours(1).truncatedTo(ChronoUnit.MINUTES)
        // 달력에서 고른 날이 있으면 날짜만 그날로 바꾼다. 라우트 인자 이름과 같다.
        val pickedDate = savedStateHandle.get<String>("date")?.let { LocalDate.parse(it) }
        viewModelScope.launch {
            val instruments = instrumentRepository.observeInstruments().first()
            val defaultId = instrumentRepository.observeDefaultInstrumentId().first()
            state.update {
                it.copy(
                    isLoading = false,
                    today = LocalDate.now(clock),
                    date = pickedDate ?: start.toLocalDate(),
                    time = start.toLocalTime(),
                    instruments = instruments,
                    instrumentId = defaultId ?: instruments.firstOrNull()?.id
                )
            }
        }
        viewModelScope.launch {
            state.map { it.instrumentId }.distinctUntilChanged()
                .flatMapLatest { itemRepository.observePickerGroups(it) }
                .collectLatest { groups -> state.update { it.copy(pickerGroups = groups) } }
        }
    }

    // 값을 고치면 지난 저장 실패 안내는 지운다.
    private fun edit(change: (ManualEntryUiState) -> ManualEntryUiState) =
        state.update { change(it).copy(error = null) }

    fun onDate(date: LocalDate) = edit { it.copy(date = minOf(date, it.today)) }

    fun onTime(time: LocalTime) = edit { it.copy(time = time) }

    fun onMinutes(minutes: String) = edit { it.copy(minutes = minutes) }

    fun onInstrument(id: String) = edit { it.copy(instrumentId = id) }

    fun onMemo(memo: String) = edit { it.copy(memo = memo) }

    fun onPickerOpenChange(isOpen: Boolean) = state.update { it.copy(isPickerOpen = isOpen) }

    fun onPick(item: PracticeItem) = edit {
        val sets = item.targets.map { target -> ManualSetInput.of(item.type, target) }
            .ifEmpty { listOf(ManualSetInput()) }
        val input = ManualItemInput(UUID.randomUUID().toString(), item.id, item.name, item.type, sets)
        it.copy(items = it.items + input, isPickerOpen = false)
    }

    fun onRemoveItem(key: String) = edit { it.copy(items = it.items.filterNot { item -> item.key == key }) }

    fun onSet(key: String, index: Int, set: ManualSetInput) = editSets(key) { sets ->
        sets.mapIndexed { i, old -> if (i == index) set else old }
    }

    /** 마지막 세트를 복사한다. */
    fun onAddSet(key: String) = editSets(key) { it + (it.lastOrNull() ?: ManualSetInput()) }

    fun onRemoveSet(key: String) = editSets(key) { if (it.size > 1) it.dropLast(1) else it }

    private fun editSets(key: String, change: (List<ManualSetInput>) -> List<ManualSetInput>) = edit { old ->
        old.copy(items = old.items.map { if (it.key == key) it.copy(sets = change(it.sets)) else it })
    }

    fun onSave() {
        val form = state.value
        val instrumentId = form.instrumentId
        val items = form.items.mapNotNull { it.toItem() }
        val minutes = form.minutes.toIntOrNull()
        if (instrumentId == null || minutes == null || items.size != form.items.size) {
            state.update { it.copy(showErrors = true) }
            return
        }
        if (isSaving) return
        isSaving = true
        val startedAt = form.date.atTime(form.time).atZone(clock.zone).toInstant().toEpochMilli()
        viewModelScope.launch {
            when (val saved = saveSession.saveManual(ManualEntry(instrumentId, startedAt, minutes, items, form.memo))) {
                is ManualSaveResult.Saved -> state.update { it.copy(result = saved.result) }

                is ManualSaveResult.Rejected -> {
                    state.update { it.copy(error = saved.error, minutesThatDay = saved.minutesThatDay) }
                    isSaving = false
                }
            }
        }
    }

    /** 새로 만난 악기를 홈에 세운다. */
    fun onStandHome(icon: LevelIcon) {
        viewModelScope.launch { settingsRepository.setHomeIcon(icon) }
    }

    /** 권한 시각으로 연습 알림을 켠다. */
    fun onReminderOn(time: LocalTime) {
        viewModelScope.launch { settingsRepository.updateReminder { it.copy(isOn = true, time = time) } }
    }

    fun onDone() {
        viewModelScope.launch { effectChannel.send(ManualEntryEffect.Close) }
    }
}
