package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/** 첫 사용 안내가 가리킬 수 있는 자리. */
enum class CoachTarget {
    LOG_START,
    LOG_GRASS,
    LOG_RECENT,
    LIBRARY_SEGMENTS,
    LIBRARY_FOLDERS,
    LIBRARY_FILTER,
    LIBRARY_ADD,
    BOTTOM_BAR
}

/** 화면에 나와 있는 [CoachTarget]의 자리. 앱에 하나만 두고 화면은 [coachTarget]으로 자기 자리를 알린다. */
@Stable
class CoachTargets {
    internal class Place(val requester: BringIntoViewRequester) {
        var bounds by mutableStateOf(Rect.Zero)
    }

    private val places = mutableStateMapOf<CoachTarget, Place>()

    operator fun contains(target: CoachTarget): Boolean = target in places

    fun boundsOf(target: CoachTarget): Rect? = places[target]?.bounds

    /** 가려져 있으면 보이는 곳까지 화면을 굴린다. */
    suspend fun show(target: CoachTarget) {
        places[target]?.requester?.bringIntoView()
    }

    internal fun add(target: CoachTarget, place: Place) {
        places[target] = place
    }

    internal fun remove(target: CoachTarget, place: Place) {
        if (places[target] === place) places.remove(target)
    }
}

val LocalCoachTargets = staticCompositionLocalOf { CoachTargets() }

/** 이 자리를 첫 사용 안내가 가리킬 수 있게 한다. */
@Composable
fun Modifier.coachTarget(target: CoachTarget): Modifier {
    val targets = LocalCoachTargets.current
    val place = remember { CoachTargets.Place(BringIntoViewRequester()) }
    DisposableEffect(targets, target) {
        targets.add(target, place)
        onDispose { targets.remove(target, place) }
    }
    return bringIntoViewRequester(place.requester).onGloballyPositioned { place.bounds = it.boundsInRoot() }
}
