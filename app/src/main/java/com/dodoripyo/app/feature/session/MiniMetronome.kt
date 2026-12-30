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
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.BeatBoxes
import com.dodoripyo.app.core.designsystem.BpmInputDialog
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.MeterAndRhythm
import com.dodoripyo.app.core.designsystem.SectionPlayer
import com.dodoripyo.app.core.designsystem.SectionTurnOnButton
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.Rhythm

/** 박 칸, − BPM + 재생, 박자와 리듬 칸. 접으면 제목 줄에 BPM과 재생 버튼만 남는다. */
@Composable
internal fun MiniMetronome(
    state: MiniMetronomeState,
    isSongItem: Boolean,
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    onBpmStep: (Int) -> Unit,
    onBpmSet: (Int) -> Unit,
    onToggle: () -> Unit,
    onBeatTap: (Int) -> Unit,
    onMeterChange: (Int, Int) -> Unit,
    onRhythmChange: (Rhythm) -> Unit,
    onSectionsOnChange: (Boolean) -> Unit,
    onSectionSelect: (Int) -> Unit
) {
    val settings = state.settings
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = stringResource(R.string.session_metronome), style = MaterialTheme.typography.titleSmall)
                Text(
                    text = when {
                        !isExpanded -> stringResource(R.string.session_bpm, state.bpm)
                        isSongItem -> stringResource(R.string.session_metronome_song)
                        else -> stringResource(R.string.session_metronome_item)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                FilledIconButton(
                    onClick = onToggle,
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(DodoRadius.button)
                ) {
                    Icon(
                        painterResource(if (state.isPlaying) R.drawable.ic_stop else R.drawable.ic_play),
                        stringResource(
                            if (state.isPlaying) {
                                R.string.session_metronome_stop
                            } else {
                                R.string.session_metronome_play
                            }
                        )
                    )
                }
                IconButton(onClick = onExpandToggle) {
                    Icon(
                        painterResource(R.drawable.ic_expand),
                        stringResource(
                            if (isExpanded) {
                                R.string.session_metronome_collapse
                            } else {
                                R.string.session_metronome_expand
                            }
                        ),
                        modifier = Modifier.rotate(if (isExpanded) 180f else 0f)
                    )
                }
            }
            if (!isExpanded) return@Column
            BeatBoxes(
                accents = settings.resolvedAccents(),
                current = state.beat.takeIf { state.isPlaying },
                onTap = onBeatTap,
                height = 36.dp
            )
            val sections = state.sections
            if (sections.isActive) {
                SectionPlayer(
                    playback = sections,
                    beatUnit = settings.beatUnit,
                    onSelect = onSectionSelect,
                    onTurnOff = { onSectionsOnChange(false) }
                )
            } else {
                BpmStepper(settings.bpm, onBpmStep, onBpmSet)
                if (sections.sections.isNotEmpty()) {
                    SectionTurnOnButton(sections.sections.size, onClick = { onSectionsOnChange(true) })
                }
            }
            MeterAndRhythm(
                beatsPerBar = settings.beatsPerBar,
                beatUnit = settings.beatUnit,
                rhythm = state.rhythm,
                onMeterChange = onMeterChange,
                onRhythmChange = onRhythmChange.takeUnless { state.sections.isActive },
                isCompact = true
            )
        }
    }
}

/** −5 −1 BPM +1 +5. BPM을 누르면 직접 입력한다. */
@Composable
private fun BpmStepper(bpm: Int, onBpmStep: (Int) -> Unit, onBpmSet: (Int) -> Unit) {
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
            Text(text = numberText(bpm.toString()), style = MaterialTheme.typography.headlineMedium)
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
