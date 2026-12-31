package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings

/** 소리와 음량 줄. 박자와 리듬은 위의 두 칸에서 고른다. 카드 안에 넣어 쓴다. */
@Composable
internal fun MetronomeSettingsRows(
    settings: MetronomeSettings,
    onSoundChange: (ClickSound) -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    SoundPickerRow(
        label = stringResource(R.string.metronome_sound),
        selected = settings.sound,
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
