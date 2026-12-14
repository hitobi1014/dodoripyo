package com.dodoripyo.app.feature.metronome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoMenuRow
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoValueText
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings

private val BEAT_OPTIONS = listOf(2, 3, 4, 6)

private val SUBDIVISION_LABELS = listOf(
    1 to R.string.metronome_subdivision_none,
    2 to R.string.metronome_subdivision_eighth,
    3 to R.string.metronome_subdivision_triplet,
    4 to R.string.metronome_subdivision_sixteenth
)

private val SOUND_LABELS = listOf(
    ClickSound.CLICK to R.string.metronome_sound_click,
    ClickSound.WOOD to R.string.metronome_sound_wood,
    ClickSound.ELECTRONIC to R.string.metronome_sound_beep
)

@Composable
internal fun MetronomeSettingsCard(
    settings: MetronomeSettings,
    onBeatsPerBarChange: (Int) -> Unit,
    onSubdivisionChange: (Int) -> Unit,
    onAccentFirstToggle: () -> Unit,
    onSoundChange: (ClickSound) -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        // 칩에 없는 박자(곡에서 불러온 6/8 등)는 이름 옆에 적는다.
        val isChip = settings.beatUnit == 4 && settings.beatsPerBar in BEAT_OPTIONS
        val timeSignature = stringResource(R.string.metronome_time_signature)
        val signature = stringResource(R.string.metronome_signature, settings.beatsPerBar, settings.beatUnit)
        DodoSettingRow(if (isChip) timeSignature else "$timeSignature $signature") {
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                BEAT_OPTIONS.forEach { beats ->
                    BeatChip(beats, selected = isChip && settings.beatsPerBar == beats) { onBeatsPerBarChange(beats) }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        DodoMenuRow(
            label = stringResource(R.string.metronome_subdivision),
            selected = settings.subdivision,
            options = SUBDIVISION_LABELS.map { it.first to stringResource(it.second) },
            onSelect = onSubdivisionChange
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        DodoSettingRow(
            label = stringResource(R.string.metronome_accent_first),
            modifier = Modifier.clickable(onClick = onAccentFirstToggle)
        ) {
            DodoValueText(stringResource(if (settings.accentFirst) R.string.metronome_on else R.string.metronome_off))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        // 화면에 없는 소리(카우벨)가 저장돼 있으면 첫 항목으로 보여 준다.
        DodoMenuRow(
            label = stringResource(R.string.metronome_sound),
            selected = settings.sound,
            options = SOUND_LABELS.map { it.first to stringResource(it.second) },
            onSelect = onSoundChange
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        DodoSettingRow(stringResource(R.string.metronome_volume)) {
            val description = stringResource(R.string.metronome_volume)
            Slider(
                value = settings.volume,
                onValueChange = onVolumeChange,
                colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.weight(1f).padding(start = DodoSpacing.xLarge).semantics {
                    contentDescription =
                        description
                }
            )
        }
    }
}

@Composable
private fun BeatChip(beats: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        shape = RoundedCornerShape(DodoRadius.chip),
        color = if (selected) colors.primaryContainer else colors.surface,
        contentColor = if (selected) colors.primary else colors.onSurface,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.metronome_beats_over_four, beats), style = MaterialTheme.typography.labelLarge)
        }
    }
}
