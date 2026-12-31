package com.dodoripyo.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.HistoryRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.progress.LevelIcon
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class OrchestraViewModel @Inject constructor(
    historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    clock: Clock
) : ViewModel() {
    val uiState: StateFlow<OrchestraUiState> = combine(
        historyRepository.observeRecords(),
        settingsRepository.settings.map { it.homeIcon }.distinctUntilChanged()
    ) { records, homeIcon -> orchestraUiState(records, homeIcon, clock) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), OrchestraUiState())

    /** [icon]을 홈에 세운다. null이면 다시 지금 레벨의 악기를 따라간다. */
    fun onHomeIconChange(icon: LevelIcon?) {
        viewModelScope.launch { settingsRepository.setHomeIcon(icon) }
    }
}
