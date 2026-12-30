package com.dodoripyo.app.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** 곡의 한 구간. [bars]마디 동안 [bpm]과 [rhythm]으로 친다. 박자와 강세, 소리는 곡 전체에 하나다. */
data class TempoSection(val bars: Int, val bpm: Int, val rhythm: Rhythm) {
    fun coerced() = copy(
        bars = bars.coerceIn(BARS_RANGE),
        bpm = bpm.coerceIn(MetronomeSettings.MIN_BPM, MetronomeSettings.MAX_BPM)
    )

    companion object {
        val BARS_RANGE = 1..999
    }
}

/** [index]번째 구간이 시작하는 마디 번호(1부터). */
fun List<TempoSection>.startBar(index: Int): Int = 1 + take(index).sumOf { it.bars }

@Serializable
private data class StoredSection(val bars: Int, val bpm: Int, val rhythm: String)

private val sectionJson = Json { ignoreUnknownKeys = true }

/** 구간이 없으면 null. */
fun encodeSections(sections: List<TempoSection>): String? = sections.ifEmpty { null }?.let { list ->
    sectionJson.encodeToString(list.map { StoredSection(it.bars, it.bpm, it.rhythm.name) })
}

/** 비어 있거나 읽을 수 없으면 구간이 없는 것으로 본다. */
fun decodeSections(text: String?): List<TempoSection> = try {
    text?.let { sectionJson.decodeFromString<List<StoredSection>>(it) }.orEmpty()
        .map { TempoSection(it.bars, it.bpm, Rhythm.of(it.rhythm, 1)).coerced() }
} catch (_: SerializationException) {
    emptyList()
}

/** 지금 들리는 구간과 곡 전체에서 몇 번째 마디인지(1부터). */
data class SectionPosition(val index: Int, val bar: Int)

/** 메트로놈에 올린 구간과 재생 상태. */
data class SectionPlayback(
    val sections: List<TempoSection> = emptyList(),
    /** 끄면 구간을 무시하고 대표 BPM으로 친다. */
    val isOn: Boolean = false,
    /** 다음에 재생할 때 시작할 구간. */
    val startIndex: Int = 0,
    /** 끝나면 처음부터 반복할지. */
    val isLoop: Boolean = true,
    /** 재생 중이 아니면 null. */
    val position: SectionPosition? = null
) {
    val isActive: Boolean get() = isOn && sections.isNotEmpty()
    val currentIndex: Int get() = position?.index ?: startIndex
    val currentBar: Int get() = position?.bar ?: sections.startBar(startIndex)
    val current: TempoSection? get() = sections.getOrNull(currentIndex)

    /** 이어서 칠 구간. 반복을 끄면 마지막 구간 뒤에는 없다. */
    val next: TempoSection?
        get() = sections.getOrNull(currentIndex + 1) ?: sections.firstOrNull().takeIf { isLoop && sections.size > 1 }
}
