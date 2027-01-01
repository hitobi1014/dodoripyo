package com.dodoripyo.app.core.designsystem

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 움직임의 시간과 세기. 화면 코드에 숫자를 직접 쓰지 않고 여기 값을 쓴다(docs/ui-guide.md 7절).
 * 상태와 저장은 바로 바뀌고 움직임은 뒤따를 뿐이다.
 */
object DodoMotion {
    const val PRESS = 80
    const val QUICK = 120
    const val BASE = 200
    const val EXPAND = 220

    /** 숫자가 굴러가는 시간. */
    const val ROLL = 160

    /** 막대가 차오르는 시간. */
    const val FILL = 400

    /** 눌렀을 때 줄어드는 크기. */
    const val PRESSED_SCALE = 0.97f

    /** 눌렀다 떼거나 톡 튀어 오를 때의 탄성. */
    fun <T> bouncy(): AnimationSpec<T> =
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)

    fun <T> quick(): FiniteAnimationSpec<T> = tween(QUICK)

    fun <T> base(): FiniteAnimationSpec<T> = tween(BASE, easing = FastOutSlowInEasing)

    fun <T> expand(): FiniteAnimationSpec<T> = tween(EXPAND, easing = FastOutSlowInEasing)
}

/**
 * 휴대폰에서 애니메이션을 켜 두었는지. Compose 애니메이션은 꺼 두면 저절로 바로 끝나므로,
 * 기다리는 시간을 직접 두거나 계속 도는 움직임만 이 값을 본다.
 */
fun isMotionEnabled(): Boolean = ValueAnimator.areAnimatorsEnabled()

/** [source]가 눌려 있는 동안 살짝 줄어들고 떼면 튕겨 돌아온다. 그릴 때만 바뀌어 자리는 그대로다. */
@Composable
fun Modifier.pressScale(source: InteractionSource): Modifier {
    val scale = remember(source) { Animatable(1f) }
    LaunchedEffect(source) {
        var pressing: Job? = null
        source.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> pressing = launch(start = CoroutineStart.UNDISPATCHED) {
                    scale.animateTo(DodoMotion.PRESSED_SCALE, tween(DodoMotion.PRESS))
                }

                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    val press = pressing
                    // 짧게 톡 눌러도 끝까지 줄었다가 돌아온다.
                    launch {
                        press?.join()
                        scale.animateTo(1f, DodoMotion.bouncy())
                    }
                }
            }
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
