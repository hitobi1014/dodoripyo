package com.dodoripyo.app.feature.session

import java.util.Locale

/** 1시간이 안 되면 "06:12", 넘으면 "1:02:03". */
fun formatTime(seconds: Int): String = if (seconds < 3600) {
    String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)
} else {
    String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds % 3600 / 60, seconds % 60)
}

/** 세션 총 시간. 예: "00:24:13". */
fun formatClock(seconds: Int): String =
    String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds % 3600 / 60, seconds % 60)

/** 남은 시간은 올림해서 0초가 되는 순간에 끝난다. */
fun remainingSeconds(millis: Long): Int = ((millis + 999) / 1000).toInt()
