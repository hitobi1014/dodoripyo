package com.dodoripyo.app.core.common

private const val FIRST_SYLLABLE = '가'
private const val LAST_SYLLABLE = '힣'

/** 초성 하나에 딸린 글자 수 (중성 21 × 종성 28). */
private const val SYLLABLES_PER_INITIAL = 21 * 28

/** 유니코드 한글 글자가 쓰는 초성 순서. */
private const val INITIALS = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"

/** 키보드가 자음 두 개를 이어 칠 때 하나로 합치는 겹받침 글자. */
private val CLUSTERS = mapOf(
    'ㄳ' to "ㄱㅅ",
    'ㄵ' to "ㄴㅈ",
    'ㄶ' to "ㄴㅎ",
    'ㄺ' to "ㄹㄱ",
    'ㄻ' to "ㄹㅁ",
    'ㄼ' to "ㄹㅂ",
    'ㄽ' to "ㄹㅅ",
    'ㄾ' to "ㄹㅌ",
    'ㄿ' to "ㄹㅍ",
    'ㅀ' to "ㄹㅎ",
    'ㅄ' to "ㅂㅅ"
)

/**
 * [query]가 이 글 어디에든 이어서 나오면 true. 띄어쓰기와 대소문자는 무시한다.
 * 검색어의 자음은 그 자음으로 시작하는 글자와도 맞는다. 쌍자음은 다른 자음으로 본다.
 * 빈 검색어는 모두와 맞는다.
 */
fun String.matchesSearch(query: String): Boolean {
    val keyword = query.normalized()
    val text = normalized()
    return (0..text.length - keyword.length).any { start ->
        keyword.indices.all { matches(text[start + it], keyword[it]) }
    }
}

private fun String.normalized(): String = buildString {
    this@normalized.forEach { char ->
        if (!char.isWhitespace()) append(CLUSTERS[char] ?: char)
    }
}

private fun matches(char: Char, key: Char): Boolean = char.equals(key, ignoreCase = true) || initialOf(char) == key

/** 완성된 한글 글자가 아니면 null. */
private fun initialOf(char: Char): Char? =
    if (char in FIRST_SYLLABLE..LAST_SYLLABLE) INITIALS[(char - FIRST_SYLLABLE) / SYLLABLES_PER_INITIAL] else null
