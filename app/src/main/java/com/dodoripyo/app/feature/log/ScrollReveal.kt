package com.dodoripyo.app.feature.log

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 내용을 읽어 내려가면 숨고, 되돌아 올라오면 나타나는 것의 상태.
 * 손끝이 조금 흔들린 것에는 반응하지 않게 같은 방향으로 [threshold]px 넘게 움직여야 바뀐다.
 */
@Stable
class ScrollReveal(private val threshold: Int) {
    var isShown by mutableStateOf(true)
        private set

    // 방향이 바뀐 자리. 여기서부터 얼마나 움직였는지 잰다.
    private var turningPoint = 0

    /** [offset]은 맨 위에서 내려온 거리다. */
    fun onScroll(offset: Int) {
        turningPoint = if (isShown) minOf(turningPoint, offset) else maxOf(turningPoint, offset)
        when {
            // 맨 위에서는 늘 보인다.
            offset <= threshold -> show(offset)

            isShown && offset - turningPoint > threshold -> {
                isShown = false
                turningPoint = offset
            }

            !isShown && turningPoint - offset > threshold -> show(offset)
        }
    }

    private fun show(offset: Int) {
        if (!isShown) turningPoint = offset
        isShown = true
    }
}
