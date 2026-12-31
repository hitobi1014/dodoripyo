package com.dodoripyo.app.core.feedback

import com.dodoripyo.app.domain.model.AppInfo
import com.dodoripyo.app.domain.model.FeedbackDraft
import com.dodoripyo.app.domain.model.FeedbackError
import com.dodoripyo.app.domain.model.FeedbackResult
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import javax.inject.Inject
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val ENDPOINT = "https://www.waypointlog.dev/api/feedback"

// 비밀값이 아니다. 이 앱의 의견함에 새 의견을 넣는 것만 할 수 있고, 도배에 쓰이면 서버에서 끄거나 바꾼다.
private const val ACCESS_KEY = "wpf_Aaiirn7zMNrjCEi46mr7UGaRy5O731Wn"

private const val CONNECT_TIMEOUT_MS = 10_000

// 서버는 요청이 없으면 꺼져 있어 첫 응답이 늦을 수 있다.
private const val READ_TIMEOUT_MS = 30_000
private const val MAX_INFO_LENGTH = 100

/** 의견을 서버로 보낸다. 네트워크를 기다리므로 IO 스레드에서 부른다. */
class FeedbackClient internal constructor(private val endpoint: String) {
    @Inject
    constructor() : this(ENDPOINT)

    fun send(draft: FeedbackDraft, appInfo: AppInfo): FeedbackResult {
        val body = json.encodeToString(FeedbackRequest.serializer(), request(draft, appInfo)).encodeToByteArray()
        return try {
            post(body)
        } catch (_: IOException) {
            FeedbackResult.Failed(FeedbackError.UNREACHABLE)
        }
    }

    private fun post(body: ByteArray): FeedbackResult {
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setFixedLengthStreamingMode(body.size)
            connection.outputStream.use { it.write(body) }

            val status = connection.responseCode
            val stream: InputStream? =
                if (status < HttpURLConnection.HTTP_BAD_REQUEST) connection.inputStream else connection.errorStream
            return result(status, stream?.use { it.readBytes().decodeToString() }.orEmpty())
        } finally {
            connection.disconnect()
        }
    }

    /** 와이파이 로그인 화면이 대신 답할 수 있어, 상태 코드와 함께 응답 내용도 확인한다. */
    private fun result(status: Int, body: String): FeedbackResult {
        val response = try {
            json.decodeFromString(FeedbackResponse.serializer(), body)
        } catch (_: SerializationException) {
            null
        }
        val saved = response?.data
        if (status in 200..299 && response?.success == true && saved != null) {
            return FeedbackResult.Sent(isPhotoSaved = saved.photoSaved)
        }
        return FeedbackResult.Failed(
            when (response?.error?.code) {
                "FEEDBACK_NOT_ACCEPTED" -> FeedbackError.NOT_ACCEPTED
                "TOO_MANY_FEEDBACKS" -> FeedbackError.TOO_MANY
                "INVALID_INPUT", "PAYLOAD_TOO_LARGE" -> FeedbackError.REJECTED
                else -> FeedbackError.UNREACHABLE
            }
        )
    }

    private fun request(draft: FeedbackDraft, appInfo: AppInfo) = FeedbackRequest(
        accessKey = ACCESS_KEY,
        id = draft.id,
        type = draft.type.name,
        content = draft.content.trim(),
        appVersion = appInfo.appVersion.take(MAX_INFO_LENGTH),
        osVersion = appInfo.osVersion.take(MAX_INFO_LENGTH),
        device = appInfo.device.take(MAX_INFO_LENGTH),
        replyEmail = draft.replyEmail.trim().ifEmpty { null },
        photo = draft.photo?.let { Base64.getEncoder().encodeToString(it.jpeg) }
    )

    private companion object {
        // 기본값인 필드(이메일, 사진)는 비어 있으면 보내지 않는다.
        val json = Json { ignoreUnknownKeys = true }
    }
}

@Serializable
private data class FeedbackRequest(
    val accessKey: String,
    val id: String,
    val type: String,
    val content: String,
    val appVersion: String,
    val osVersion: String,
    val device: String,
    val replyEmail: String? = null,
    val photo: String? = null
)

@Serializable
private data class FeedbackResponse(
    val success: Boolean = false,
    val data: SavedFeedback? = null,
    val error: ErrorBody? = null
)

@Serializable
private data class SavedFeedback(val id: String, val photoSaved: Boolean = true)

@Serializable
private data class ErrorBody(val code: String = "")
