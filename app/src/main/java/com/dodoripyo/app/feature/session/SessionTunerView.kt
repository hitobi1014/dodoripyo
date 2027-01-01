package com.dodoripyo.app.feature.session

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.dodoripyo.app.R
import com.dodoripyo.app.core.audio.Tuning
import com.dodoripyo.app.core.audio.noteName
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoMotion
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.MIC_PERMISSION
import com.dodoripyo.app.core.designsystem.MicPermission
import com.dodoripyo.app.core.designsystem.OffPitch
import com.dodoripyo.app.core.designsystem.PitchDisplay
import com.dodoripyo.app.core.designsystem.PitchReading
import com.dodoripyo.app.core.designsystem.PlayStopIcon
import com.dodoripyo.app.core.designsystem.TunerGauge
import com.dodoripyo.app.core.designsystem.concertText
import com.dodoripyo.app.core.designsystem.hasMicPermission
import com.dodoripyo.app.core.designsystem.labelRes
import com.dodoripyo.app.core.designsystem.noteNames
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.core.designsystem.openAppSettings
import com.dodoripyo.app.core.designsystem.pitchFade
import com.dodoripyo.app.core.designsystem.resolvedKey
import com.dodoripyo.app.core.designsystem.shouldExplainMicPermission
import com.dodoripyo.app.domain.model.ActiveSession
import com.dodoripyo.app.domain.model.InstrumentKey
import kotlin.math.roundToInt

private const val OPEN_MS = 380
private val StripHeight = 64.dp

/** 화면에서 튜너로 할 수 있는 일. */
internal data class SessionTunerActions(
    val onToggle: (Boolean) -> Unit = {},
    val onAllowMic: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onRetry: () -> Unit = {}
)

/** 튜너를 켠 채 연습이 가고 있고 화면이 보이는 동안 마이크를 연다. 처음 켤 때 권한을 묻는다. */
@Composable
internal fun rememberSessionTunerActions(
    tuner: SessionTuner,
    state: SessionTunerState,
    isPracticing: Boolean
): SessionTunerActions {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        tuner.onPermissionResult(it, context.shouldExplainMicPermission())
    }
    if (state.isOn && isPracticing) {
        LifecycleStartEffect(tuner) {
            tuner.onScreenStart(context.hasMicPermission(), context.shouldExplainMicPermission())
            onStopOrDispose { tuner.onScreenStop() }
        }
    }
    return SessionTunerActions(
        onToggle = { isOn ->
            tuner.onToggle(isOn)
            if (isOn && !context.hasMicPermission()) launcher.launch(MIC_PERMISSION)
        },
        onAllowMic = { launcher.launch(MIC_PERMISSION) },
        onOpenSettings = { context.openAppSettings() },
        onRetry = tuner::onRetry
    )
}

/**
 * 연습 영역과 그 아래의 튜너 띠. 띠를 누르면 튜너가 연습 영역을 덮으며 커진다.
 * 헤더와 하단 버튼은 남아 크게 보는 중에도 세트를 끝낼 수 있다.
 */
@Composable
internal fun TunerArea(
    uiState: SessionUiState,
    actions: SessionTunerActions,
    onMetronomeToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit
) {
    val session = uiState.session ?: return
    val isOn = uiState.tuner.isOn
    val key = uiState.instrument.resolvedKey()
    // 항목이 바뀌면 새 항목이 보이게 줄인다.
    var isOpen by rememberSaveable(uiState.currentEntry?.id, isOn) { mutableStateOf(false) }
    val stripPx = with(LocalDensity.current) { StripHeight.roundToPx() }

    Box(modifier = modifier) {
        // 덮인 항목은 화면 읽기에서도 뺀다.
        Column(modifier = if (isOpen) Modifier.clearAndSetSemantics {} else Modifier) {
            content(Modifier.weight(1f))
            AnimatedVisibility(
                visible = isOn,
                enter = expandVertically(DodoMotion.base()) + fadeIn(DodoMotion.base()),
                exit = shrinkVertically(DodoMotion.base()) + fadeOut(DodoMotion.base())
            ) {
                TunerStrip(uiState.tuner, key, actions, Modifier.padding(top = DodoSpacing.small)) { isOpen = true }
            }
        }
        AnimatedVisibility(
            visible = isOpen,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = expandVertically(
                tween(OPEN_MS, easing = FastOutSlowInEasing),
                expandFrom = Alignment.Bottom
            ) { stripPx } + fadeIn(DodoMotion.base()),
            exit = shrinkVertically(
                tween(OPEN_MS, easing = FastOutSlowInEasing),
                shrinkTowards = Alignment.Bottom
            ) { stripPx } + fadeOut(tween(OPEN_MS))
        ) {
            TunerPanel(uiState, session, key, actions, onMetronomeToggle, onClose = { isOpen = false })
        }
        // 메트로놈을 펼친 위에 튜너를 키웠으면 뒤로 가기는 튜너부터 줄인다.
        BackHandler(enabled = isOpen) { isOpen = false }
    }
}

/** 음 이름과 실음, 바늘, 센트를 한 줄에 담은 띠. 소리가 없어도 높이가 변하지 않는다. */
@Composable
internal fun TunerStrip(
    tuner: SessionTunerState,
    key: InstrumentKey,
    actions: SessionTunerActions,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit
) {
    val notice = micNotice(tuner, actions)
    val openLabel = stringResource(R.string.session_tuner_open)
    DodoCard(
        onClick = if (notice == null) onOpen else null,
        modifier = modifier.fillMaxWidth().then(
            if (notice == null) Modifier.semantics { contentDescription = openLabel } else Modifier
        )
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = StripHeight)
                .padding(start = DodoSpacing.card, end = if (notice == null) DodoSpacing.card else DodoSpacing.tiny),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (notice == null) StripReading(tuner.pitch, key) else StripNotice(notice)
        }
    }
}

@Composable
private fun RowScope.StripReading(pitch: PitchReading, key: InstrumentKey) {
    val note = pitch.note
    val colors = MaterialTheme.colorScheme
    val isInTune = pitch.tuning == Tuning.IN_TUNE
    Column(modifier = Modifier.width(72.dp).pitchFade(pitch)) {
        val name = note?.let { noteName(it.transposed(key.semitones), noteNames(pitch.naming)) }
            ?: stringResource(R.string.tuner_no_note)
        Text(
            // 이조 악기의 옥타브는 악기마다 달라 실음에만 적는다.
            text = numberText(if (note != null && key == InstrumentKey.C) name + note.octave else name),
            style = MaterialTheme.typography.titleLarge,
            color = if (note == null) colors.outline else colors.onSurface,
            maxLines = 1
        )
        if (key != InstrumentKey.C) {
            Text(
                text = concertText(note, pitch.naming),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
    TunerGauge(
        cents = note?.cents?.toFloat(),
        isInTune = isInTune,
        modifier = Modifier.weight(1f).pitchFade(pitch),
        isCompact = true
    )
    Column(
        modifier = Modifier.width(40.dp).pitchFade(pitch),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = numberText(
                note?.let { stringResource(R.string.session_tuner_cents, it.cents.roundToInt()) }
                    ?: stringResource(R.string.tuner_no_note)
            ),
            style = MaterialTheme.typography.titleMedium,
            color = when {
                note == null -> colors.outline
                isInTune -> colors.primary
                else -> OffPitch
            },
            maxLines = 1
        )
        Caption(stringResource(R.string.session_tuner_cents_unit))
    }
}

/** 마이크를 쓸 수 없을 때의 안내와 할 일. */
private data class MicNotice(val message: String, val button: String, val onClick: () -> Unit)

@Composable
private fun micNotice(tuner: SessionTunerState, actions: SessionTunerActions): MicNotice? = when (tuner.permission) {
    MicPermission.GRANTED -> if (tuner.micFailed) {
        MicNotice(
            stringResource(R.string.session_tuner_failed),
            stringResource(R.string.tuner_retry),
            actions.onRetry
        )
    } else {
        null
    }

    MicPermission.UNKNOWN, MicPermission.DENIED -> MicNotice(
        stringResource(R.string.session_tuner_mic_needed),
        stringResource(R.string.session_tuner_allow),
        actions.onAllowMic
    )

    MicPermission.BLOCKED -> MicNotice(
        stringResource(R.string.session_tuner_mic_blocked),
        stringResource(R.string.session_tuner_settings),
        actions.onOpenSettings
    )
}

@Composable
private fun RowScope.StripNotice(notice: MicNotice) {
    Text(text = notice.message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    TextButton(onClick = notice.onClick) { Text(notice.button) }
}

/** 크게 본 튜너. 튜너 탭과 같은 내용에, 연습을 이어 갈 제목과 메트로놈 버튼을 둔다. */
@Composable
internal fun TunerPanel(
    uiState: SessionUiState,
    session: ActiveSession,
    key: InstrumentKey,
    actions: SessionTunerActions,
    onMetronomeToggle: () -> Unit,
    onClose: () -> Unit
) {
    val entry = uiState.currentEntry ?: return
    DodoCard(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = DodoSpacing.card, end = DodoSpacing.tiny, top = DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = panelTitle(entry, session),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val name = uiState.instrument?.name.orEmpty()
                // 덮인 휴식과 세트 타이머의 남은 시간이 먼저다.
                Caption(
                    timerCaption(session, uiState.now)
                        ?: stringResource(R.string.session_tuner_instrument, name, stringResource(key.labelRes))
                )
            }
            IconButton(onClick = onClose) {
                Icon(painterResource(R.drawable.ic_shrink), stringResource(R.string.session_tuner_close))
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(DodoSpacing.card),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val notice = micNotice(uiState.tuner, actions)
            if (notice == null) {
                PitchDisplay(uiState.tuner.pitch, key, Modifier.fillMaxWidth())
            } else {
                Text(
                    text = notice.message,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                TextButton(onClick = notice.onClick) { Text(notice.button) }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        MetronomeRow(uiState.metronome, onMetronomeToggle)
    }
}

@Composable
private fun MetronomeRow(metronome: MiniMetronomeState, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DodoSpacing.card, vertical = DodoSpacing.small),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = stringResource(R.string.tab_metronome), style = MaterialTheme.typography.bodyMedium)
        Text(
            text = numberText(stringResource(R.string.session_bpm, metronome.bpm)),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        val description = stringResource(
            if (metronome.isPlaying) R.string.session_metronome_stop else R.string.session_metronome_play
        )
        FilledIconButton(
            onClick = onToggle,
            modifier = Modifier.size(48.dp).semantics { contentDescription = description },
            shape = RoundedCornerShape(DodoRadius.button)
        ) { PlayStopIcon(metronome.isPlaying) }
    }
}
