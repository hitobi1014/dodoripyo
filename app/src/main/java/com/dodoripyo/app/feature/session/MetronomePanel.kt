package com.dodoripyo.app.feature.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.BeatBoxes
import com.dodoripyo.app.core.designsystem.BpmSlider
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.CountInRow
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSegments
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.MeterAndRhythm
import com.dodoripyo.app.core.designsystem.MetronomeSettingsRows
import com.dodoripyo.app.core.designsystem.PolyrhythmBoxes
import com.dodoripyo.app.core.designsystem.PolyrhythmLinesRows
import com.dodoripyo.app.core.designsystem.PracticeAidsRows
import com.dodoripyo.app.core.designsystem.RatioChips
import com.dodoripyo.app.core.designsystem.SectionPlayer
import com.dodoripyo.app.core.designsystem.SectionTurnOnButton
import com.dodoripyo.app.core.designsystem.TempoMarking
import com.dodoripyo.app.core.designsystem.TempoMarkingButton
import com.dodoripyo.app.core.designsystem.chapterText
import com.dodoripyo.app.core.designsystem.labelRes
import com.dodoripyo.app.core.designsystem.rememberTapRing
import com.dodoripyo.app.core.designsystem.tapRing
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.SessionEntry
import com.dodoripyo.app.domain.model.SessionPhase
import kotlin.math.roundToInt

/**
 * 미니 메트로놈이 늘어난 모습. 메트로놈 탭의 설정을 모두 담는다.
 * [progress]가 0이면 미니와 똑같이 그려, 늘어나는 동안 박 칸과 BPM이 이어서 움직인다.
 */
@Composable
internal fun MetronomePanel(
    state: MiniMetronomeState,
    entry: SessionEntry,
    session: ActiveSession,
    now: Long,
    isMiniExpanded: Boolean,
    isOpen: Boolean,
    progress: Float,
    onClose: () -> Unit,
    actions: SessionMetronomeActions,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()
    // 줄일 때는 미니에 있는 맨 위쪽이 보여야 한다.
    LaunchedEffect(isOpen) { if (!isOpen) scroll.animateScrollTo(0) }
    DodoCard(modifier = modifier) {
        MetronomeHeaderRow(
            title = panelTitle(entry, session),
            caption = timerCaption(session, now) ?: metronomeCaption(state, entry.isSongCategory, isExpanded = true),
            isPlaying = state.isPlaying,
            onToggle = actions::onToggle
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    painterResource(R.drawable.ic_shrink),
                    stringResource(R.string.session_metronome_close_settings)
                )
            }
        }
        // 설정을 내려 봐도 재생 버튼은 위에 남는다. 내린 줄이 버튼에 닿지 않게 조금 띄운다.
        Column(modifier = Modifier.weight(1f).padding(top = DodoSpacing.tiny * progress).verticalScroll(scroll)) {
            MetronomeBody(state, progress, isMiniExpanded, actions)
        }
    }
}

@Composable
internal fun panelTitle(entry: SessionEntry, session: ActiveSession): String {
    if (entry.sets.isEmpty()) return entry.name
    val current = session.setToComplete?.let { set -> entry.sets.firstOrNull { it.id == set.id } }
    val group = entry.sets.filter { it.chapterId == (current ?: entry.sets.last()).chapterId }
    val name = group.first().chapter?.let { "${chapterText(it)} · ${entry.name}" } ?: entry.name
    val number = if (current == null) group.size else entry.setNumber(current.id)
    return stringResource(R.string.session_metronome_panel_title, name, number, group.size)
}

/** 덮인 휴식 배너와 세트 타이머 대신 남은 시간을 알려 준다. */
@Composable
internal fun timerCaption(session: ActiveSession, now: Long): String? {
    val clock = session.clock
    return when {
        clock.phase(now) == SessionPhase.RESTING -> stringResource(
            R.string.session_metronome_rest,
            formatTime(remainingSeconds(clock.restRemainingMs(now)))
        )

        clock.setTimerSetId != null -> stringResource(
            R.string.session_timer_left,
            formatTime(remainingSeconds(clock.setTimerRemainingMs(now)))
        )

        else -> null
    }
}

/** 제목 줄 아래. 미니에 없는 줄은 [progress]만큼 나타난다. */
@Composable
internal fun ColumnScope.MetronomeBody(
    state: MiniMetronomeState,
    progress: Float,
    isMiniExpanded: Boolean,
    actions: SessionMetronomeActions
) {
    val sections = state.sections
    val isSectionsActive = sections.isActive && !state.isPolyrhythm
    // 접어 둔 미니에서 늘어날 때는 기본 줄도 함께 나타난다.
    val mini = if (isMiniExpanded) 1f else progress
    PanelRow(progress) {
        DodoSegments(
            options = listOf(
                false to stringResource(R.string.metronome_mode_basic),
                true to stringResource(R.string.metronome_mode_poly)
            ),
            selected = state.isPolyrhythm,
            onSelect = actions::onModeChange
        )
    }
    PanelRow(mini) {
        if (state.isPolyrhythm) {
            PolyrhythmBoxes(
                state.polyrhythm,
                state.upperBeat.takeIf { state.isPlaying },
                state.beat.takeIf { state.isPlaying }
            )
        } else {
            BeatBoxes(
                accents = state.settings.resolvedAccents(),
                current = state.beat.takeIf { state.isPlaying },
                onTap = actions::onBeatTap,
                height = 36.dp,
                beatCount = state.beatCount,
                beatMs = state.settings.beatMsFor(state.bpm)
            )
        }
    }
    PanelRow(mini) {
        if (isSectionsActive) {
            SectionPlayer(
                playback = sections,
                beatUnit = state.settings.beatUnit,
                onSelect = actions::onSectionSelect,
                onTurnOff = { actions.onSectionsOnChange(false) },
                isCountIn = state.isCountIn,
                onLoopChange = if (progress > 0f) actions::onSectionLoopChange else null
            )
        } else {
            BpmStepper(state.bpm, progress, actions::onBpmStep, actions::onBpmSet)
        }
    }
    if (!isSectionsActive) PanelRow(progress) { TempoRow(state, actions) }
    if (!isSectionsActive && !state.isPolyrhythm && sections.sections.isNotEmpty()) {
        PanelRow(mini) {
            SectionTurnOnButton(sections.sections.size, onClick = { actions.onSectionsOnChange(true) })
        }
    }
    PanelRow(mini) {
        if (state.isPolyrhythm) {
            RatioChips(state.polyrhythm, actions::onRatioSelect)
        } else {
            MeterAndRhythm(
                beatsPerBar = state.settings.beatsPerBar,
                beatUnit = state.settings.beatUnit,
                rhythm = state.rhythm,
                onMeterChange = actions::onMeterChange,
                onRhythmChange = if (isSectionsActive) null else actions::onRhythmChange,
                isCompact = true
            )
        }
    }
    PanelRow(progress, isPadded = false) { DetailRows(state, isSectionsActive, actions) }
    Spacer(Modifier.height(DodoSpacing.card))
}

/** 빠르기말, BPM 슬라이더, 탭 템포. 폴리리듬에서는 빠르기말 자리에 윗줄의 빠르기를 적는다. */
@Composable
private fun TempoRow(state: MiniMetronomeState, actions: SessionMetronomeActions) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (state.isPolyrhythm) {
            Caption(stringResource(R.string.session_metronome_upper_bpm, state.polyrhythm.upperBpm))
        } else {
            val marking = TempoMarking.of(state.bpm)
            TempoMarkingButton(stringResource(marking.labelRes), marking, actions::onBpmSet)
        }
        BpmSlider(state.bpm, actions::onBpmSet, Modifier.weight(1f))
        val ring = rememberTapRing()
        DodoOutlinedButton(
            onClick = {
                ring.play()
                actions.onTapTempo()
            },
            modifier = Modifier.tapRing(ring)
        ) { Text(stringResource(R.string.metronome_tap)) }
    }
}

/** 소리, 음량, 예비 박처럼 가끔 바꾸는 설정. */
@Composable
private fun DetailRows(state: MiniMetronomeState, isSectionsActive: Boolean, actions: SessionMetronomeActions) {
    val divider = MaterialTheme.colorScheme.surfaceVariant
    HorizontalDivider(color = divider)
    if (state.isPolyrhythm) {
        PolyrhythmLinesRows(
            polyrhythm = state.polyrhythm,
            onUpperChange = actions::onUpperLineChange,
            onLowerChange = actions::onLowerLineChange,
            onUpperSoundChange = actions::onUpperSoundChange,
            onLowerSoundChange = actions::onLowerSoundChange
        )
        HorizontalDivider(color = divider)
        CountInRow(state.aids.countInBars, actions::onCountInChange)
        return
    }
    MetronomeSettingsRows(state.settings, actions::onSoundChange, actions::onVolumeChange)
    HorizontalDivider(color = divider)
    PracticeAidsRows(
        aids = state.aids,
        isTrainerPaused = isSectionsActive,
        onCountInChange = actions::onCountInChange,
        onTrainerChange = actions::onTrainerChange
    )
    if (state.canSaveToSong) {
        DodoOutlinedButton(
            onClick = actions::onSaveToSong,
            modifier = Modifier.fillMaxWidth().padding(horizontal = DodoSpacing.card, vertical = DodoSpacing.small)
        ) {
            Text(stringResource(R.string.session_metronome_save_to_song))
        }
    }
}

/** [fraction]만큼 높이를 차지하며 나타나는 줄. 0이면 만들지 않는다. */
@Composable
private fun PanelRow(fraction: Float, isPadded: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    if (fraction <= 0f) return
    Box(modifier = Modifier.reveal(fraction)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = DodoSpacing.medium)
                .padding(horizontal = if (isPadded) DodoSpacing.card else 0.dp),
            content = content
        )
    }
}

private fun Modifier.reveal(fraction: Float): Modifier = if (fraction >= 1f) {
    this
} else {
    graphicsLayer { alpha = fraction }.clipToBounds().layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, (placeable.height * fraction).roundToInt()) { placeable.place(0, 0) }
    }
}
