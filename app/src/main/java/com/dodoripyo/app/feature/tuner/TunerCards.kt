package com.dodoripyo.app.feature.tuner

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.dodoripyo.app.core.designsystem.PitchDisplay
import com.dodoripyo.app.core.designsystem.PitchReading
import com.dodoripyo.app.core.designsystem.noteNames
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.A4_HZ_RANGE
import com.dodoripyo.app.domain.model.InstrumentKey
import com.dodoripyo.app.domain.model.NoteNaming

/** 지금 들리는 음. 소리가 없어도 높이가 변하지 않는다. */
@Composable
internal fun ReadingCard(pitch: PitchReading, key: InstrumentKey) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        PitchDisplay(pitch, key, Modifier.fillMaxWidth().padding(DodoSpacing.card))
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
                        val written = noteName(Note.A4.transposed(key.semitones), noteNames(uiState.pitch.naming))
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
                selected = uiState.pitch.naming,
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
