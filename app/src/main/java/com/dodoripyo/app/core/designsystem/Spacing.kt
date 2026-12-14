package com.dodoripyo.app.core.designsystem

import androidx.compose.ui.unit.dp

// docs/ui-guide.md 4. 모양과 간격
object DodoSpacing {
    val tiny = 4.dp
    val small = 8.dp
    val medium = 12.dp
    val card = 16.dp
    val screen = 20.dp
    val large = 32.dp
    val xLarge = 48.dp

    /** 목록 끝이 떠 있는 추가 버튼에 가리지 않게 두는 여백. */
    val fabClearance = 96.dp
}

object DodoRadius {
    val button = 8.dp
    val card = 8.dp
    val chip = 4.dp

    /** 잔디 칸과 진행 바. */
    val bar = 2.dp
}
