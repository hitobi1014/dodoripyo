package com.dodoripyo.app.feature.feedback

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.R
import com.dodoripyo.app.core.feedback.FeedbackPhotoReader
import com.dodoripyo.app.data.repository.FeedbackRepository
import com.dodoripyo.app.domain.model.FeedbackError
import com.dodoripyo.app.domain.model.FeedbackResult
import com.dodoripyo.app.domain.model.FeedbackType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class FeedbackViewModel @Inject constructor(
    private val repository: FeedbackRepository,
    private val photoReader: FeedbackPhotoReader
) : ViewModel() {
    private data class Local(
        val isReadingPhoto: Boolean = false,
        val isEmailRejected: Boolean = false,
        val error: FeedbackError? = null
    )

    private val local = MutableStateFlow(Local())
    private val effectChannel = Channel<FeedbackEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    // 입력칸의 커서가 밀리지 않게 글자를 바로 돌려준다.
    val uiState: StateFlow<FeedbackUiState> = combine(
        repository.draft,
        repository.isSending,
        local
    ) { draft, isSending, local ->
        FeedbackUiState(
            draft = draft,
            appInfo = repository.appInfo,
            isSending = isSending,
            isReadingPhoto = local.isReadingPhoto,
            isEmailRejected = local.isEmailRejected,
            error = local.error
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        FeedbackUiState(repository.draft.value, repository.appInfo, repository.isSending.value)
    )

    fun onTypeChange(type: FeedbackType) = repository.setType(type)

    fun onContentChange(content: String) = repository.setContent(content)

    fun onReplyEmailChange(email: String) {
        repository.setReplyEmail(email)
        local.update { it.copy(isEmailRejected = false) }
    }

    fun onPhotoPicked(uri: Uri) {
        viewModelScope.launch {
            local.update { it.copy(isReadingPhoto = true) }
            val photo = photoReader.read(uri)
            local.update { it.copy(isReadingPhoto = false) }
            if (photo == null) {
                effectChannel.send(FeedbackEffect.Message(R.string.feedback_photo_unreadable))
            } else {
                repository.setPhoto(photo)
            }
        }
    }

    fun onPhotoRemove() = repository.setPhoto(null)

    fun onSend() {
        val draft = repository.draft.value
        if (!uiState.value.canSend) return
        if (!draft.isEmailValid) {
            local.update { it.copy(isEmailRejected = true) }
            return
        }
        viewModelScope.launch {
            local.update { it.copy(error = null) }
            when (val result = repository.send()) {
                is FeedbackResult.Sent -> effectChannel.send(
                    FeedbackEffect.Sent(
                        if (result.isPhotoSaved) R.string.feedback_sent else R.string.feedback_sent_without_photo
                    )
                )

                is FeedbackResult.Failed -> local.update { it.copy(error = result.error) }

                null -> Unit
            }
        }
    }
}
