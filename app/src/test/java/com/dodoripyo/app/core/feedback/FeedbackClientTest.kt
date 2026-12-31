package com.dodoripyo.app.core.feedback

import com.dodoripyo.app.domain.model.AppInfo
import com.dodoripyo.app.domain.model.FeedbackDraft
import com.dodoripyo.app.domain.model.FeedbackError
import com.dodoripyo.app.domain.model.FeedbackPhoto
import com.dodoripyo.app.domain.model.FeedbackResult
import com.dodoripyo.app.domain.model.FeedbackType
import java.util.Base64
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackClientTest {
    private val appInfo = AppInfo("1.0.0", "Android 16", "기기".repeat(80))
    private val draft = FeedbackDraft(id = "id-1", content = " 소리가 끊겨요 ")

    @Test
    fun `빈 이메일과 사진은 보내지 않고 긴 기기 이름은 자른다`() {
        FakeFeedbackServer(FakeFeedbackServer.saved()).use { server ->
            assertEquals(FeedbackResult.Sent(isPhotoSaved = true), server.client.send(draft, appInfo))

            val body = server.requests.single()
            assertEquals("id-1", body.getValue("id").jsonPrimitive.content)
            assertEquals("BUG", body.getValue("type").jsonPrimitive.content)
            assertEquals("소리가 끊겨요", body.getValue("content").jsonPrimitive.content)
            assertEquals("Android 16", body.getValue("osVersion").jsonPrimitive.content)
            assertEquals(100, body.getValue("device").jsonPrimitive.content.length)
            assertTrue(body.getValue("accessKey").jsonPrimitive.content.startsWith("wpf_"))
            assertFalse("replyEmail" in body)
            assertFalse("photo" in body)
        }
    }

    @Test
    fun `사진은 base64로 이메일은 앞뒤 공백 없이 보낸다`() {
        val jpeg = byteArrayOf(-1, -40, 0, 127)
        FakeFeedbackServer(FakeFeedbackServer.saved(photoSaved = false)).use { server ->
            val result = server.client.send(
                draft.copy(type = FeedbackType.IMPROVEMENT, replyEmail = " a@b.co ", photo = FeedbackPhoto(jpeg)),
                appInfo
            )

            assertEquals(FeedbackResult.Sent(isPhotoSaved = false), result)
            val body = server.requests.single()
            assertEquals("IMPROVEMENT", body.getValue("type").jsonPrimitive.content)
            assertEquals("a@b.co", body.getValue("replyEmail").jsonPrimitive.content)
            assertArrayEquals(jpeg, Base64.getDecoder().decode(body.getValue("photo").jsonPrimitive.content))
        }
    }

    @Test
    fun `서버가 거절한 까닭을 구분한다`() {
        assertEquals(FeedbackError.NOT_ACCEPTED, errorFor(FakeFeedbackServer.error(403, "FEEDBACK_NOT_ACCEPTED")))
        assertEquals(FeedbackError.TOO_MANY, errorFor(FakeFeedbackServer.error(429, "TOO_MANY_FEEDBACKS")))
        assertEquals(FeedbackError.REJECTED, errorFor(FakeFeedbackServer.error(400, "INVALID_INPUT")))
        assertEquals(FeedbackError.REJECTED, errorFor(FakeFeedbackServer.error(413, "PAYLOAD_TOO_LARGE")))
        assertEquals(FeedbackError.UNREACHABLE, errorFor(FakeFeedbackServer.error(500, "INTERNAL")))
    }

    @Test
    fun `와이파이 로그인 화면이 대신 답하면 보낸 것으로 보지 않는다`() {
        assertEquals(FeedbackError.UNREACHABLE, errorFor(200 to "<html>로그인</html>"))
        assertEquals(FeedbackError.UNREACHABLE, errorFor(302 to ""))
        assertEquals(FeedbackError.UNREACHABLE, errorFor(200 to "{}"))
    }

    @Test
    fun `서버에 닿지 못하면 실패로 알린다`() {
        val server = FakeFeedbackServer().apply { close() }

        assertEquals(FeedbackResult.Failed(FeedbackError.UNREACHABLE), server.client.send(draft, appInfo))
    }

    @Test
    fun `큰 사진은 줄여 읽되 필요한 크기보다 작아지지 않는다`() {
        assertEquals(1, sampleSize(1_080, 2_400))
        assertEquals(1, sampleSize(3_000, 4_000))
        assertEquals(2, sampleSize(4_800, 3_600))
        assertEquals(4, sampleSize(12_000, 9_000))
        assertEquals(1, sampleSize(-1, -1))
    }

    private fun errorFor(response: Pair<Int, String>): FeedbackError? =
        FakeFeedbackServer(response).use { (it.client.send(draft, appInfo) as? FeedbackResult.Failed)?.error }
}
