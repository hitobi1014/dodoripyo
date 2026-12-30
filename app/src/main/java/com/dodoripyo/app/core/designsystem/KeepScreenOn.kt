package com.dodoripyo.app.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn

/**
 * [condition]이 참이고 이 요소가 화면에 있는 동안 화면이 저절로 꺼지지 않게 한다.
 * 악기를 들고 있으면 화면을 만질 수 없기 때문이다.
 */
fun Modifier.keepScreenOnWhile(condition: Boolean): Modifier = if (condition) keepScreenOn() else this
