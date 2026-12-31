package com.dodoripyo.app.domain.model

import com.dodoripyo.app.domain.progress.Achievement
import com.dodoripyo.app.domain.progress.LevelProgress

data class LevelUp(val fromLevel: Int, val progress: LevelProgress)

/** 세션을 저장하고 얻은 것. 레벨이 그대로면 [levelUp]은 null이다. */
data class SessionSavedResult(val gainedXp: Int, val levelUp: LevelUp?, val newAchievements: List<Achievement>)
