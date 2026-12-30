package com.dodoripyo.app.feature.tuner

import com.dodoripyo.app.core.audio.Note
import com.dodoripyo.app.domain.model.NoteNaming
import kotlin.math.roundToInt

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
    val note: Note? = null,
    val naming: NoteNaming = NoteNaming.LETTER,
    val a4Hz: Int = 440
) {
    /** 마이크로 듣고 있는지. */
    val isListening: Boolean get() = permission == MicPermission.GRANTED && !micFailed

    /** 소리가 없으면 null. */
    val tuning: Tuning? get() = note?.let { tuningOf(it.cents) }
}

/** 화면이 한 번만 처리할 일. */
enum class TunerEffect { REQUEST_MIC_PERMISSION }
