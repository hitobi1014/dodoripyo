package com.dodoripyo.app.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.progress.AchievementType
import com.dodoripyo.app.domain.progress.LevelCalculator
import com.dodoripyo.app.domain.progress.Title

/** 그 레벨의 칭호. */
@Composable
fun titleText(level: Int): String = stringResource(
    when (LevelCalculator.title(level)) {
        Title.BEGINNER -> R.string.title_beginner
        Title.STUDENT -> R.string.title_student
        Title.PERFORMER -> R.string.title_performer
        Title.SKILLED -> R.string.title_skilled
        Title.MAESTRO -> R.string.title_maestro
    }
)

@Composable
fun achievementName(type: AchievementType): String = stringResource(
    when (type) {
        AchievementType.FIRST_SESSION -> R.string.achievement_first_session
        AchievementType.STREAK_7 -> R.string.achievement_streak_7
        AchievementType.STREAK_30 -> R.string.achievement_streak_30
        AchievementType.TOTAL_10H -> R.string.achievement_total_10h
        AchievementType.TOTAL_100H -> R.string.achievement_total_100h
        AchievementType.SONG_TARGET_BPM -> R.string.achievement_song_target
    }
)
