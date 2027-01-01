package com.dodoripyo.app.feature.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.core.audio.ClickPreviewPlayer
import com.dodoripyo.app.core.audio.TunerEngine
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.ItemNoteRepository
import com.dodoripyo.app.data.repository.PracticeItemRepository
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.PracticeItem
import com.dodoripyo.app.domain.model.SessionEntry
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
import kotlinx.coroutines.flow.flowOf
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
    private val noteRepository: ItemNoteRepository,
    itemRepository: PracticeItemRepository,
    instrumentRepository: InstrumentRepository,
    private val settingsRepository: SettingsRepository,
    private val notifier: SessionNotifier,
    private val metronome: SessionMetronome,
    private val previewPlayer: ClickPreviewPlayer,
    tunerEngine: TunerEngine,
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

    private val instrument = combine(
        instrumentId,
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeArchivedInstruments()
    ) { id, active, archived -> (active + archived).firstOrNull { it.id == id } }

    private val currentEntry = repository.observeActive()
        .map { session -> session?.let { it.entries.getOrNull(it.clock.currentIndex) } }
        .distinctUntilChangedBy { it?.id }

    private val previous = currentEntry.mapLatest { entry -> entry?.let { repository.previousRecord(it.itemId) } }

    private val notes = repository.observeActive()
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { id -> if (id == null) flowOf(emptyMap()) else noteRepository.observeBySession(id) }

    private val recentRecords = dialog
        .map { open -> (open as? SessionDialog.EditSet)?.takeIf { it.recentOf != null } }
        .distinctUntilChanged()
        .mapLatest { open -> open?.recentOf?.let { repository.recentRecords(it, open.chapterId) }.orEmpty() }

    private val miniMetronome = combine(
        metronome.state,
        combine(metronome.currentBeat, metronome.currentUpperBeat, metronome.beatCount, ::Triple),
        metronome.options,
        settingsRepository.practiceAids
    ) { state, (beat, upperBeat, beatCount), options, aids ->
        MiniMetronomeState(
            settings = state.settings,
            // 메트로놈 탭에서 켠 폴리리듬은 이 항목의 메트로놈이 아니다.
            isPlaying = state.isPlaying && state.isPolyrhythmPlaying == options.isPolyrhythm,
            beat = beat,
            sections = state.sections,
            isCountIn = state.isCountIn,
            aids = aids.copy(trainer = options.trainer),
            isPolyrhythm = options.isPolyrhythm,
            polyrhythm = state.polyrhythm,
            upperBeat = upperBeat,
            beatCount = beatCount,
            canSaveToSong = options.song != null
        )
    }

    /** 연습 중 튜너. */
    internal val tuner = SessionTuner(viewModelScope, tunerEngine, settingsRepository, metronome.clickCount)

    private val base: Flow<SessionUiState> = combine(
        repository.observeActive(),
        ticker,
        instrument,
        pickerGroups,
        combine(dialog, shouldAskNotification) { open, ask -> open to ask }
    ) { session, now, instrument, groups, (open, ask) ->
        SessionUiState(session, now, instrument, groups, open, ask)
    }

    val uiState: StateFlow<SessionUiState> = combine(
        base,
        miniMetronome,
        combine(previous, notes) { record, itemNotes -> record to itemNotes },
        recentRecords,
        combine(
            settingsRepository.settings.map { it.isMiniMetronomeExpanded }.distinctUntilChanged(),
            tuner.state,
            ::Pair
        )
    ) { state, mini, (record, itemNotes), recent, (isExpanded, tunerState) ->
        state.copy(
            metronome = mini,
            previous = record,
            notes = itemNotes,
            recentRecords = recent,
            isMetronomeExpandedByDefault = isExpanded,
            tuner = tunerState
        )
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

    /** 미니 메트로놈과 펼친 메트로놈의 조작. */
    internal val metronomeActions = SessionMetronomeActions(
        scope = viewModelScope,
        metronome = metronome,
        previewPlayer = previewPlayer,
        currentEntryId = { uiState.value.currentEntry?.id },
        onSavedToSong = { effectChannel.send(SessionEffect.SavedToSong(it.title, it.sections.isNotEmpty())) }
    )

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

    fun onStartSetTimer(setId: String) = edit { repository.startSetTimer(setId) }

    fun onCancelSetTimer() = edit { repository.cancelSetTimer() }

    fun onAddSet(entryId: String, chapterId: String?) = edit { repository.addSet(entryId, chapterId = chapterId) }

    /** 마지막 세트를 지운다. 끝낸 세트도 지운다. */
    fun onRemoveLastSet(entryId: String, chapterId: String?) = edit {
        repository.removeLastSet(entryId, chapterId = chapterId)
    }

    /** 교재 항목에서 이번에 연습할 번호를 바꾼다. */
    fun onChaptersPicked(entryId: String, chapterIds: Set<String>) {
        dialog.value = null
        edit { repository.setChapters(entryId, chapterIds) }
    }

    /** 세트 시트에서 고른 값(횟수 또는 초)을 저장하고 시트를 닫는다. BPM은 끝낸 세트에만 남는다. */
    fun onSetSaved(setId: String, value: Int, bpm: Int?, isDone: Boolean) {
        dialog.value = null
        edit {
            repository.setValue(setId, value)
            if (isDone) repository.setBpm(setId, bpm)
        }
    }

    fun onCompleteAll(entryId: String, chapterId: String?) = edit {
        val bpm = metronome.playingBpm
        if (bpm != null) metronome.remember(entryId)
        repository.completeAll(entryId, bpm = bpm, chapterId = chapterId)
    }

    /** 교재 항목이면 [chapterId] 번호의 기록만 보여 준다. */
    fun onShowRecent(setId: String, itemId: String, chapterId: String?) {
        dialog.value = SessionDialog.EditSet(setId, recentOf = itemId, chapterId = chapterId)
    }

    fun onHideRecent(setId: String) {
        dialog.value = SessionDialog.EditSet(setId)
    }

    fun onRemoveItem(entryId: String) {
        dialog.value = null
        edit { repository.removeItem(entryId) }
    }

    fun onRemoveSet(setId: String) {
        dialog.value = null
        edit { repository.removeSet(setId) }
    }

    /** 새 메모를 남기고 연습으로 돌아간다. */
    fun onNoteAdd(entry: SessionEntry, body: String) {
        dialog.value = null
        edit { noteRepository.add(entry.itemId, entry.id, body) }
    }

    fun onNoteEdit(noteId: String, body: String) = edit { noteRepository.update(noteId, body) }

    fun onNotePin(noteId: String, isPinned: Boolean) = edit { noteRepository.setPinned(noteId, isPinned) }

    fun onNoteDelete(noteId: String) = edit { noteRepository.delete(noteId) }

    fun onReorder(entryIds: List<String>) = edit { repository.reorder(entryIds) }

    /** 고른 항목이 대체 중인 항목이면 그 자리에 바꾸고, 아니면 뒤에 더한다. */
    fun onPick(item: PracticeItem) {
        val replaceId = (dialog.value as? SessionDialog.Picker)?.replaceEntryId
        dialog.value = null
        edit { if (replaceId != null) repository.replaceItem(replaceId, item.id) else repository.addItem(item.id) }
    }

    /** 고른 순서대로 항목을 뒤에 더한다. */
    fun onPickMany(items: List<PracticeItem>) {
        dialog.value = null
        edit { items.forEach { repository.addItem(it.id) } }
    }

    fun onOpen(target: SessionDialog) {
        dialog.value = target
    }

    fun onDismiss() {
        dialog.value = null
    }

    /** 요약을 보는 동안은 시간을 멈춘다. */
    fun onFinishRequest() {
        val session = uiState.value.session
        if (session != null && !session.hasDoneSet) {
            dialog.value = SessionDialog.NothingToSave
            return
        }
        val wasPaused = uiState.value.session?.clock?.pausedAt != null
        dialog.value = null
        edit {
            repository.pause()
            effectChannel.send(SessionEffect.OpenSummary(resumeOnContinue = !wasPaused))
        }
    }

    /** 기록 없이 끝낸다. 세션이 지워지면 화면은 스스로 닫힌다. */
    fun onDiscard() {
        dialog.value = null
        edit {
            metronome.stop()
            repository.discard()
        }
    }

    override fun onCleared() {
        previewPlayer.stop()
        tuner.onScreenStop()
    }

    private fun edit(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
