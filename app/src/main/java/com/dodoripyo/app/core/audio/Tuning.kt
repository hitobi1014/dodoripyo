package com.dodoripyo.app.core.audio

import kotlin.math.roundToInt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest

/** 음이 맞았는지. 화면에 보이는 정수 센트로 판단해 문구와 숫자가 어긋나지 않게 한다. */
enum class Tuning { IN_TUNE, LOW, HIGH }

const val IN_TUNE_CENTS = 10

fun tuningOf(cents: Double): Tuning {
    val shown = cents.roundToInt()
    return when {
        shown < -IN_TUNE_CENTS -> Tuning.LOW
        shown > IN_TUNE_CENTS -> Tuning.HIGH
        else -> Tuning.IN_TUNE
    }
}

/** 맞은 채로 이만큼 머물러야 맞았다고 본다. */
internal const val IN_TUNE_HOLD_MS = 500L

/** 맞은 음이 [holdMs] 동안 그대로면 횟수를 하나 올린다. 벗어났다 다시 맞거나 다른 음이 맞으면 새로 잰다. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<Note?>.inTuneCounts(holdMs: Long = IN_TUNE_HOLD_MS): Flow<Int> {
    var count = 0
    return map { note -> note?.takeIf { tuningOf(it.cents) == Tuning.IN_TUNE }?.copy(cents = 0.0) }
        .distinctUntilChanged()
        .transformLatest { pitch ->
            if (pitch != null) {
                delay(holdMs)
                emit(++count)
            }
        }
        .onStart { emit(0) }
}
