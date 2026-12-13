package com.dodoripyo.app.feature.session

import java.util.Locale

/** 1시간이 안 되면 "12:34", 넘으면 "1:02:03". */
fun formatTime(seconds: Int): String {
    val hours = seconds / 3600
    val minutes = seconds % 3600 / 60
    val rest = seconds % 60
    return if (hours == 0) {
        String.format(Locale.ROOT, "%02d:%02d", minutes, rest)
    } else {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, rest)
    }
}
