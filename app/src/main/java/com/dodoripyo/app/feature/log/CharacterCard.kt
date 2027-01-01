package com.dodoripyo.app.feature.log

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalResources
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
import com.dodoripyo.app.core.designsystem.characterLines
import com.dodoripyo.app.core.designsystem.levelIconName
import com.dodoripyo.app.domain.progress.HomeCharacter
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.launch

/** 홈 맨 위의 캐릭터. 악기는 골라 둘 수 있고 레벨과 음표는 늘 실제 값이다. 연습 전에는 졸고, 연습 중이거나 연습한 날에는 신나 한다. 누르면 다른 말을 한다. */
@Composable
internal fun CharacterCard(character: HomeCharacter, today: LocalDate, isPracticing: Boolean) {
    val progress = character.progress
    val lines = characterLines(LocalResources.current, character, today)
    // 날이 바뀌거나 상황이 달라지면 그때의 첫 말로 돌아간다.
    var tapCount by rememberSaveable(today.toEpochDay(), character.comment.toString()) { mutableIntStateOf(0) }
    val hop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .clickable(onClickLabel = stringResource(R.string.home_character_more)) {
                    tapCount++
                    scope.launch {
                        hop.snapTo(0f)
                        hop.animateTo(1f, tween(HOP_MS))
                    }
                }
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
                    modifier = Modifier.width(DodoSpacing.fabClearance).hop { hop.value },
                    mood = if (isAwake) LevelMood.HAPPY else LevelMood.SLEEPY,
                    icon = character.icon
                )
                Text(
                    text = lines[tapCount % lines.size],
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .weight(1f)
                        .bubble { hop.value }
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

private const val HOP_MS = 300

/** 앞 3분의 1은 눌리고 나머지는 뛰어오른다. */
private const val SQUASH_UNTIL = 0.33f
private const val SQUASH = 0.12f
private const val HOP_HEIGHT = 0.16f
private const val BUBBLE_FROM = 0.88f

private fun Modifier.hop(progress: () -> Float): Modifier = graphicsLayer {
    val at = progress()
    transformOrigin = TransformOrigin(0.5f, 1f)
    if (at < SQUASH_UNTIL) {
        val squash = SQUASH * sin(at / SQUASH_UNTIL * PI.toFloat())
        scaleX = 1f + squash / 2
        scaleY = 1f - squash
    } else {
        translationY = -size.height * HOP_HEIGHT * sin((at - SQUASH_UNTIL) / (1f - SQUASH_UNTIL) * PI.toFloat())
    }
}

/** 캐릭터 쪽에서 말풍선이 새로 나온다. */
private fun Modifier.bubble(progress: () -> Float): Modifier = graphicsLayer {
    val shown = progress().coerceIn(0f, 1f)
    val scale = BUBBLE_FROM + (1f - BUBBLE_FROM) * shown
    transformOrigin = TransformOrigin(0f, 0.5f)
    scaleX = scale
    scaleY = scale
    alpha = 0.4f + 0.6f * shown
}
