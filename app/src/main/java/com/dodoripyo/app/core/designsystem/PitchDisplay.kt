package com.dodoripyo.app.core.designsystem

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.audio.Note
import com.dodoripyo.app.core.audio.Tuning
import com.dodoripyo.app.core.audio.noteName
import com.dodoripyo.app.core.audio.tuningOf
import com.dodoripyo.app.domain.model.InstrumentKey
import com.dodoripyo.app.domain.model.NoteNaming
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** 튜너가 보여 줄 소리. */
data class PitchReading(
    /** 소리가 없으면 null. */
    val frequency: Double? = null,
    /** 실제로 나는 음(실음). */
    val note: Note? = null,
    val naming: NoteNaming = NoteNaming.LETTER,
    /** 음이 잠시 머물러 맞은 횟수. 늘어날 때 한 번 축하한다. */
    val inTuneCount: Int = 0,
    /** 소리가 끝나 마지막 음을 흐리게 남겨 둔 중. */
    val isFading: Boolean = false
) {
    val tuning: Tuning? get() = note?.let { tuningOf(it.cents) }
}

/** 상태 문구, [key] 악기로 부른 음 이름, 실음, Hz와 센트, 바늘 게이지. 소리가 없어도 높이가 변하지 않는다. */
@Composable
fun PitchDisplay(pitch: PitchReading, key: InstrumentKey, modifier: Modifier = Modifier) {
    val note = pitch.note
    val frequency = pitch.frequency
    val tuning = pitch.tuning
    val joy = rememberInTuneJoy(pitch.inTuneCount)
    Column(
        modifier = modifier.pitchFade(pitch),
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
        NoteText(note?.transposed(key.semitones), pitch.naming, showsOctave = key == InstrumentKey.C)
        if (key != InstrumentKey.C) ConcertNote(note, pitch.naming)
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

/** 소리가 끝난 뒤의 마지막 음은 흐리게 보인다. */
internal fun Modifier.pitchFade(pitch: PitchReading): Modifier = if (pitch.isFading) alpha(FADED_ALPHA) else this

private const val FADED_ALPHA = 0.4f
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

/** C부터 B까지의 음 이름. */
@Composable
fun noteNames(naming: NoteNaming): List<String> = stringArrayResource(
    if (naming == NoteNaming.SOLFEGE) R.array.note_names_solfege else R.array.note_names_letter
).toList()

/** "실음 Bb4". 소리가 없으면 "실음 –". */
@Composable
internal fun concertText(note: Note?, naming: NoteNaming): AnnotatedString {
    val name = note?.let { noteName(it, noteNames(naming)) + it.octave } ?: stringResource(R.string.tuner_no_note)
    return numberText(stringResource(R.string.tuner_concert, name))
}

/** 이조 악기를 부는 동안 참고할 실제 음. 악보의 옥타브는 악기마다 달라 옥타브는 여기에만 적는다. */
@Composable
private fun ConcertNote(note: Note?, naming: NoteNaming) {
    Text(
        text = concertText(note, naming),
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
