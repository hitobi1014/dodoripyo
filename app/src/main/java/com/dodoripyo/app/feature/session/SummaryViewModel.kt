package com.dodoripyo.app.feature.session

import androidx.compose.foundation.layout.size
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.SaveSessionUseCase
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.RoutineReview
import com.dodoripyo.app.domain.model.SessionSavedResult
import com.dodoripyo.app.domain.progress.LevelIcon
import com.dodoripyo.app.domain.progress.XpCalculator
import com.dodoripyo.app.service.SessionMetronome
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val KEY_MEMO = "memo"

@HiltViewModel
class SummaryViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val repository: SessionRepository,
    private val metronome: SessionMetronome,
    private val saveSession: SaveSessionUseCase,
    private val settingsRepository: SettingsRepository,
    private val time: Clock
) : ViewModel() {
    private val resumeOnContinue: Boolean = savedStateHandle["resumeOnContinue"] ?: false
    private val isAskingRoutine = MutableStateFlow(false)
    private var isLeaving = false
    private val isAskingDiscard = MutableStateFlow(false)
    private val result = MutableStateFlow<SessionSavedResult?>(null)

    // 아래의 getStateFlow가 빈 값을 넣기 전에 본다.
    private val hasTypedMemo = savedStateHandle.contains(KEY_MEMO)

    private val effectChannel = Channel<SummaryEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    // 저장해서 세션이 없어져도 마지막 내용을 그대로 둔다.
    private val content = repository.observeActive().filterNotNull()
        .map { summaryOf(it, repository.routineReview(), time.millis()) }
        // 화면이 가려진 사이에 저장이 끝나도 결과를 그릴 수 있게 마지막 내용을 쥐고 있는다.
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
        .filterNotNull()

    val uiState: StateFlow<SummaryUiState> = combine(
        content,
        savedStateHandle.getStateFlow(KEY_MEMO, ""),
        isAskingRoutine,
        isAskingDiscard,
        result
    ) { summary, memo, askingRoutine, askingDiscard, saved ->
        summary.copy(
            memo = memo,
            isAskingRoutine = askingRoutine,
            isAskingDiscard = askingDiscard,
            result = saved
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SummaryUiState())

    init {
        viewModelScope.launch {
            val session = repository.observeActive().first()
            if (session == null) {
                effectChannel.send(SummaryEffect.Closed)
            } else if (!hasTypedMemo) {
                savedStateHandle[KEY_MEMO] = session.memo.orEmpty()
            }
        }
    }

    fun onMemoChange(memo: String) {
        savedStateHandle[KEY_MEMO] = memo
    }

    fun onContinue() = leave {
        repository.setSessionMemo(savedStateHandle[KEY_MEMO] ?: "")
        if (resumeOnContinue) repository.resume()
        effectChannel.send(SummaryEffect.Continue)
    }

    /** 루틴과 다르게 연습했으면 먼저 루틴에 반영할지 묻는다. */
    fun onSave() {
        viewModelScope.launch {
            if (repository.routineReview()?.updatedEntries != null) {
                isAskingRoutine.update { true }
            } else {
                finish(applyToRoutine = false)
            }
        }
    }

    fun onRoutineAnswer(apply: Boolean) {
        isAskingRoutine.value = false
        finish(apply)
    }

    fun onRoutineDismiss() {
        isAskingRoutine.value = false
    }

    private fun finish(applyToRoutine: Boolean) = leave {
        metronome.stop()
        val saved = saveSession(savedStateHandle[KEY_MEMO] ?: "", applyToRoutine)
        if (saved == null) effectChannel.send(SummaryEffect.Closed) else result.value = saved
    }

    fun onDiscardRequest() {
        isAskingDiscard.value = true
    }

    fun onDiscardDismiss() {
        isAskingDiscard.value = false
    }

    /** 기록을 남기지 않고 끝낸다. 되돌릴 수 없어 먼저 확인을 받는다. */
    fun onDiscard() {
        isAskingDiscard.value = false
        leave {
            metronome.stop()
            repository.discard()
            effectChannel.send(SummaryEffect.Closed)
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
        viewModelScope.launch { effectChannel.send(SummaryEffect.Closed) }
    }

    // 버튼을 두 번 눌러도 한 번만 처리한다.
    private fun leave(block: suspend () -> Unit) {
        if (isLeaving) return
        isLeaving = true
        viewModelScope.launch { block() }
    }
}

private fun summaryOf(session: ActiveSession, review: RoutineReview?, now: Long): SummaryUiState {
    val total = (session.clock.elapsedMs(now) / 1000).toInt()
    val incomplete = session.entries.flatMap { entry ->
        entry.sets.filterNot { it.isDone }.map { IncompleteSet(entry.name, entry.setNumber(it.id), it.chapter) }
    }
    val items = session.entries.mapIndexedNotNull { index, entry ->
        val running = if (index == session.clock.currentIndex) session.clock.itemElapsedMs(now) / 1000 else 0
        val seconds = entry.activeSeconds + running.toInt()
        val done = entry.sets.filter { it.isDone }
        if (done.isEmpty() && seconds == 0) return@mapIndexedNotNull null
        SummaryItem(
            id = entry.id,
            name = entry.name,
            numbers = done.mapNotNull { it.chapter?.number }.distinct(),
            categoryName = entry.categoryName,
            isSongCategory = entry.isSongCategory,
            setCount = done.size,
            reps = if (entry.type == ItemType.REPS) done.sumOf { it.actual } else null,
            seconds = seconds,
            bpm = done.mapNotNull { it.bpm }.lastOrNull()
        )
    }
    return SummaryUiState(
        isLoading = false,
        activeSeconds = total,
        doneSetCount = session.entries.sumOf { entry -> entry.sets.count { it.isDone } },
        xp = XpCalculator.sessionXp(total, review?.isCompleted == true),
        incompleteCount = incomplete.size,
        onlyIncomplete = incomplete.singleOrNull(),
        items = items
    )
}
