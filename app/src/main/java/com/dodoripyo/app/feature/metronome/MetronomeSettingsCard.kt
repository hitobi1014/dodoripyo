package com.dodoripyo.app.feature.metronome

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSpacing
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
        SettingRow(R.string.metronome_time_signature) {
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                BEAT_OPTIONS.forEach { beats ->
                    BeatChip(beats, selected = settings.beatsPerBar == beats) { onBeatsPerBarChange(beats) }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        MenuRow(R.string.metronome_subdivision, settings.subdivision, SUBDIVISION_LABELS, onSubdivisionChange)
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        SettingRow(R.string.metronome_accent_first, Modifier.clickable(onClick = onAccentFirstToggle)) {
            ValueText(if (settings.accentFirst) R.string.metronome_on else R.string.metronome_off)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        // 화면에 없는 소리(카우벨)가 저장돼 있으면 첫 항목으로 보여 준다.
        MenuRow(R.string.metronome_sound, settings.sound, SOUND_LABELS, onSoundChange)
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        SettingRow(R.string.metronome_volume) {
            val description = stringResource(R.string.metronome_volume)
            Slider(
                value = settings.volume,
                onValueChange = onVolumeChange,
                colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.weight(1f).padding(start = 48.dp).semantics { contentDescription = description }
            )
        }
    }
}

@Composable
private fun SettingRow(
    @StringRes labelRes: Int,
    modifier: Modifier = Modifier,
    value: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = DodoSpacing.card),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = stringResource(labelRes), style = MaterialTheme.typography.bodyMedium)
        value()
    }
}

@Composable
private fun <T> MenuRow(@StringRes labelRes: Int, selected: T, options: List<Pair<T, Int>>, onSelect: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        SettingRow(labelRes, Modifier.clickable { expanded = true }) {
            ValueText(options.firstOrNull { it.first == selected }?.second ?: options.first().second)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (option, optionLabel) ->
                DropdownMenuItem(
                    text = { Text(stringResource(optionLabel)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ValueText(@StringRes textRes: Int) {
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun BeatChip(beats: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        shape = CircleShape,
        color = if (selected) colors.onSurface else colors.surface,
        contentColor = if (selected) colors.surface else colors.onSurface,
        border = BorderStroke(1.dp, if (selected) colors.onSurface else colors.outline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.metronome_beats_over_four, beats), style = MaterialTheme.typography.labelLarge)
        }
    }
}
