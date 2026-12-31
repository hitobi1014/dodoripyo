package com.dodoripyo.app.feature.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.Guide
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class GuideViewModel @Inject constructor(private val settingsRepository: SettingsRepository) : ViewModel() {
    /** 이미 본 안내. 저장값을 읽기 전에는 null이다. */
    val seen: StateFlow<Set<Guide>?> = settingsRepository.seenGuides
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    /** 끝까지 보든 건너뛰든 다시 띄우지 않는다. */
    fun onFinish(guide: Guide) {
        viewModelScope.launch { settingsRepository.markGuideSeen(guide) }
    }
}
