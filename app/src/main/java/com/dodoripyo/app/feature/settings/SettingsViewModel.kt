package com.dodoripyo.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.AccentColor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val instrumentRepository: InstrumentRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> = combine(
        instrumentRepository.observeInstruments(),
        instrumentRepository.observeDefaultInstrumentId(),
        settingsRepository.settings.map { it.accent }.distinctUntilChanged(),
        ::SettingsUiState
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), SettingsUiState())

    fun onDefaultInstrumentChange(id: String) {
        viewModelScope.launch { instrumentRepository.setDefault(id) }
    }

    fun onAccentChange(accent: AccentColor) {
        viewModelScope.launch { settingsRepository.setAccent(accent) }
    }
}
