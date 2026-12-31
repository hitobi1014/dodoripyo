package com.dodoripyo.app.core.designsystem

import android.content.res.Resources
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.progress.CharacterComment
import com.dodoripyo.app.domain.progress.HomeCharacter
import com.dodoripyo.app.domain.progress.rotatedByDay
import java.time.LocalDate

/** 홈 캐릭터가 할 말. 상황에 맞는 말, 악기별 말, 평소 말 순서이고 묶음마다 날짜에 따라 첫 말이 달라진다. */
fun characterLines(resources: Resources, character: HomeCharacter, today: LocalDate): List<String> {
    fun lines(id: Int, vararg args: Any) = resources.getStringArray(id).map { it.format(*args) }

    val day = today.toEpochDay()
    val situation = when (val comment = character.comment) {
        CharacterComment.NewIcon -> lines(R.array.comment_new_icon)
        CharacterComment.Comeback -> lines(R.array.comment_comeback)
        is CharacterComment.DoneToday -> lines(R.array.comment_done_today, comment.minutes)
        is CharacterComment.NearLevelUp -> lines(R.array.comment_near_level_up, comment.minutes)
        is CharacterComment.KeepStreak -> lines(R.array.comment_keep_streak, comment.minutes, comment.day)
        CharacterComment.Daily -> emptyList()
    }
    return rotatedByDay(situation, day) +
        rotatedByDay(lines(levelArt(character.icon).lines), day) +
        rotatedByDay(lines(R.array.comment_daily), day)
}
