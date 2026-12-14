package com.dodoripyo.app.domain.model

import com.dodoripyo.app.domain.progress.Achievement
import com.dodoripyo.app.domain.progress.LevelProgress

/** 레벨 업. [instrumentName]이 null이면 전체 레벨이다. */
data class LevelUp(val instrumentName: String?, val fromLevel: Int, val progress: LevelProgress)

/** 세션을 저장하고 얻은 것. */
data class SessionSavedResult(val gainedXp: Int, val levelUps: List<LevelUp>, val newAchievements: List<Achievement>)
