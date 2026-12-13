package com.dodoripyo.app.feature.settings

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
class SettingsViewModel @Inject constructor(private val instrumentRepository: InstrumentRepository) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> = combine(
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeDefaultInstrumentId(),
        ::SettingsUiState
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SettingsUiState())

    fun onDefaultInstrumentChange(id: String) {
        viewModelScope.launch { instrumentRepository.setDefault(id) }
    }
}
