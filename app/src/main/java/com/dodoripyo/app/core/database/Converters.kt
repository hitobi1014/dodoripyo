package com.dodoripyo.app.core.database

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json

/** 목록 값은 JSON 문자열로 저장한다. */
class Converters {
    @TypeConverter
    fun fromIntList(value: List<Int>): String = Json.encodeToString(value)

    @TypeConverter
    fun toIntList(value: String): List<Int> = Json.decodeFromString(value)
}
