package com.dodoripyo.app.core.designsystem

import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/** 손끝 반응의 종류. 이 밖의 진동은 만들지 않는다. */
enum class DodoHaptic {
    /** 세트나 연습을 끝냈다. */
    COMPLETE,

    /** 할 수 없는 일이다. */
    REJECT,
    TOGGLE_ON,
    TOGGLE_OFF,

    /** 한 칸을 지나갔다. */
    TICK
}

/** 지금 진동해도 되는 범위. */
enum class HapticScope {
    ALL,

    /** 메트로놈이 울리는 중. 진동이 박처럼 느껴지지 않게 완료만 알린다. */
    COMPLETE_ONLY,

    /** 튜너. 진동 소리가 마이크에 들어간다. */
    NONE;

    fun allows(haptic: DodoHaptic): Boolean = when (this) {
        ALL -> true
        COMPLETE_ONLY -> haptic == DodoHaptic.COMPLETE
        NONE -> false
    }
}

val LocalHapticScope = compositionLocalOf { HapticScope.ALL }

/** [sdk]에서 쓸 수 있는 진동 값. 새 값이 없는 버전은 예전부터 있던 비슷한 값으로 바꾼다. */
fun hapticConstant(haptic: DodoHaptic, sdk: Int): Int {
    val hasResult = sdk >= Build.VERSION_CODES.R
    val hasToggle = sdk >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    return when (haptic) {
        DodoHaptic.COMPLETE ->
            if (hasResult) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY

        DodoHaptic.REJECT ->
            if (hasResult) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.VIRTUAL_KEY

        DodoHaptic.TOGGLE_ON ->
            if (hasToggle) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.CLOCK_TICK

        DodoHaptic.TOGGLE_OFF ->
            if (hasToggle) HapticFeedbackConstants.TOGGLE_OFF else HapticFeedbackConstants.CLOCK_TICK

        DodoHaptic.TICK ->
            if (hasToggle) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CLOCK_TICK
    }
}

/** 휴대폰의 터치 진동 설정을 그대로 따른다. 앱에 따로 끄는 설정을 두지 않는다. */
class DodoHaptics internal constructor(private val view: View, private val scope: HapticScope) {
    fun perform(haptic: DodoHaptic) {
        if (scope.allows(haptic)) view.performHapticFeedback(hapticConstant(haptic, Build.VERSION.SDK_INT))
    }
}

@Composable
fun rememberDodoHaptics(): DodoHaptics {
    val view = LocalView.current
    val scope = LocalHapticScope.current
    return remember(view, scope) { DodoHaptics(view, scope) }
}

/**
 * 눌러서 [isOn]이 실제로 바뀌면 켬·끔 진동을 한 번 준다. 돌려준 함수를 누를 때 부른다.
 * 저장된 값을 읽어 와 바뀐 것과, 이미 고른 칩을 다시 누른 것에는 반응하지 않는다.
 */
@Composable
fun rememberToggleHaptic(isOn: Boolean): () -> Unit {
    val haptics = rememberDodoHaptics()
    return rememberTapResponse(isOn) { haptics.perform(if (it) DodoHaptic.TOGGLE_ON else DodoHaptic.TOGGLE_OFF) }
}

/** 사용자가 누른 뒤 곧이어 [state]가 바뀌었을 때만 [onChanged]를 부른다. 돌려준 함수를 누를 때 부른다. */
@Composable
fun <T> rememberTapResponse(state: T, onChanged: (T) -> Unit): () -> Unit {
    val gate = remember { TapGate() }
    LaunchedEffect(state) {
        if (gate.consume(SystemClock.uptimeMillis())) onChanged(state)
    }
    return remember(gate) { { gate.tap(SystemClock.uptimeMillis()) } }
}

/** 누른 것과 상태 변화를 짝짓는다. 오래된 누름은 버린다. */
internal class TapGate {
    private var tappedAt: Long? = null

    fun tap(now: Long) {
        tappedAt = now
    }

    fun consume(now: Long): Boolean {
        val tapped = tappedAt ?: return false
        tappedAt = null
        return now - tapped <= MAX_WAIT_MS
    }

    private companion object {
        const val MAX_WAIT_MS = 1_000L
    }
}
