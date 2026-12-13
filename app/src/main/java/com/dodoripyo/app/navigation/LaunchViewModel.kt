package com.dodoripyo.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** 앱을 켤 때 진행 중 세션이 있으면 진행 화면으로 보낸다. */
@HiltViewModel
class LaunchViewModel @Inject constructor(repository: SessionRepository) : ViewModel() {
    private val resumeChannel = Channel<Unit>(Channel.BUFFERED)
    val resumeSession = resumeChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            if (repository.observeActive().first() != null) resumeChannel.send(Unit)
        }
    }
}
