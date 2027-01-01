package com.dodoripyo.app.feature.session

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.BpmInputDialog
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.PlayStopIcon
import com.dodoripyo.app.core.designsystem.RollingNumber

/**
 * 박 칸, − BPM + 재생, 박자와 리듬 칸. 접으면 제목 줄에 BPM과 재생 버튼만 남는다.
 * [onOpenPanel]은 모든 설정이 있는 [MetronomePanel]로 늘린다.
 */
@Composable
internal fun MiniMetronome(
    state: MiniMetronomeState,
    isSongItem: Boolean,
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    onOpenPanel: () -> Unit,
    actions: SessionMetronomeActions,
    modifier: Modifier = Modifier
) {
    DodoCard(modifier = modifier.fillMaxWidth()) {
        MetronomeHeaderRow(
            title = stringResource(R.string.session_metronome),
            caption = metronomeCaption(state, isSongItem, isExpanded),
            isPlaying = state.isPlaying,
            onToggle = actions::onToggle
        ) {
            IconButton(onClick = onOpenPanel) {
                Icon(
                    painterResource(R.drawable.ic_tune),
                    stringResource(R.string.session_metronome_open_settings),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onExpandToggle) {
                Icon(
                    painterResource(R.drawable.ic_expand),
                    stringResource(
                        if (isExpanded) R.string.session_metronome_collapse else R.string.session_metronome_expand
                    ),
                    modifier = Modifier.rotate(if (isExpanded) 180f else 0f)
                )
            }
        }
        MetronomeBody(state, progress = 0f, isMiniExpanded = isExpanded, actions = actions)
    }
}

/** 제목과 상태, 재생 버튼. 오른쪽 [buttons]만 미니와 펼친 화면이 다르다. */
@Composable
internal fun MetronomeHeaderRow(
    title: String,
    caption: String,
    isPlaying: Boolean,
    onToggle: () -> Unit,
    buttons: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = DodoSpacing.card, end = DodoSpacing.tiny, top = DodoSpacing.card),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = DodoSpacing.small)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        val description = stringResource(
            if (isPlaying) R.string.session_metronome_stop else R.string.session_metronome_play
        )
        FilledIconButton(
            onClick = onToggle,
            modifier = Modifier.size(48.dp).semantics { contentDescription = description },
            shape = RoundedCornerShape(DodoRadius.button)
        ) { PlayStopIcon(isPlaying) }
        buttons()
    }
}

/** 어디에 저장되는 설정인지와, 미니에서 바꿀 수 없는 것 중 켜 둔 것. */
@Composable
internal fun metronomeCaption(state: MiniMetronomeState, isSongItem: Boolean, isExpanded: Boolean): String {
    val trainer = state.aids.trainer
    return listOfNotNull(
        when {
            !isExpanded -> stringResource(R.string.session_bpm, state.bpm)
            state.isPolyrhythm -> null
            isSongItem -> stringResource(R.string.session_metronome_song)
            else -> stringResource(R.string.session_metronome_item)
        },
        when {
            state.isPolyrhythm -> stringResource(
                R.string.session_metronome_poly,
                state.polyrhythm.upper.count,
                state.polyrhythm.lower.count
            )

            trainer.isOn && !state.sections.isActive -> stringResource(
                R.string.session_metronome_trainer,
                trainer.startBpm,
                trainer.targetBpm
            )

            else -> null
        },
        when {
            state.isCountIn -> stringResource(R.string.metronome_counting_in)
            state.aids.countInBars > 0 -> stringResource(R.string.session_metronome_count_in, state.aids.countInBars)
            else -> null
        }
    ).joinToString(" · ")
}

/** −5 −1 BPM +1 +5. BPM을 누르면 직접 입력한다. [progress]만큼 숫자가 커진다. */
@Composable
internal fun BpmStepper(bpm: Int, progress: Float, onBpmStep: (Int) -> Unit, onBpmSet: (Int) -> Unit) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    if (isEditing) {
        BpmInputDialog(
            bpm = bpm,
            onConfirm = {
                onBpmSet(it)
                isEditing = false
            },
            onDismiss = { isEditing = false }
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepButton(R.string.metronome_minus_5, R.string.session_bpm_down_5) { onBpmStep(-5) }
        StepButton(R.string.metronome_minus_1, R.string.session_bpm_down) { onBpmStep(-1) }
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = stringResource(R.string.metronome_bpm_input_title)) {
                    isEditing = true
                },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom
        ) {
            val style = MaterialTheme.typography.headlineMedium
            RollingNumber(
                value = bpm,
                style = style.copy(
                    fontSize = lerp(style.fontSize, 36.sp, progress),
                    lineHeight = lerp(style.lineHeight, 44.sp, progress)
                )
            )
            Text(
                text = stringResource(R.string.session_bpm_unit),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = DodoSpacing.tiny, bottom = DodoSpacing.tiny)
            )
        }
        StepButton(R.string.metronome_plus_1, R.string.session_bpm_up) { onBpmStep(1) }
        StepButton(R.string.metronome_plus_5, R.string.session_bpm_up_5) { onBpmStep(5) }
    }
}

@Composable
private fun StepButton(label: Int, description: Int, onClick: () -> Unit) {
    val name = stringResource(description)
    OutlinedIconButton(
        onClick = onClick,
        shape = RoundedCornerShape(DodoRadius.button),
        modifier = Modifier.size(40.dp).semantics { contentDescription = name }
    ) {
        Text(text = stringResource(label), style = MaterialTheme.typography.labelLarge)
    }
}
