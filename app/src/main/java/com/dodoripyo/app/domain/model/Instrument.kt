package com.dodoripyo.app.domain.model

/** [color]는 ARGB 값이다. */
data class Instrument(val id: String, val name: String, val color: Int)

/** 악기에 쌓인 연습. [isPracticing]이면 지금 이 악기로 연습하는 중이다. */
data class InstrumentUsage(val recordCount: Int, val minutes: Int, val isPracticing: Boolean)
