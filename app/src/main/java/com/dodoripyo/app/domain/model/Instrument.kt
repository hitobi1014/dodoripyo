package com.dodoripyo.app.domain.model

/** [color]는 ARGB 값이다. [key]가 null이면 이름에 맞는 조다. */
data class Instrument(val id: String, val name: String, val color: Int, val key: InstrumentKey? = null)

/** 새로 더할 악기. [keyByName]은 조를 저장하지 않은 같은 이름의 악기가 어느 조인지 알려 준다. */
data class NewInstrument(val name: String, val color: Int, val key: InstrumentKey, val keyByName: InstrumentKey = key)

/** 악기에 쌓인 연습. [isPracticing]이면 지금 이 악기로 연습하는 중이다. */
data class InstrumentUsage(val recordCount: Int, val minutes: Int, val isPracticing: Boolean)
