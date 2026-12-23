package com.dodoripyo.app.core.backup

import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream

/** 백업 파일을 문자열로 한 번에 만들지 않고 스트림으로 읽고 쓴다. */
@OptIn(ExperimentalSerializationApi::class)
object BackupJson {
    // 읽을 때 모르는 필드는 무시한다. 새로 생긴 필드는 모두 기본값을 가진다.
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }
    private val headerJson = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class Header(val formatVersion: Int)

    fun readFormatVersion(input: InputStream): Int =
        headerJson.decodeFromStream(Header.serializer(), input).formatVersion

    fun write(data: BackupData, output: OutputStream) = json.encodeToStream(BackupData.serializer(), data, output)

    /** 예전 형식이면 [migrateToCurrent]로 현재 형식까지 바꾼 뒤 읽는다. */
    fun read(input: InputStream, version: Int = BackupData.FORMAT_VERSION): BackupData {
        val root = json.decodeFromStream(JsonObject.serializer(), input)
        return json.decodeFromJsonElement(BackupData.serializer(), migrateToCurrent(root, version))
    }
}
