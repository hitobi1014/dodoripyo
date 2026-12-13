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

    /** [id]가 null이면 새 악기를 만든다. */
    fun onSave(id: String?, name: String, color: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            if (id == null) repository.add(name, color) else repository.update(id, name, color)
        }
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
