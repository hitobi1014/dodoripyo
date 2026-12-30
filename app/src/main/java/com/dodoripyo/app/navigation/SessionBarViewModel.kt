package com.dodoripyo.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest

private const val TICK_MS = 250L

/** 어느 탭에서든 진행 중 세션으로 돌아가게 하는 바의 상태. 세션이 없으면 null. */
@HiltViewModel
class SessionBarViewModel @Inject constructor(repository: SessionRepository, time: Clock) : ViewModel() {
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<SessionBarUiState?> = repository.observeActive()
        .transformLatest { session ->
            if (session == null) {
                emit(null)
                return@transformLatest
            }
            // 다시 그릴 때만 쓰며 시간을 더하지 않는다. 같은 초의 값은 StateFlow가 거른다.
            while (true) {
                emit(sessionBarUiState(session, time.millis()))
                delay(TICK_MS)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)
}
