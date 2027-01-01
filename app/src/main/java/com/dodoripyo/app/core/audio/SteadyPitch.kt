package com.dodoripyo.app.core.audio

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformLatest

/** 화면에 보여 줄 음. 소리가 끝나 흐리게 남겨 둔 음이면 [isFading]이다. */
data class SteadyPitch(val frequency: Double, val note: Note, val isFading: Boolean = false)

// 실제 악기로 재며 다듬을 시작값이다.

/** 새 음은 이만큼 이어져야 보여 준다. 스쳐 지나가는 음을 거른다. */
internal const val PITCH_HOLD_MS = 150L

/** 소리가 끝난 뒤 마지막 음을 남겨 두는 시간. */
internal const val PITCH_LINGER_MS = 1_000L

/** 클릭이 마이크에 들어와 계산에서 빠질 때까지. */
internal const val CLICK_MASK_MS = 180L

/** 클릭 사이가 이보다 짧으면 들을 틈이 없어 가리지 않는다. */
internal const val CLICK_MASK_MIN_GAP_MS = 300L

/** 메트로놈이 막 울려 마이크 소리를 믿을 수 없는 때. */
class ClickMask {
    @Volatile
    private var maskedUntil = Long.MIN_VALUE
    private var lastClickAt: Long? = null

    fun onClick(now: Long) {
        val gap = lastClickAt?.let { now - it }
        lastClickAt = now
        if (gap == null || gap >= CLICK_MASK_MIN_GAP_MS) maskedUntil = now + CLICK_MASK_MS
    }

    /** 다시 믿을 수 있을 때까지 남은 시간(ms). 지금 믿어도 되면 0. */
    fun remainingMs(now: Long): Long = if (now >= maskedUntil) 0 else maskedUntil - now
}

/** 지금 보여 주는 음과, 보여 주기 전에 기다리는 음. */
private class PitchHolder {
    private var shown: SteadyPitch? = null
    private var waiting: SteadyPitch? = null
    private var waitingSince = 0L

    /** 보여 주고 있거나 기다리던 음이면 클릭이 울리는 중에도 믿는다. */
    fun isExpected(pitch: SteadyPitch?): Boolean {
        val midi = pitch?.note?.midi ?: return false
        return midi == shown?.note?.midi || midi == waiting?.note?.midi
    }

    fun update(pitch: SteadyPitch?, now: Long): SteadyPitch? {
        when {
            pitch == null -> {
                waiting = null
                shown = shown?.copy(isFading = true)
            }

            pitch.note.midi == shown?.note?.midi -> {
                waiting = null
                shown = pitch
            }

            else -> {
                if (pitch.note.midi != waiting?.note?.midi) waitingSince = now
                waiting = pitch
                if (now - waitingSince >= PITCH_HOLD_MS) settle()
            }
        }
        return shown
    }

    /** 새 신호 없이 기다릴 만큼 기다렸다. 기다리던 음은 보여 주고, 흐려진 음은 지운다. */
    fun settle(): SteadyPitch? {
        val next = waiting
        if (next != null) {
            shown = next
            waiting = null
        } else if (shown?.isFading == true) {
            shown = null
        }
        return shown
    }
}

/**
 * 연습하며 곁눈으로 보기 좋게 다듬는다. 새 음은 잠시 이어져야 나오고, 소리가 끝나면 마지막 음이 흐려졌다 사라진다.
 * [mask]가 가린 동안 튀어나온 다른 음과 끊김은 가림이 끝날 때까지 이어질 때만 받는다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun Flow<SteadyPitch?>.steady(
    mask: ClickMask = ClickMask(),
    now: () -> Long = { System.nanoTime() / NANOS_PER_MS }
): Flow<SteadyPitch?> = flow {
    val holder = PitchHolder()
    emitAll(
        transformLatest { pitch ->
            // 그사이 새 신호가 오면 이 신호는 버려진다.
            if (!holder.isExpected(pitch)) delay(mask.remainingMs(now()))
            emit(holder.update(pitch, now()))
            delay(if (pitch == null) PITCH_LINGER_MS else PITCH_HOLD_MS)
            emit(holder.settle())
        }
    )
}.distinctUntilChanged()

private const val NANOS_PER_MS = 1_000_000L
