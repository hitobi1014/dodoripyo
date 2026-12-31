package com.dodoripyo.app.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.progress.AchievementType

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
