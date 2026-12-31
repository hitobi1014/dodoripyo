package com.dodoripyo.app.core.feedback

import java.io.BufferedInputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/** 정한 응답을 차례로 주고 받은 본문을 기억하는 서버. 응답이 다 떨어지면 답 없이 끊는다. */
class FakeFeedbackServer(vararg responses: Pair<Int, String>) : AutoCloseable {
    private val socket = ServerSocket(0, 5, InetAddress.getLoopbackAddress())
    private val replies = ArrayDeque(responses.toList())
    val requests = CopyOnWriteArrayList<JsonObject>()
    val client = FeedbackClient("http://${socket.inetAddress.hostAddress}:${socket.localPort}/api/feedback")

    init {
        thread(isDaemon = true) {
            while (!socket.isClosed) runCatching { serve() }
        }
    }

    private fun serve() = socket.accept().use { connection ->
        val input = BufferedInputStream(connection.getInputStream())
        var length = 0
        while (true) {
            val line = input.readHeaderLine()
            if (line.isEmpty()) break
            if (line.startsWith("Content-Length:", ignoreCase = true)) length = line.substringAfter(':').trim().toInt()
        }
        requests += Json.parseToJsonElement(input.readNBytes(length).decodeToString()).jsonObject
        val (status, body) = replies.removeFirstOrNull() ?: return@use
        val bytes = body.encodeToByteArray()
        connection.getOutputStream().run {
            write(
                "HTTP/1.1 $status X\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".encodeToByteArray()
            )
            write(bytes)
            flush()
        }
    }

    private fun InputStream.readHeaderLine(): String = buildString {
        while (true) {
            val next = read()
            if (next < 0 || next == '\n'.code) break
            if (next != '\r'.code) append(next.toChar())
        }
    }

    override fun close() = socket.close()

    companion object {
        fun saved(photoSaved: Boolean = true) =
            201 to """{"success":true,"data":{"id":"x","photoSaved":$photoSaved},"timestamp":1}"""

        fun error(status: Int, code: String) =
            status to """{"success":false,"error":{"code":"$code","message":"m"},"timestamp":1}"""
    }
}
