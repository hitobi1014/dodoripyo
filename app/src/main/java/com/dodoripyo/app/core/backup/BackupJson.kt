package com.dodoripyo.app.core.backup

import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream

/** 백업 파일을 문자열로 한 번에 만들지 않고 스트림으로 읽고 쓴다. */
@OptIn(ExperimentalSerializationApi::class)
object BackupJson {
    private val json = Json { encodeDefaults = true }
    private val headerJson = Json { ignoreUnknownKeys = true }

    @Serializable
    private data class Header(val formatVersion: Int)

    fun readFormatVersion(input: InputStream): Int =
        headerJson.decodeFromStream(Header.serializer(), input).formatVersion

    fun write(data: BackupData, output: OutputStream) = json.encodeToStream(BackupData.serializer(), data, output)

    fun read(input: InputStream): BackupData = json.decodeFromStream(BackupData.serializer(), input)
}
