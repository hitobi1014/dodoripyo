package com.dodoripyo.app.feature.tuner

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.audio.Note
import com.dodoripyo.app.core.audio.noteName
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoMenuRow
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.OffPitch
import com.dodoripyo.app.core.designsystem.PretendardFontFamily
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.A4_HZ_RANGE
import com.dodoripyo.app.domain.model.InstrumentKey
import com.dodoripyo.app.domain.model.NoteNaming
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** 상태 문구, [key] 악기로 부른 음 이름, 실음, Hz와 센트, 바늘 게이지. 소리가 없어도 높이가 변하지 않는다. */
@Composable
internal fun ReadingCard(uiState: TunerUiState, key: InstrumentKey) {
    val note = uiState.note
    val frequency = uiState.frequency
    val tuning = uiState.tuning
    val joy = rememberInTuneJoy(uiState.inTuneCount)
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.card),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Text(
                text = stringResource(
                    when (tuning) {
                        Tuning.IN_TUNE -> R.string.tuner_in_tune
                        Tuning.LOW -> R.string.tuner_low
                        Tuning.HIGH -> R.string.tuner_high
                        null -> R.string.tuner_listening
                    }
                ),
                style = MaterialTheme.typography.titleSmall,
                color = when (tuning) {
                    Tuning.IN_TUNE -> MaterialTheme.colorScheme.primary
                    Tuning.LOW, Tuning.HIGH -> OffPitch
                    null -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.graphicsLayer {
                    // 커졌다가 제자리로 돌아온다.
                    val scale = 1f + STATUS_POP * sin(joy() * PI.toFloat())
                    scaleX = scale
                    scaleY = scale
                }
            )
            NoteText(note?.transposed(key.semitones), uiState.naming, showsOctave = key == InstrumentKey.C)
            if (key != InstrumentKey.C) ConcertNote(note, uiState.naming)
            Text(
                text = if (note != null && frequency != null) {
                    numberText(stringResource(R.string.tuner_frequency_cents, frequency, note.cents.roundToInt()))
                } else {
                    numberText(stringResource(R.string.tuner_no_frequency))
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TunerGauge(cents = note?.cents?.toFloat(), isInTune = tuning == Tuning.IN_TUNE, joy = joy)
        }
    }
}

private const val JOY_MS = 400
private const val STATUS_POP = 0.15f

/** 음이 맞아 [count]가 늘면 0에서 1까지 한 번 간다. 화면을 열 때는 움직이지 않는다. */
@Composable
private fun rememberInTuneJoy(count: Int): () -> Float {
    val joy = remember { Animatable(1f) }
    val seen = remember { intArrayOf(count) }
    LaunchedEffect(count) {
        if (count <= seen[0]) return@LaunchedEffect
        seen[0] = count
        joy.snapTo(0f)
        joy.animateTo(1f, tween(JOY_MS))
    }
    return { joy.value }
}

@Composable
private fun noteNames(naming: NoteNaming): List<String> = stringArrayResource(
    if (naming == NoteNaming.SOLFEGE) R.array.note_names_solfege else R.array.note_names_letter
).toList()

/** 이조 악기를 부는 동안 참고할 실제 음. 악보의 옥타브는 악기마다 달라 옥타브는 여기에만 적는다. */
@Composable
private fun ConcertNote(note: Note?, naming: NoteNaming) {
    val name = note?.let { noteName(it, noteNames(naming)) + it.octave } ?: stringResource(R.string.tuner_no_note)
    Text(
        text = numberText(stringResource(R.string.tuner_concert, name)),
        style = MaterialTheme.typography.titleMedium,
        color = if (note == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(DodoRadius.button))
            .padding(horizontal = DodoSpacing.medium, vertical = DodoSpacing.tiny)
    )
}

@Composable
private fun NoteText(note: Note?, naming: NoteNaming, showsOctave: Boolean) {
    val names = noteNames(naming)
    val large = MaterialTheme.typography.displayMedium
    // 숫자용 글꼴에는 한글이 없다.
    val style = if (naming == NoteNaming.SOLFEGE) large.copy(fontFamily = PretendardFontFamily) else large
    // 음이 바뀌면 앞 이름과 겹쳐 바뀐다. 센트만 달라질 때는 그대로다.
    AnimatedContent(
        targetState = note,
        transitionSpec = { fadeIn(tween(NOTE_MS)) togetherWith fadeOut(tween(NOTE_MS)) using null },
        contentAlignment = Alignment.Center,
        contentKey = { it?.copy(cents = 0.0) },
        label = "note"
    ) { shown -> NoteName(shown, names, style, showsOctave) }
}

private const val NOTE_MS = 100

@Composable
private fun NoteName(note: Note?, names: List<String>, style: TextStyle, showsOctave: Boolean) {
    Row {
        Text(
            text = note?.let { noteName(it, names) } ?: stringResource(R.string.tuner_no_note),
            style = style,
            color = if (note == null) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        if (note != null && showsOctave) {
            Text(
                text = numberText(note.octave.toString()),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = DodoSpacing.tiny, top = DodoSpacing.card)
            )
        }
    }
}

@Composable
internal fun MicNotice(message: Int, action: Int, onAction: () -> Unit) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Text(text = stringResource(message), style = MaterialTheme.typography.bodyMedium)
            DodoButton(onClick = onAction, modifier = Modifier.fillMaxWidth()) { Text(stringResource(action)) }
        }
    }
}

/** 기준음 A4 조절과 재생, 음 이름 표기. */
@Composable
internal fun TunerSettingsCard(uiState: TunerUiState, key: InstrumentKey, actions: TunerActions) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = DodoSpacing.card),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(R.string.tuner_reference), style = MaterialTheme.typography.bodyMedium)
                    if (key != InstrumentKey.C) {
                        val written = noteName(Note.A4.transposed(key.semitones), noteNames(uiState.naming))
                        Caption(stringResource(R.string.tuner_reference_written, written))
                    }
                }
                StepButton(R.string.tuner_minus, R.string.tuner_a4_down, uiState.a4Hz > A4_HZ_RANGE.first) {
                    actions.onA4Step(-1)
                }
                Text(
                    text = numberText(stringResource(R.string.tuner_a4, uiState.a4Hz)),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 80.dp)
                )
                StepButton(R.string.tuner_plus, R.string.tuner_a4_up, uiState.a4Hz < A4_HZ_RANGE.last) {
                    actions.onA4Step(1)
                }
            }
            DodoOutlinedButton(
                onClick = actions.onPlayReference,
                modifier = Modifier.fillMaxWidth().padding(horizontal = DodoSpacing.card)
            ) {
                Text(stringResource(R.string.tuner_play_reference))
            }
            HorizontalDivider(
                modifier = Modifier.padding(top = DodoSpacing.medium),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            DodoMenuRow(
                label = stringResource(R.string.tuner_naming),
                selected = uiState.naming,
                options = listOf(
                    NoteNaming.LETTER to stringResource(R.string.tuner_naming_letter),
                    NoteNaming.SOLFEGE to stringResource(R.string.tuner_naming_solfege)
                ),
                onSelect = actions.onNamingChange
            )
        }
    }
}

@Composable
private fun StepButton(label: Int, description: Int, enabled: Boolean, onClick: () -> Unit) {
    val name = stringResource(description)
    OutlinedIconButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(DodoRadius.button),
        modifier = Modifier.size(DodoSpacing.xLarge).semantics { contentDescription = name }
    ) {
        Text(text = stringResource(label), style = MaterialTheme.typography.titleMedium)
    }
}
