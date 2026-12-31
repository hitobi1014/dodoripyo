package com.dodoripyo.app.feature.session

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.LevelBadge
import com.dodoripyo.app.core.designsystem.LevelMood
import com.dodoripyo.app.core.designsystem.NeonBadgeTurningOn
import com.dodoripyo.app.core.designsystem.XpBar
import com.dodoripyo.app.core.designsystem.achievementName
import com.dodoripyo.app.core.designsystem.levelIconName
import com.dodoripyo.app.core.designsystem.rememberNotificationAccess
import com.dodoripyo.app.core.designsystem.timeText
import com.dodoripyo.app.domain.model.LevelUp
import com.dodoripyo.app.domain.model.SessionSavedResult
import com.dodoripyo.app.domain.progress.AchievementType
import com.dodoripyo.app.domain.progress.LevelCalculator
import com.dodoripyo.app.domain.progress.LevelIcon
import java.time.LocalTime

private const val XP_ANIMATION_MS = 900
private const val POP_START_SCALE = 0.6f
private val OldBadgeWidth = 72.dp
private val NewBadgeWidth = 128.dp
private val NoteBadgeWidth = 64.dp

/** 저장한 뒤에 얻은 XP, 레벨 업, 새 업적을 보여 준다. */
@Composable
internal fun SavedContent(
    result: SessionSavedResult,
    onStandHome: (LevelIcon) -> Unit,
    onReminderOn: (LocalTime) -> Unit,
    onDone: () -> Unit
) {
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
            result.levelUp?.let { LevelUpCard(it, result.canOfferHome, onStandHome) }
            result.newAchievements.forEach {
                BadgeEarnedCard(it.type)
            }
            result.reminderOffer?.let { ReminderOfferCard(it, onReminderOn) }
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

/** 아이콘이 바뀌면 크게, 음표만 늘면 한 줄로 보여 준다. */
@Composable
private fun LevelUpCard(levelUp: LevelUp, canOfferHome: Boolean, onStandHome: (LevelIcon) -> Unit) {
    val level = levelUp.progress.level
    val isNewIcon = LevelCalculator.icon(level) != LevelCalculator.icon(levelUp.fromLevel)
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.card),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            if (isNewIcon) NewIcon(levelUp) else MoreNotes(levelUp)
            XpBar(levelUp.progress.fraction)
            if (canOfferHome) StandHomeButton { onStandHome(LevelCalculator.icon(level)) }
        }
    }
}

/** 골라 둔 악기는 그대로 두고, 새 악기로 바꿔 세울지 한 번만 권한다. */
@Composable
private fun StandHomeButton(onClick: () -> Unit) {
    var isDone by rememberSaveable { mutableStateOf(false) }
    DodoOutlinedButton(
        onClick = {
            isDone = true
            onClick()
        },
        modifier = Modifier.fillMaxWidth(),
        enabled = !isDone
    ) {
        Text(stringResource(if (isDone) R.string.saved_home_done else R.string.orchestra_home_set))
    }
}

@Composable
private fun NewIcon(levelUp: LevelUp) {
    val level = levelUp.progress.level
    Row(
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LevelBadge(levelUp.fromLevel, Modifier.width(OldBadgeWidth))
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        LevelBadge(level, Modifier.width(NewBadgeWidth).popIn(), LevelMood.HAPPY)
    }
    Text(
        text = stringResource(R.string.saved_new_icon, levelIconName(level)),
        style = MaterialTheme.typography.headlineSmall
    )
    Text(
        text = levelUpText(levelUp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun MoreNotes(levelUp: LevelUp) {
    val level = levelUp.progress.level
    val notes = LevelCalculator.noteCount(level)
    // 마지막 아이콘의 음표를 다 모은 뒤로는 레벨 숫자만 오른다.
    val hasMoreNotes = notes != LevelCalculator.noteCount(levelUp.fromLevel)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LevelBadge(level, Modifier.width(NoteBadgeWidth).popIn(), LevelMood.HAPPY)
        Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.tiny)) {
            Text(text = levelUpText(levelUp), style = MaterialTheme.typography.titleMedium)
            Text(
                text = if (hasMoreNotes) stringResource(R.string.saved_notes, notes) else levelIconName(level),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun levelUpText(levelUp: LevelUp): String = stringResource(
    R.string.saved_level_up,
    levelUp.fromLevel,
    levelUp.progress.level
)

/** 화면에 나올 때 한 번 통통 튀며 커진다. */
@Composable
private fun Modifier.popIn(): Modifier {
    var isShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { isShown = true }
    val scale by animateFloatAsState(
        targetValue = if (isShown) 1f else POP_START_SCALE,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "pop"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
private fun BadgeEarnedCard(type: AchievementType) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(DodoSpacing.card),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NeonBadgeTurningOn(type, Modifier.size(64.dp))
            Text(
                text = stringResource(R.string.saved_badge, achievementName(type)),
                style = MaterialTheme.typography.titleSmall
            )
        }
    }
}

/** 연습을 며칠 이어 간 날 한 번만 연습 알림을 권한다. */
@Composable
private fun ReminderOfferCard(time: LocalTime, onReminderOn: (LocalTime) -> Unit) {
    var isOn by rememberSaveable { mutableStateOf(false) }
    val access = rememberNotificationAccess()
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            Text(stringResource(R.string.saved_reminder_title), style = MaterialTheme.typography.titleSmall)
            Caption(
                when {
                    !isOn -> stringResource(R.string.saved_reminder_offer, timeText(time))
                    access.isEnabled -> stringResource(R.string.saved_reminder_done, timeText(time))
                    else -> stringResource(R.string.saved_reminder_blocked)
                }
            )
            DodoOutlinedButton(
                onClick = {
                    isOn = true
                    onReminderOn(time)
                    access.request()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isOn
            ) {
                Text(stringResource(if (isOn) R.string.saved_reminder_turned_on else R.string.saved_reminder_turn_on))
            }
        }
    }
}
