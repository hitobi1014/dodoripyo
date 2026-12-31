package com.dodoripyo.app.feature.log

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.LevelBadge
import com.dodoripyo.app.core.designsystem.LevelMood
import com.dodoripyo.app.core.designsystem.XpBar
import com.dodoripyo.app.core.designsystem.levelIconLines
import com.dodoripyo.app.core.designsystem.levelIconName
import com.dodoripyo.app.domain.progress.CharacterComment
import com.dodoripyo.app.domain.progress.HomeCharacter
import com.dodoripyo.app.domain.progress.rotatedByDay
import java.time.LocalDate

/** 홈 맨 위의 캐릭터. 악기는 골라 둘 수 있고 레벨과 음표는 늘 실제 값이다. 연습 전에는 졸고, 연습 중이거나 연습한 날에는 신나 한다. 누르면 다른 말을 한다. */
@Composable
internal fun CharacterCard(character: HomeCharacter, today: LocalDate, isPracticing: Boolean) {
    val progress = character.progress
    val lines = commentLines(character, today)
    // 날이 바뀌거나 상황이 달라지면 그때의 첫 말로 돌아간다.
    var tapCount by rememberSaveable(today.toEpochDay(), character.comment.toString()) { mutableIntStateOf(0) }
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .clickable(onClickLabel = stringResource(R.string.home_character_more)) { tapCount++ }
                .padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isAwake = isPracticing || character.hasPracticedToday
                LevelBadge(
                    level = progress.level,
                    modifier = Modifier.width(DodoSpacing.fabClearance),
                    mood = if (isAwake) LevelMood.HAPPY else LevelMood.SLEEPY,
                    icon = character.icon
                )
                Text(
                    text = lines[tapCount % lines.size],
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            RoundedCornerShape(DodoRadius.card)
                        )
                        .padding(DodoSpacing.medium)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Caption(stringResource(R.string.home_character_level, progress.level, levelIconName(character.icon)))
                Caption(stringResource(R.string.home_character_remaining, progress.level + 1, progress.remainingXp))
            }
            XpBar(progress.fraction)
        }
    }
}

/** 상황에 맞는 말, 악기별 말, 평소 말 순서. 묶음마다 날짜에 따라 첫 말이 달라진다. */
@Composable
private fun commentLines(character: HomeCharacter, today: LocalDate): List<String> {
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
        rotatedByDay(levelIconLines(character.icon), day) +
        rotatedByDay(lines(R.array.comment_daily), day)
}

@Composable
private fun lines(id: Int, vararg args: Any): List<String> = stringArrayResource(id).map { it.format(*args) }
