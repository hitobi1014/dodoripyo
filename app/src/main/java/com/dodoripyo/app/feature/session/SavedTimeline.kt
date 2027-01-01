package com.dodoripyo.app.feature.session

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.dodoripyo.app.core.designsystem.DodoHaptic
import com.dodoripyo.app.core.designsystem.isMotionEnabled
import com.dodoripyo.app.core.designsystem.rememberDodoHaptics
import com.dodoripyo.app.domain.model.SessionSavedResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 저장 화면에서 한 가지가 움직이는 때(ms). */
internal data class SavedStage(val start: Int, val duration: Int) {
    val end: Int get() = start + duration

    /** [time]에 얼마나 왔는지(0~1). */
    fun progress(time: Float): Float = ((time - start) / duration).coerceIn(0f, 1f)
}

/** XP, 레벨 막대, 레벨 업, 업적과 권유 순서로 하나씩 나온다. 없는 것은 건너뛰고 모두 2초 안에 끝난다. */
internal class SavedTimeline(hasLevelUp: Boolean, hasMore: Boolean) {
    val xp = SavedStage(0, 600)
    val bar = SavedStage(xp.end, 500)
    val levelUp = SavedStage(bar.end, if (hasLevelUp) 350 else 0)
    val more = SavedStage(levelUp.end, if (hasMore) 550 else 0)
    val total: Int = more.end
}

internal class SavedPlayback(
    val timeline: SavedTimeline,
    private val time: Animatable<Float, *>,
    private val onSkip: () -> Unit
) {
    fun progress(stage: SavedStage): Float = if (stage.duration == 0) 1f else stage.progress(time.value)

    /** 바로 끝 모습으로 바꾼다. */
    fun skip() {
        if (time.isRunning) onSkip()
    }
}

/** 처음 한 번만 처음부터 보여 준다. 화면을 돌리거나 다시 그리면 끝 모습이다. */
@Composable
internal fun rememberSavedPlayback(result: SessionSavedResult): SavedPlayback {
    val timeline = remember(result) {
        SavedTimeline(
            hasLevelUp = result.levelUp != null,
            hasMore = result.newAchievements.isNotEmpty() || result.reminderOffer != null
        )
    }
    var isPlayed by rememberSaveable { mutableStateOf(false) }
    val time = remember { Animatable(if (isPlayed) timeline.total.toFloat() else 0f) }
    val scope = rememberCoroutineScope()
    val haptics = rememberDodoHaptics()
    LaunchedEffect(Unit) {
        if (isPlayed) return@LaunchedEffect
        isPlayed = true
        haptics.perform(DodoHaptic.COMPLETE)
        val end = timeline.total.toFloat()
        // 애니메이션을 껐거나 눌러서 건너뛰면 레벨 업 진동은 완료 진동과 겹치므로 주지 않는다.
        if (result.levelUp != null && isMotionEnabled()) {
            launch {
                val passed = snapshotFlow { time.value }.first { it >= timeline.levelUp.start }
                if (passed < end) haptics.perform(DodoHaptic.COMPLETE)
            }
        }
        time.animateTo(end, tween(timeline.total, easing = LinearEasing))
    }
    return remember(timeline, time) {
        SavedPlayback(timeline, time) { scope.launch { time.snapTo(timeline.total.toFloat()) } }
    }
}
