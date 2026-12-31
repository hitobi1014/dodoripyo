package com.dodoripyo.app.feature.instruments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.InstrumentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class InstrumentsViewModel @Inject constructor(private val repository: InstrumentRepository) : ViewModel() {
    val uiState: StateFlow<InstrumentsUiState> = combine(
        repository.observeInstruments(),
        repository.observeArchivedInstruments(),
        repository.observeDefaultInstrumentId()
    ) { instruments, archived, defaultId ->
        InstrumentsUiState(false, instruments, archived, defaultId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), InstrumentsUiState())

    /** 이미 있는 이름이면 새로 만들지 않는다. */
    fun onAdd(name: String, color: Int) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.addOrRestore(name, color) }
    }

    fun onSave(id: String, name: String, color: Int) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.update(id, name, color) }
    }

    fun onArchive(id: String) {
        viewModelScope.launch { repository.archive(id) }
    }

    fun onUnarchive(id: String) {
        viewModelScope.launch { repository.unarchive(id) }
    }

    fun onSetDefault(id: String) {
        viewModelScope.launch { repository.setDefault(id) }
    }
}
