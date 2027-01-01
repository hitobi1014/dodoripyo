package com.dodoripyo.app.core.designsystem

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset

/**
 * 생기거나 사라지거나 자리를 옮긴 줄이 미끄러져 자리를 찾는다. 줄에는 key가 있어야 한다.
 * 검색어를 치는 동안에는 결과가 바로 보이게 [isOn]을 끈다.
 */
fun LazyItemScope.listMotion(isOn: Boolean = true): Modifier =
    if (isOn) itemMotion(DodoMotion.base(), DodoMotion.base()) else Modifier

/** 접거나 펼치는 묶음. 아래 줄이 묶음의 높이만큼 함께 움직인다. */
fun LazyItemScope.foldMotion(isOn: Boolean = true): Modifier =
    if (isOn) itemMotion(DodoMotion.expand(), DodoMotion.expand()) else Modifier

private fun LazyItemScope.itemMotion(fade: FiniteAnimationSpec<Float>, move: FiniteAnimationSpec<IntOffset>): Modifier =
    Modifier.animateItem(fadeInSpec = fade, placementSpec = move, fadeOutSpec = fade)
