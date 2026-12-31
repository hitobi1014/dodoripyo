package com.dodoripyo.app.feature.widget

import com.dodoripyo.app.domain.model.AccentColor
import com.dodoripyo.app.domain.model.AppSettings
import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.progress.CharacterCalculator
import com.dodoripyo.app.domain.progress.GrassCalculator
import com.dodoripyo.app.domain.progress.GrassDay
import com.dodoripyo.app.domain.progress.HomeCharacter
import com.dodoripyo.app.domain.progress.StreakCalculator
import com.dodoripyo.app.domain.progress.toSessionRecord
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate

/** 홈 화면 위젯에 그릴 것. 캐릭터와 연속일은 앱의 홈과 같은 계산을 쓴다. */
data class WidgetUiState(
    val today: LocalDate,
    val character: HomeCharacter,
    val streak: Int,
    /** 오늘까지 7일. */
    val week: List<GrassDay>,
    val isPracticing: Boolean,
    val accent: AccentColor
) {
    val isAwake: Boolean get() = isPracticing || character.hasPracticedToday
}

fun widgetUiState(
    records: List<PracticeRecord>,
    settings: AppSettings,
    isPracticing: Boolean,
    clock: Clock
): WidgetUiState {
    val sessions = records.map { it.toSessionRecord() }
    return WidgetUiState(
        today = LocalDate.now(clock),
        character = CharacterCalculator(clock).character(sessions, settings.streakMinMinutes, settings.homeIcon),
        streak = StreakCalculator(clock).streak(sessions, settings.streakMinMinutes),
        week = GrassCalculator(clock).days(sessions, DayOfWeek.entries.size),
        isPracticing = isPracticing,
        accent = settings.accent
    )
}
