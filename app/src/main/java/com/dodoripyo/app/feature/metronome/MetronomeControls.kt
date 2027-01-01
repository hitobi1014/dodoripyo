package com.dodoripyo.app.feature.metronome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.dodoripyo.app.core.designsystem.BpmInputDialog
import com.dodoripyo.app.core.designsystem.BpmSlider
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.PlayStopIcon
import com.dodoripyo.app.core.designsystem.RollingNumber
import com.dodoripyo.app.core.designsystem.TempoMarkingButton
import com.dodoripyo.app.core.designsystem.neonGlow
import com.dodoripyo.app.core.designsystem.pressScale
import com.dodoripyo.app.core.designsystem.rememberTapRing
import com.dodoripyo.app.core.designsystem.tapRing

@Composable
internal fun MetronomeHeader(
    songTitle: String?,
    /** 없으면 곡 이름과 불러오기 버튼을 감춘다. */
    onLoadSong: (() -> Unit)?
) {
    Row(
        // 버튼이 사라져도 아래 내용이 움직이지 않게 높이를 지킨다.
        modifier = Modifier.fillMaxWidth().heightIn(min = DodoSpacing.xLarge),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = DodoSpacing.small)) {
            Text(text = stringResource(R.string.tab_metronome), style = MaterialTheme.typography.headlineMedium)
            if (songTitle != null && onLoadSong != null) {
                Text(
                    text = songTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onLoadSong != null) {
            DodoOutlinedButton(onClick = onLoadSong) {
                Icon(painterResource(R.drawable.ic_music_note), contentDescription = null, Modifier.size(18.dp))
                Spacer(Modifier.width(DodoSpacing.small))
                Text(stringResource(R.string.metronome_load_song))
            }
        }
    }
}

@Composable
internal fun BpmDisplay(uiState: MetronomeUiState, isCompact: Boolean, onBpmChange: (Int) -> Unit) {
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
    // 누르는 영역을 48dp로 넓혀도 숫자와 멀어 보이지 않게 붙여 둔다.
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // 구간 재생 중에는 구간이 정한 속도를 보여 주기만 한다.
        val isLocked = uiState.sections.isActive
        RollingNumber(
            value = uiState.bpm,
            style = if (isCompact) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayLarge,
            modifier = Modifier.clickable(
                enabled = !isLocked,
                onClickLabel = stringResource(R.string.metronome_bpm_input_title)
            ) {
                isEditing = true
            }
        )
        val isDotted = uiState.settings.clickBpm != uiState.settings.bpm
        TempoMarkingButton(
            text = stringResource(
                if (isDotted) R.string.metronome_bpm_marking_dotted else R.string.metronome_bpm_marking,
                stringResource(uiState.tempoMarking.labelRes)
            ),
            selected = uiState.tempoMarking,
            onSelect = onBpmChange.takeUnless { isLocked }
        )
    }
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
        BpmSlider(bpm, onBpmChange, Modifier.weight(1f))
        CircleButton(size = 44.dp, onClick = { onBpmStep(1) }) { Text(stringResource(R.string.metronome_plus_1)) }
        CircleButton(size = 44.dp, onClick = { onBpmStep(5) }) { Text(stringResource(R.string.metronome_plus_5)) }
    }
}

@Composable
internal fun TransportControls(
    isPlaying: Boolean,
    /** 없으면 탭 버튼을 누를 수 없다. */
    onTapTempo: (() -> Unit)?,
    onTogglePlay: () -> Unit,
    /** 없으면 버튼 없이 재생 버튼만 가운데에 남긴다. */
    onSaveToSong: (() -> Unit)?
) {
    val ring = rememberTapRing()
    Row(
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.large),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleButton(
            size = 72.dp,
            onClick = {
                ring.play()
                onTapTempo?.invoke()
            },
            modifier = Modifier.tapRing(ring),
            enabled = onTapTempo != null
        ) { Text(stringResource(R.string.metronome_tap)) }
        PlayButton(
            isPlaying = isPlaying,
            description = stringResource(if (isPlaying) R.string.metronome_stop else R.string.metronome_play),
            onClick = onTogglePlay
        )
        if (onSaveToSong != null) {
            CircleButton(size = 72.dp, onClick = onSaveToSong) {
                Text(stringResource(R.string.metronome_save_to_song), textAlign = TextAlign.Center)
            }
        } else {
            Spacer(Modifier.size(72.dp))
        }
    }
}

@Composable
private fun PlayButton(isPlaying: Boolean, description: String, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .pressScale(source)
            .size(96.dp)
            .neonGlow(MaterialTheme.colorScheme.primary)
            .semantics { contentDescription = description },
        interactionSource = source,
        shape = RoundedCornerShape(DodoRadius.button),
        color = MaterialTheme.colorScheme.primary
    ) {
        Box(contentAlignment = Alignment.Center) {
            PlayStopIcon(isPlaying, 40.dp)
        }
    }
}

@Composable
private fun CircleButton(
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(size),
        shape = RoundedCornerShape(DodoRadius.button),
        color = colors.surface,
        contentColor = if (enabled) colors.onSurface else colors.outline,
        border = BorderStroke(1.dp, if (enabled) colors.outline else colors.outlineVariant)
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
