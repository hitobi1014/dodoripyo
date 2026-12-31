package com.dodoripyo.app.feature.feedback

import com.dodoripyo.app.domain.model.AppInfo
import com.dodoripyo.app.domain.model.FeedbackDraft
import com.dodoripyo.app.domain.model.FeedbackError

data class FeedbackUiState(
    val draft: FeedbackDraft,
    val appInfo: AppInfo,
    val isSending: Boolean = false,
    val isReadingPhoto: Boolean = false,
    /** 보내기를 눌렀는데 이메일 형식이 맞지 않았다. */
    val isEmailRejected: Boolean = false,
    /** 값이 있으면 쓴 내용을 둔 채 [다시 보내기]를 보여 준다. */
    val error: FeedbackError? = null
) {
    val canSend: Boolean get() = draft.hasContent && !isSending && !isReadingPhoto
}

/** 화면이 한 번만 처리할 일. */
sealed interface FeedbackEffect {
    /** 다 보냈으니 [text]를 알리고 화면을 닫는다. */
    data class Sent(val text: Int) : FeedbackEffect

    data class Message(val text: Int) : FeedbackEffect
}
