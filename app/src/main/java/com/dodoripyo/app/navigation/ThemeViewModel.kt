package com.dodoripyo.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.AccentColor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** 앱 전체에 적용할 강조 색. 저장값을 읽기 전에는 null이다. */
@HiltViewModel
class ThemeViewModel @Inject constructor(repository: SettingsRepository) : ViewModel() {
    val accent: StateFlow<AccentColor?> = repository.settings
        .map { it.accent }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}
