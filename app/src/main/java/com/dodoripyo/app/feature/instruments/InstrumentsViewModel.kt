package com.dodoripyo.app.feature.instruments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.InstrumentKey
import com.dodoripyo.app.domain.model.NewInstrument
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class InstrumentsViewModel @Inject constructor(private val repository: InstrumentRepository) : ViewModel() {
    private val deleting = MutableStateFlow<InstrumentDeletion?>(null)

    val uiState: StateFlow<InstrumentsUiState> = combine(
        repository.observeInstruments(),
        repository.observeArchivedInstruments(),
        repository.observeDefaultInstrumentId(),
        deleting
    ) { instruments, archived, defaultId, deleting ->
        InstrumentsUiState(false, instruments, archived, defaultId, deleting)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), InstrumentsUiState())

    /** 이름과 조가 같은 악기가 있으면 새로 만들지 않는다. */
    fun onAdd(new: NewInstrument) {
        if (new.name.isBlank()) return
        viewModelScope.launch { repository.addOrRestore(new) }
    }

    fun onSave(id: String, name: String, color: Int, key: InstrumentKey) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.update(id, name, color, key) }
    }

    fun onArchive(id: String) {
        viewModelScope.launch { repository.archive(id) }
    }

    fun onUnarchive(id: String) {
        viewModelScope.launch { repository.unarchive(id) }
    }

    /** 함께 사라질 기록을 세어 확인 창을 연다. */
    fun onDeleteRequest(instrument: Instrument) {
        viewModelScope.launch { deleting.value = InstrumentDeletion(instrument, repository.usage(instrument.id)) }
    }

    fun onDeleteCancel() {
        deleting.value = null
    }

    fun onDeleteConfirm() {
        val target = deleting.value ?: return
        deleting.value = null
        viewModelScope.launch { repository.delete(target.instrument.id) }
    }

    fun onSetDefault(id: String) {
        viewModelScope.launch { repository.setDefault(id) }
    }
}
