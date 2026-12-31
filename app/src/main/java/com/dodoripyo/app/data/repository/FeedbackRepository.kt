package com.dodoripyo.app.data.repository

import com.dodoripyo.app.core.feedback.FeedbackClient
import com.dodoripyo.app.domain.model.AppInfo
import com.dodoripyo.app.domain.model.FEEDBACK_MAX_LENGTH
import com.dodoripyo.app.domain.model.FeedbackDraft
import com.dodoripyo.app.domain.model.FeedbackPhoto
import com.dodoripyo.app.domain.model.FeedbackResult
import com.dodoripyo.app.domain.model.FeedbackType
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/** 쓰는 중인 의견을 앱이 꺼질 때까지 메모리에 두고 서버로 보낸다. 화면을 닫거나 보내지 못해도 남는다. */
@Singleton
class FeedbackRepository @Inject constructor(private val client: FeedbackClient, val appInfo: AppInfo) {
    private val _draft = MutableStateFlow(FeedbackDraft(newId()))
    val draft: StateFlow<FeedbackDraft> = _draft.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    fun setType(type: FeedbackType) = edit { it.copy(type = type) }

    fun setContent(content: String) = edit { it.copy(content = content.limited()) }

    fun setReplyEmail(email: String) = edit { it.copy(replyEmail = email) }

    fun setPhoto(photo: FeedbackPhoto?) = edit { it.copy(photo = photo) }

    /** 이미 보내는 중이면 null. 보내는 동안 화면을 닫아도 끝까지 보낸다. */
    suspend fun send(): FeedbackResult? {
        if (!_isSending.compareAndSet(expect = false, update = true)) return null
        return withContext(NonCancellable + Dispatchers.IO) {
            try {
                val draft = _draft.value
                var result = client.send(draft, appInfo)
                // 글만 저장됐으면 같은 id로 한 번 더 보낸다. 서버는 빠진 사진만 다시 저장한다.
                if (result == FeedbackResult.Sent(isPhotoSaved = false)) {
                    (client.send(draft, appInfo) as? FeedbackResult.Sent)?.let { result = it }
                }
                if (result is FeedbackResult.Sent) _draft.value = FeedbackDraft(newId())
                result
            } finally {
                _isSending.value = false
            }
        }
    }

    /**
     * 고칠 때마다 id를 바꾼다. 응답만 못 받은 의견을 고쳐서 다시 보내면, 같은 id로는 서버가 고친 내용을 버린다.
     * 보내는 중에는 고치지 않는다.
     */
    private fun edit(change: (FeedbackDraft) -> FeedbackDraft) {
        if (_isSending.value) return
        _draft.update { draft -> change(draft).let { if (it == draft) draft else it.copy(id = newId()) } }
    }

    private fun newId() = UUID.randomUUID().toString()
}

/** 이모지 가운데서 잘리면 깨진 글자가 남으므로 그 글자는 통째로 뺀다. */
private fun String.limited(): String {
    if (length <= FEEDBACK_MAX_LENGTH) return this
    val end = if (this[FEEDBACK_MAX_LENGTH - 1].isHighSurrogate()) FEEDBACK_MAX_LENGTH - 1 else FEEDBACK_MAX_LENGTH
    return substring(0, end)
}
