package com.dodoripyo.app.feature.metronome

import androidx.compose.foundation.layout.fillMaxWidth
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
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoMenuRow
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.SOUND_LABELS
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings

/** 소리와 음량. 박자와 리듬은 위의 두 칸에서 고른다. */
@Composable
internal fun MetronomeSettingsCard(
    settings: MetronomeSettings,
    onSoundChange: (ClickSound) -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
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
