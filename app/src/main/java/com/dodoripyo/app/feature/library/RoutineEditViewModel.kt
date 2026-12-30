package com.dodoripyo.app.feature.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.PracticeItemRepository
import com.dodoripyo.app.data.repository.RoutineRepository
import com.dodoripyo.app.domain.model.PracticeItem
import com.dodoripyo.app.domain.model.Routine
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RoutineEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: RoutineRepository,
    instrumentRepository: InstrumentRepository,
    itemRepository: PracticeItemRepository
) : ViewModel() {
    // 라우트 인자 이름과 같다. 없으면 새 루틴이다.
    private val routineId: String? = savedStateHandle["routineId"]
    private var original = Routine("", "")
    private var isSaving = false

    private val state = MutableStateFlow(RoutineEditUiState(isNew = routineId == null))
    val uiState: StateFlow<RoutineEditUiState> = state.asStateFlow()

    private val effectChannel = Channel<RoutineEditEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            val routines = repository.observeRoutines().first()
            val routine = routineId?.let { id -> routines.firstOrNull { it.id == id } }
            if (routineId != null && routine == null) {
                effectChannel.send(RoutineEditEffect.Close)
                return@launch
            }
            if (routine != null) original = routine
            state.update {
                it.copy(
                    isLoading = false,
                    name = original.name,
                    folder = original.folder.orEmpty(),
                    instrumentId = original.instrumentId,
                    entries = original.entries,
                    folders = routines.mapNotNull { other -> other.folder }.distinct().sorted()
                )
            }
        }
        viewModelScope.launch {
            instrumentRepository.observeInstruments().collect { instruments ->
                state.update { it.copy(instruments = instruments) }
            }
        }
        // 고른 악기에서 최근 쓴 항목이 선택 시트의 위에 온다.
        viewModelScope.launch {
            state.map { it.instrumentId }
                .distinctUntilChanged()
                .flatMapLatest { itemRepository.observePickerGroups(it) }
                .collect { groups -> state.update { it.copy(pickerGroups = groups) } }
        }
    }

    fun onNameChange(value: String) = state.update { it.copy(name = value) }

    fun onFolderChange(value: String) = state.update { it.copy(folder = value) }

    fun onInstrumentChange(id: String?) = state.update { it.copy(instrumentId = id) }

    fun onPickerOpenChange(isOpen: Boolean) = state.update { it.copy(isPickerOpen = isOpen) }

    fun onPickMany(items: List<PracticeItem>) = state.update {
        it.copy(entries = it.entries.withItems(items) { UUID.randomUUID().toString() }, isPickerOpen = false)
    }

    fun onReorder(ids: List<String>) = state.update { current ->
        val byId = current.entries.associateBy { it.id }
        current.copy(entries = ids.mapNotNull { byId[it] })
    }

    fun onRemove(entryId: String) = state.update { current ->
        current.copy(entries = current.entries.filterNot { it.id == entryId })
    }

    fun onEntryClick(entryId: String) = state.update { current ->
        current.copy(entryEdit = current.entries.firstOrNull { it.id == entryId }?.let(EntryEdit::from))
    }

    fun onEntryFormChange(form: ItemForm) = state.update { it.copy(entryEdit = it.entryEdit?.copy(form = form)) }

    fun onEntryDismiss() = state.update { it.copy(entryEdit = null) }

    fun onEntryConfirm() = state.update { current ->
        val edit = current.entryEdit ?: return@update current
        if (!edit.isValid) return@update current.copy(entryEdit = edit.copy(showErrors = true))
        current.copy(
            entries = current.entries.map { if (it.id == edit.entryId) edit.applyTo(it) else it },
            entryEdit = null
        )
    }

    fun onSave() {
        val current = state.value
        if (current.isLoading || isSaving) return
        if (current.name.isBlank()) {
            state.update { it.copy(showErrors = true) }
            return
        }
        isSaving = true
        viewModelScope.launch {
            repository.save(
                original.copy(
                    name = current.name,
                    folder = current.folder,
                    instrumentId = current.instrumentId,
                    entries = current.entries
                )
            )
            effectChannel.send(RoutineEditEffect.Close)
        }
    }
}
