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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.BpmInputDialog
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.neonGlow
import com.dodoripyo.app.domain.model.MetronomeSettings
import kotlin.math.roundToInt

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
        Text(
            text = uiState.bpm.toString(),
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

/** 지금 BPM의 빠르기말. 누르면 빠르기말로 BPM을 맞추는 시트가 열린다. [onSelect]가 없으면 글자만 보여 준다. */
@Composable
private fun TempoMarkingButton(text: String, selected: TempoMarking, onSelect: ((Int) -> Unit)?) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    if (isOpen && onSelect != null) TempoMarkingSheet(selected, onSelect) { isOpen = false }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(DodoRadius.button))
            .clickable(
                enabled = onSelect != null,
                onClickLabel = stringResource(R.string.tempo_sheet_title),
                role = Role.Button
            ) { isOpen = true }
            .heightIn(min = if (onSelect != null) DodoSpacing.xLarge else 0.dp)
            .padding(horizontal = DodoSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.tiny),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (onSelect != null) {
            Icon(
                painterResource(R.drawable.ic_expand),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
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
    /** 없으면 탭 버튼을 누를 수 없다. */
    onTapTempo: (() -> Unit)?,
    onTogglePlay: () -> Unit,
    /** 없으면 버튼 없이 재생 버튼만 가운데에 남긴다. */
    onSaveToSong: (() -> Unit)?
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.large),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircleButton(size = 72.dp, onClick = {
            onTapTempo?.invoke()
        }, enabled = onTapTempo != null) { Text(stringResource(R.string.metronome_tap)) }
        PlayButton(
            iconRes = if (isPlaying) R.drawable.ic_stop else R.drawable.ic_play,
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
private fun CircleButton(size: Dp, onClick: () -> Unit, enabled: Boolean = true, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(DodoRadius.button),
        color = colors.surface,
        contentColor = if (enabled) colors.onSurface else colors.outline,
        border = BorderStroke(1.dp, if (enabled) colors.outline else colors.outlineVariant)
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
