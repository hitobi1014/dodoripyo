package com.dodoripyo.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.core.designsystem.HapticScope
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.AccentColor
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** 앱 전체에 적용할 강조 색과 진동 범위. */
@HiltViewModel
class ThemeViewModel @Inject constructor(repository: SettingsRepository, metronome: MetronomeEngine) : ViewModel() {
    /** 저장값을 읽기 전에는 null이다. */
    val accent: StateFlow<AccentColor?> = repository.settings
        .map { it.accent }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** 메트로놈이 울리는 동안에는 박과 헷갈리지 않게 진동을 줄인다. */
    val hapticScope: StateFlow<HapticScope> = metronome.state
        .map { if (it.isPlaying) HapticScope.COMPLETE_ONLY else HapticScope.ALL }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, HapticScope.ALL)
}
