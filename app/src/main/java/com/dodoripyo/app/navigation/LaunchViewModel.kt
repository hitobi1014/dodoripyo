package com.dodoripyo.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** 앱을 켤 때 진행 중 세션이 있으면 진행 화면으로 보내고, 시작 화면을 언제 걷을지 정한다. */
@HiltViewModel
class LaunchViewModel @Inject constructor(
    private val repository: SessionRepository,
    private val instrumentRepository: InstrumentRepository
) : ViewModel() {
    private val resumeChannel = Channel<Unit>(Channel.BUFFERED)
    val resumeSession = resumeChannel.receiveAsFlow()

    private val _hasSessionToResume = MutableStateFlow<Boolean?>(null)

    /** 확인하기 전에는 null. */
    val hasSessionToResume: StateFlow<Boolean?> = _hasSessionToResume.asStateFlow()

    /** 첫 화면을 보여 줄 수 있으면 true. 화면을 돌려도 유지한다. */
    var isReady = false
        private set

    private var isStartRequested = false

    init {
        viewModelScope.launch {
            val isInProgress = repository.observeActive().first() != null
            // 위젯에서 켰으면 홈을 보여 주지 않고 바로 진행 화면으로 간다.
            val hasSession = isInProgress || (isStartRequested && startPractice())
            if (hasSession) resumeChannel.send(Unit)
            _hasSessionToResume.value = hasSession
        }
        // 준비 신호가 오지 않아도 시작 화면에 갇히지 않게 한다.
        viewModelScope.launch {
            delay(MAX_SPLASH_MS)
            onReady()
        }
    }

    /** 기본 악기로 자유 기록을 시작한다. 진행 중인 연습이 있으면 그것을 연다. */
    fun onStartPractice() {
        // 앱을 켜는 중이면 진행 중 세션을 확인한 뒤에 시작한다.
        if (_hasSessionToResume.value == null) {
            isStartRequested = true
            return
        }
        viewModelScope.launch { if (startPractice()) resumeChannel.send(Unit) }
    }

    private suspend fun startPractice(): Boolean {
        val instrumentId = instrumentRepository.observeDefaultInstrumentId().first()
            ?: instrumentRepository.observeInstruments().first().firstOrNull()?.id
            ?: return false
        repository.start(instrumentId)
        return true
    }

    fun onReady() {
        isReady = true
    }

    private companion object {
        const val MAX_SPLASH_MS = 5_000L
    }
}
