package com.dodoripyo.app.feature.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.PracticeItemRepository
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.domain.model.PracticeItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class Dialogs(val isPickerOpen: Boolean = false, val isConfirmingFinish: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SessionViewModel @Inject constructor(
    private val repository: SessionRepository,
    itemRepository: PracticeItemRepository
) : ViewModel() {
    private val dialogs = MutableStateFlow(Dialogs())
    private var wasPaused = false

    // 다시 그릴 때만 쓰며 시간을 더하지 않는다.
    private val ticker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(500)
        }
    }

    private val pickerGroups = repository.observeActive()
        .map { it?.instrumentId }
        .filterNotNull()
        .distinctUntilChanged()
        .flatMapLatest { itemRepository.observePickerGroups(it) }

    val uiState: StateFlow<SessionUiState> = combine(
        repository.observeActive(),
        ticker,
        combine(pickerGroups, dialogs) { groups, open -> groups to open }
    ) { session, now, (groups, open) ->
        SessionUiState(session, now, groups, open.isPickerOpen, open.isConfirmingFinish)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SessionUiState())

    private val effectChannel = Channel<SessionEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    init {
        // 끝났거나 없는 세션의 화면은 닫는다.
        viewModelScope.launch {
            repository.observeActive().first { it == null }
            effectChannel.send(SessionEffect.Close)
        }
    }

    fun onPauseToggle() = edit {
        if (uiState.value.session?.clock?.pausedAt == null) repository.pause() else repository.resume()
    }

    fun onEndRest() = edit { repository.endRest() }

    fun onSelectEntry(index: Int) = edit { repository.moveTo(index) }

    fun onSetDone(setId: String, isDone: Boolean) = edit { repository.setDone(setId, isDone) }

    fun onPickerOpenChange(isOpen: Boolean) = dialogs.update { it.copy(isPickerOpen = isOpen) }

    fun onPick(item: PracticeItem) {
        onPickerOpenChange(false)
        edit { repository.addItem(item.id) }
    }

    /** 요약을 보는 동안은 시간을 멈춘다. */
    fun onFinishRequest() {
        wasPaused = uiState.value.session?.clock?.pausedAt != null
        dialogs.update { it.copy(isConfirmingFinish = true) }
        edit { repository.pause() }
    }

    fun onFinishCancel() {
        dialogs.update { it.copy(isConfirmingFinish = false) }
        if (!wasPaused) edit { repository.resume() }
    }

    fun onFinishConfirm() {
        dialogs.update { it.copy(isConfirmingFinish = false) }
        edit { repository.finish() }
    }

    private fun edit(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
