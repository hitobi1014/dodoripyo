package com.dodoripyo.app.data.repository

import com.dodoripyo.app.core.feedback.FakeFeedbackServer
import com.dodoripyo.app.domain.model.AppInfo
import com.dodoripyo.app.domain.model.FeedbackError
import com.dodoripyo.app.domain.model.FeedbackPhoto
import com.dodoripyo.app.domain.model.FeedbackResult
import com.dodoripyo.app.domain.model.FeedbackType
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackRepositoryTest {
    private val appInfo = AppInfo("1.0.0", "Android 16", "Pixel")

    private fun FakeFeedbackServer.repository() = FeedbackRepository(client, appInfo)

    private val FakeFeedbackServer.ids get() = requests.map { it.getValue("id").jsonPrimitive.content }

    @Test
    fun `보내지 못하면 쓴 내용이 남고 다시 보낼 때 같은 id를 쓴다`() = runTest {
        val offline = FakeFeedbackServer.error(500, "INTERNAL")
        FakeFeedbackServer(offline, FakeFeedbackServer.saved()).use { server ->
            val repository = server.repository()
            repository.setType(FeedbackType.IMPROVEMENT)
            repository.setContent("어두운 화면")

            assertEquals(FeedbackResult.Failed(FeedbackError.UNREACHABLE), repository.send())
            assertEquals("어두운 화면", repository.draft.value.content)
            assertFalse(repository.isSending.value)

            assertEquals(FeedbackResult.Sent(isPhotoSaved = true), repository.send())
            assertEquals(1, server.ids.toSet().size)
            assertEquals("", repository.draft.value.content)
        }
    }

    @Test
    fun `실패한 뒤 내용을 고치면 새 의견으로 보낸다`() = runTest {
        FakeFeedbackServer(FakeFeedbackServer.error(500, "INTERNAL"), FakeFeedbackServer.saved()).use { server ->
            val repository = server.repository()
            repository.setContent("처음")
            repository.send()
            repository.setContent("고침")
            repository.send()

            assertNotEquals(server.ids[0], server.ids[1])
        }
    }

    @Test
    fun `사진만 저장되지 않으면 같은 id로 한 번 더 보낸다`() = runTest {
        FakeFeedbackServer(FakeFeedbackServer.saved(photoSaved = false), FakeFeedbackServer.saved()).use { server ->
            val repository = server.repository()
            repository.setContent("사진")
            repository.setPhoto(FeedbackPhoto(byteArrayOf(1)))

            assertEquals(FeedbackResult.Sent(isPhotoSaved = true), repository.send())
            assertEquals(2, server.requests.size)
            assertEquals(1, server.ids.toSet().size)
            assertNull(repository.draft.value.photo)
        }
    }

    @Test
    fun `사진을 다시 보내다 끊겨도 글은 받은 것으로 알린다`() = runTest {
        FakeFeedbackServer(
            FakeFeedbackServer.saved(photoSaved = false),
            FakeFeedbackServer.error(500, "INTERNAL")
        ).use { server ->
            val repository = server.repository()
            repository.setContent("사진")

            assertEquals(FeedbackResult.Sent(isPhotoSaved = false), repository.send())
        }
    }

    @Test
    fun `사진을 빼면 사진을 보내지 않는다`() = runTest {
        FakeFeedbackServer(FakeFeedbackServer.saved()).use { server ->
            val repository = server.repository()
            repository.setContent("글만")
            repository.setPhoto(FeedbackPhoto(byteArrayOf(1)))
            repository.setPhoto(null)
            repository.send()

            assertFalse("photo" in server.requests.single())
        }
    }

    @Test
    fun `내용은 1000자까지 받고 이모지를 반으로 자르지 않는다`() {
        FakeFeedbackServer().use { server ->
            val repository = server.repository()
            repository.setContent("가".repeat(1_001))
            assertEquals(1_000, repository.draft.value.content.length)

            repository.setContent("가".repeat(999) + "🎵")
            assertEquals("가".repeat(999), repository.draft.value.content)
        }
    }

    @Test
    fun `이메일은 비워도 되고 쓰면 형식을 본다`() {
        FakeFeedbackServer().use { server ->
            val repository = server.repository()

            fun isValid(email: String): Boolean {
                repository.setReplyEmail(email)
                return repository.draft.value.isEmailValid
            }
            assertTrue(isValid(""))
            assertTrue(isValid(" me@example.co.kr "))
            listOf("me", "me@example", "me@example.", "a b@example.com", "a@@example.com").forEach {
                assertFalse(it, isValid(it))
            }
        }
    }
}
