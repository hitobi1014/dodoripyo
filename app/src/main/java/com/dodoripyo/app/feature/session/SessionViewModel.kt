package com.dodoripyo.app.feature.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.PracticeItemRepository
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.PracticeItem
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.service.SessionMetronome
import com.dodoripyo.app.service.SessionNotifier
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val REST_EXTENSION_SECONDS = 15

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SessionViewModel @Inject constructor(
    private val repository: SessionRepository,
    itemRepository: PracticeItemRepository,
    instrumentRepository: InstrumentRepository,
    private val settingsRepository: SettingsRepository,
    private val notifier: SessionNotifier,
    private val metronome: SessionMetronome,
    private val time: Clock
) : ViewModel() {
    private val dialog = MutableStateFlow<SessionDialog?>(null)
    private val shouldAskNotification = MutableStateFlow(false)

    // 다시 그릴 때만 쓰며 시간을 더하지 않는다.
    private val ticker = flow {
        while (true) {
            emit(time.millis())
            delay(250)
        }
    }

    private val instrumentId = repository.observeActive()
        .map { it?.instrumentId }
        .filterNotNull()
        .distinctUntilChanged()

    private val pickerGroups = instrumentId.flatMapLatest { itemRepository.observePickerGroups(it) }

    private val instrumentName = combine(
        instrumentId,
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeArchivedInstruments()
    ) { id, active, archived -> (active + archived).firstOrNull { it.id == id }?.name.orEmpty() }

    private val currentEntry = repository.observeActive()
        .map { session -> session?.let { it.entries.getOrNull(it.clock.currentIndex) } }
        .distinctUntilChangedBy { it?.id }

    private val previous = currentEntry.mapLatest { entry -> entry?.let { repository.previousRecord(it.itemId) } }

    private val miniMetronome = combine(metronome.state, metronome.currentBeat) { state, beat ->
        MiniMetronomeState(state.settings, state.isPlaying, beat)
    }

    private val base: Flow<SessionUiState> = combine(
        repository.observeActive(),
        ticker,
        instrumentName,
        pickerGroups,
        combine(dialog, shouldAskNotification) { open, ask -> open to ask }
    ) { session, now, instrument, groups, (open, ask) ->
        SessionUiState(session, now, instrument, groups, open, ask)
    }

    val uiState: StateFlow<SessionUiState> = combine(base, miniMetronome, previous) { state, mini, record ->
        state.copy(metronome = mini, previous = record)
    }.onEach { state ->
        // 화면을 보는 동안 세트 타이머가 끝나면 바로 체크한다.
        if (state.session?.clock?.isSetTimerDone(state.now) ==
            true
        ) {
            repository.completeSetTimer(bpm = metronome.playingBpm)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SessionUiState())

    private val effectChannel = Channel<SessionEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    init {
        // 항목이 바뀌면 그 항목의 메트로놈 설정을 불러온다.
        viewModelScope.launch {
            currentEntry.collectLatest { entry -> if (entry != null) metronome.load(entry.id) }
        }
        viewModelScope.launch {
            shouldAskNotification.value = !settingsRepository.isNotificationPermissionAsked()
        }
        // 끝났거나 없는 세션의 화면은 닫는다.
        viewModelScope.launch {
            repository.observeActive().first { it == null }
            effectChannel.send(SessionEffect.Close)
        }
    }

    fun onNotificationPermissionAsked() {
        shouldAskNotification.value = false
        edit { settingsRepository.markNotificationPermissionAsked() }
    }

    fun onNotificationPermissionResult() = notifier.refresh()

    fun onExtendRest() = edit { repository.extendRest(REST_EXTENSION_SECONDS) }

    fun onPauseToggle() = edit {
        if (uiState.value.session?.clock?.pausedAt == null) repository.pause() else repository.resume()
    }

    fun onSkipRest() = edit { repository.endRest() }

    fun onSelectEntry(index: Int) {
        dialog.value = null
        edit { repository.moveTo(index) }
    }

    fun onSetDone(setId: String, isDone: Boolean) = edit {
        val bpm = metronome.playingBpm.takeIf { isDone }
        // 메트로놈을 켜고 끝낸 항목에는 그 설정도 남긴다.
        val entryId = uiState.value.currentEntry?.id
        if (bpm != null && entryId != null) metronome.remember(entryId)
        repository.setDone(setId, isDone, bpm = bpm)
    }

    fun onMetronomeToggle() = edit {
        val entryId = uiState.value.currentEntry?.id
        if (!metronome.state.value.isPlaying && entryId != null) metronome.remember(entryId)
        metronome.toggle()
    }

    fun onBpmStep(delta: Int) = editMetronome { it.copy(bpm = it.bpm + delta) }

    fun onBeatTap(beat: Int) = editMetronome { it.withAccentTapped(beat) }

    fun onTimeSignatureChange(beats: Int, unit: Int) = editMetronome { it.withTimeSignature(beats, unit) }

    fun onRhythmChange(rhythm: Rhythm) = editMetronome { it.copy(rhythm = rhythm) }

    private fun editMetronome(transform: (MetronomeSettings) -> MetronomeSettings) = edit {
        val entryId = uiState.value.currentEntry?.id ?: return@edit
        metronome.update(entryId, transform)
    }

    fun onStartSetTimer(setId: String) = edit { repository.startSetTimer(setId) }

    fun onCancelSetTimer() = edit { repository.cancelSetTimer() }

    fun onAddSet(entryId: String) = edit { repository.addSet(entryId) }

    fun onRemoveSet(setId: String) {
        dialog.value = null
        edit { repository.removeSet(setId) }
    }

    /** [actual]이 null이면 회수는 그대로 둔다. */
    fun onSetEdited(setId: String, actual: Int?, bpm: Int?, isDone: Boolean) {
        dialog.value = null
        edit {
            if (actual != null) repository.setActual(setId, actual)
            if (isDone) repository.setBpm(setId, bpm)
        }
    }

    fun onMemoSave(entryId: String, memo: String) {
        dialog.value = null
        edit { repository.setMemo(entryId, memo) }
    }

    fun onReorder(entryIds: List<String>) = edit { repository.reorder(entryIds) }

    fun onPick(item: PracticeItem) {
        dialog.value = null
        edit { repository.addItem(item.id) }
    }

    fun onOpen(target: SessionDialog) {
        dialog.value = target
    }

    fun onDismiss() {
        dialog.value = null
    }

    /** 요약을 보는 동안은 시간을 멈춘다. */
    fun onFinishRequest() {
        val wasPaused = uiState.value.session?.clock?.pausedAt != null
        dialog.value = null
        edit {
            repository.pause()
            effectChannel.send(SessionEffect.OpenSummary(resumeOnContinue = !wasPaused))
        }
    }

    private fun edit(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
