package com.dodoripyo.app.domain.model

import com.dodoripyo.app.domain.progress.Achievement
import com.dodoripyo.app.domain.progress.LevelGain
import com.dodoripyo.app.domain.progress.LevelProgress
import java.time.LocalTime

data class LevelUp(val fromLevel: Int, val progress: LevelProgress)

/** 세션을 저장하고 얻은 것. [level]은 저장 전과 뒤의 레벨이다. */
data class SessionSavedResult(
    val gainedXp: Int,
    val level: LevelGain,
    val newAchievements: List<Achievement>,
    /** 홈에 골라 둔 악기가 있어, 새로 만난 악기로 바꿔 세울지 권한다. */
    val canOfferHome: Boolean = false,
    /** 연습 알림을 권할 때의 추천 시각. 권하지 않으면 null이다. */
    val reminderOffer: LocalTime? = null
) {
    /** 레벨이 그대로면 null이다. */
    val levelUp: LevelUp? get() = if (level.isLevelUp) LevelUp(level.before.level, level.after) else null
}
