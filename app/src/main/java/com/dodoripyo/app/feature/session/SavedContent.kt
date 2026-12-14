package com.dodoripyo.app.feature.session

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.XpBar
import com.dodoripyo.app.core.designsystem.achievementName
import com.dodoripyo.app.core.designsystem.titleText
import com.dodoripyo.app.domain.model.LevelUp
import com.dodoripyo.app.domain.model.SessionSavedResult
import com.dodoripyo.app.domain.progress.LevelCalculator

private const val XP_ANIMATION_MS = 900

/** 저장한 뒤에 얻은 XP, 레벨 업, 새 업적을 보여 준다. */
@Composable
internal fun SavedContent(result: SessionSavedResult, onDone: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(DodoSpacing.screen)) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Text(
                text = stringResource(R.string.saved_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = DodoSpacing.large)
            )
            GainedXp(result.gainedXp)
            result.levelUps.forEach { LevelUpCard(it) }
            result.newAchievements.forEach {
                BadgeEarnedCard(achievementName(it.type))
            }
        }
        DodoButton(onClick = onDone, modifier = Modifier.fillMaxWidth().height(DodoSpacing.xLarge)) {
            Text(stringResource(R.string.saved_done))
        }
    }
}

// 0에서 얻은 값까지 올라간다. 낭독기와 테스트에는 끝 값만 알린다.
@Composable
private fun GainedXp(xp: Int) {
    var target by rememberSaveable { mutableStateOf(0) }
    LaunchedEffect(xp) { target = xp }
    val shown by animateIntAsState(target, tween(XP_ANIMATION_MS), label = "xp")
    val description = stringResource(R.string.saved_xp, xp)
    Text(
        text = stringResource(R.string.saved_xp, shown),
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.clearAndSetSemantics { contentDescription = description }
    )
}

@Composable
private fun LevelUpCard(levelUp: LevelUp) {
    val level = levelUp.progress.level
    val name = levelUp.instrumentName ?: stringResource(R.string.saved_total)
    val isNewTitle = LevelCalculator.title(level) != LevelCalculator.title(levelUp.fromLevel)
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            Text(
                text = stringResource(R.string.saved_level_up, name, levelUp.fromLevel, level),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(
                    if (isNewTitle) R.string.saved_new_title else R.string.saved_current_title,
                    titleText(level)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            XpBar(levelUp.progress.fraction)
        }
    }
}

@Composable
private fun BadgeEarnedCard(name: String) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(DodoSpacing.card),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painterResource(R.drawable.ic_star),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(text = stringResource(R.string.saved_badge, name), style = MaterialTheme.typography.titleSmall)
        }
    }
}
