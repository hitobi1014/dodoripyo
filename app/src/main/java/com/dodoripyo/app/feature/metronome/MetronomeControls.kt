package com.dodoripyo.app.feature.metronome

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.neonGlow
import com.dodoripyo.app.domain.model.MetronomeSettings
import kotlin.math.roundToInt

@Composable
internal fun MetronomeHeader(songTitle: String?, onLoadSong: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = DodoSpacing.small)) {
            Text(text = stringResource(R.string.tab_metronome), style = MaterialTheme.typography.headlineMedium)
            if (songTitle != null) {
                Text(
                    text = songTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        DodoOutlinedButton(onClick = onLoadSong) {
            Icon(painterResource(R.drawable.ic_music_note), contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(DodoSpacing.small))
            Text(stringResource(R.string.metronome_load_song))
        }
    }
}

@Composable
internal fun BeatIndicator(uiState: MetronomeUiState) {
    // 박이 많으면 칸이 좁아지므로 두 줄로 나눈다.
    val beats = (0 until uiState.settings.beatsPerBar).toList()
    val perRow = if (beats.size > 6) (beats.size + 1) / 2 else beats.size
    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        beats.chunked(perRow).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
            ) {
                row.forEach { beat -> BeatCell(uiState, beat, Modifier.weight(1f)) }
                // 둘째 줄의 빈 자리를 채워 칸 너비를 맞춘다.
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun BeatCell(uiState: MetronomeUiState, beat: Int, modifier: Modifier) {
    val active = uiState.currentBeat == beat
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.height(64.dp).then(if (active) Modifier.neonGlow(colors.primary) else Modifier),
        shape = RoundedCornerShape(DodoRadius.button),
        color = if (active) colors.primaryContainer else colors.surface,
        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) colors.primary else colors.outline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            val label = if (beat == 0 && uiState.settings.accentFirst) {
                stringResource(R.string.metronome_accent_beat)
            } else {
                (beat + 1).toString()
            }
            Text(text = label, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
internal fun BpmDisplay(uiState: MetronomeUiState, onBpmChange: (Int) -> Unit) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    if (isEditing) {
        BpmInputDialog(
            bpm = uiState.settings.bpm,
            onConfirm = {
                onBpmChange(it)
                isEditing = false
            },
            onDismiss = { isEditing = false }
        )
    }
    Text(
        text = uiState.settings.bpm.toString(),
        style = MaterialTheme.typography.displayLarge,
        modifier = Modifier.clickable(onClickLabel = stringResource(R.string.metronome_bpm_input_title)) {
            isEditing = true
        }
    )
    val isDotted = uiState.settings.clickBpm != uiState.settings.bpm
    Text(
        text = stringResource(
            if (isDotted) R.string.metronome_bpm_marking_dotted else R.string.metronome_bpm_marking,
            stringResource(uiState.tempoMarking.labelRes)
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun BpmControls(bpm: Int, onBpmChange: (Int) -> Unit, onBpmStep: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleButton(size = 44.dp, onClick = { onBpmStep(-5) }) { Text(stringResource(R.string.metronome_minus_5)) }
        CircleButton(size = 44.dp, onClick = { onBpmStep(-1) }) { Text(stringResource(R.string.metronome_minus_1)) }
        val description = stringResource(R.string.metronome_bpm_unit)
        Slider(
            value = bpm.toFloat(),
            onValueChange = { onBpmChange(it.roundToInt()) },
            valueRange = MetronomeSettings.MIN_BPM.toFloat()..MetronomeSettings.MAX_BPM.toFloat(),
            colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.weight(1f).semantics { contentDescription = description }
        )
        CircleButton(size = 44.dp, onClick = { onBpmStep(1) }) { Text(stringResource(R.string.metronome_plus_1)) }
        CircleButton(size = 44.dp, onClick = { onBpmStep(5) }) { Text(stringResource(R.string.metronome_plus_5)) }
    }
}

@Composable
internal fun TransportControls(
    isPlaying: Boolean,
    onTapTempo: () -> Unit,
    onTogglePlay: () -> Unit,
    onSaveToSong: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.large),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleButton(size = 72.dp, onClick = onTapTempo) { Text(stringResource(R.string.metronome_tap)) }
        PlayButton(
            iconRes = if (isPlaying) R.drawable.ic_stop else R.drawable.ic_tab_metronome,
            description = stringResource(if (isPlaying) R.string.metronome_stop else R.string.metronome_play),
            onClick = onTogglePlay
        )
        CircleButton(size = 72.dp, onClick = onSaveToSong) {
            Text(stringResource(R.string.metronome_save_to_song), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PlayButton(@DrawableRes iconRes: Int, description: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(96.dp).neonGlow(MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(DodoRadius.button),
        color = MaterialTheme.colorScheme.primary
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(iconRes), contentDescription = description, Modifier.size(40.dp))
        }
    }
}

@Composable
private fun CircleButton(size: Dp, onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(DodoRadius.button),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
