package com.dodoripyo.app.domain.model

const val FEEDBACK_MAX_LENGTH = 1_000
const val FEEDBACK_EMAIL_MAX_LENGTH = 254

enum class FeedbackType { BUG, IMPROVEMENT }

/** 줄여서 다시 만든 JPEG 한 장. 내용이 아니라 같은 사진인지로 비교한다. */
class FeedbackPhoto(val jpeg: ByteArray)

/** 의견과 함께 보내는 앱과 기기 정보. */
data class AppInfo(val appVersion: String, val osVersion: String, val device: String)

/** 쓰는 중인 의견. [id]가 같으면 서버가 한 번만 저장한다. */
data class FeedbackDraft(
    val id: String,
    val type: FeedbackType = FeedbackType.BUG,
    val content: String = "",
    val replyEmail: String = "",
    val photo: FeedbackPhoto? = null
) {
    val hasContent: Boolean get() = content.isNotBlank()

    val isEmailValid: Boolean
        get() {
            val email = replyEmail.trim()
            return email.isEmpty() || (email.length <= FEEDBACK_EMAIL_MAX_LENGTH && EMAIL.matches(email))
        }

    private companion object {
        val EMAIL = Regex("""[^\s@]+@[^\s@.]+(\.[^\s@.]+)+""")
    }
}

sealed interface FeedbackResult {
    /** [isPhotoSaved]가 false면 글은 저장됐지만 사진은 저장되지 않았다. */
    data class Sent(val isPhotoSaved: Boolean) : FeedbackResult

    data class Failed(val error: FeedbackError) : FeedbackResult
}

enum class FeedbackError {
    /** 인터넷이 끊겼거나 서버가 답하지 않는다. */
    UNREACHABLE,

    /** 서버가 의견 받기를 껐다. */
    NOT_ACCEPTED,

    /** 짧은 시간에 너무 많이 보냈다. */
    TOO_MANY,

    /** 서버가 내용이나 이메일을 받지 않았다. */
    REJECTED
}
