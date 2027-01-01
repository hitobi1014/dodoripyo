package com.dodoripyo.app.feature.tuner

import com.dodoripyo.app.core.audio.Note
import com.dodoripyo.app.domain.model.InstrumentKey
import com.dodoripyo.app.domain.model.NoteNaming
import kotlin.math.roundToInt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest

enum class MicPermission {
    /** 아직 묻지 않았거나 묻는 중. */
    UNKNOWN,
    GRANTED,

    /** 거부했지만 다시 물을 수 있다. */
    DENIED,

    /** 다시 묻지 않음. 앱 설정에서만 켤 수 있다. */
    BLOCKED
}

/** 권한 요청의 결과를 상태로 바꾼다. */
fun micPermissionAfterRequest(granted: Boolean, showRationale: Boolean): MicPermission = when {
    granted -> MicPermission.GRANTED
    showRationale -> MicPermission.DENIED
    else -> MicPermission.BLOCKED
}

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

data class TunerUiState(
    val permission: MicPermission = MicPermission.UNKNOWN,
    val micFailed: Boolean = false,
    val frequency: Double? = null,
    /** 실제로 나는 음(실음). */
    val note: Note? = null,
    val naming: NoteNaming = NoteNaming.LETTER,
    val a4Hz: Int = 440,
    /** 직접 고른 악기의 조. null이면 기본 악기의 이름으로 정한다. */
    val selectedKey: InstrumentKey? = null,
    val defaultInstrumentName: String? = null,
    /** 음이 잠시 머물러 맞은 횟수. 늘어날 때 한 번 축하한다. */
    val inTuneCount: Int = 0
) {
    /** 마이크로 듣고 있는지. */
    val isListening: Boolean get() = permission == MicPermission.GRANTED && !micFailed

    /** 소리가 없으면 null. */
    val tuning: Tuning? get() = note?.let { tuningOf(it.cents) }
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

/** 화면이 한 번만 처리할 일. */
enum class TunerEffect { REQUEST_MIC_PERMISSION }
