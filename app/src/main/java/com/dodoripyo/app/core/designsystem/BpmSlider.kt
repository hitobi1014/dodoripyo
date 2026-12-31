package com.dodoripyo.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.MetronomeSettings
import kotlin.math.roundToInt

@Composable
fun BpmSlider(bpm: Int, onBpmChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.metronome_bpm_unit)
    Slider(
        value = bpm.toFloat(),
        onValueChange = { onBpmChange(it.roundToInt()) },
        valueRange = MetronomeSettings.MIN_BPM.toFloat()..MetronomeSettings.MAX_BPM.toFloat(),
        colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = modifier.semantics { contentDescription = description }
    )
}
