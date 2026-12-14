package com.dodoripyo.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoValueText
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.A4_HZ_RANGE

/** 제목과 카드 한 장으로 된 설정 묶음. */
@Composable
internal fun SettingsSection(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        DodoCard(modifier = Modifier.fillMaxWidth()) { Column(content = content) }
    }
}

@Composable
internal fun RowDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/** 아직 연결하지 않은 항목. */
@Composable
internal fun PendingRow(label: Int) {
    DodoSettingRow(stringResource(label)) { DodoValueText(stringResource(R.string.settings_pending)) }
}

@Composable
internal fun A4Row(a4Hz: Int, onStep: (Int) -> Unit) {
    DodoSettingRow(stringResource(R.string.tuner_reference), Modifier.padding(vertical = DodoSpacing.small)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            StepButton(R.string.tuner_minus, R.string.tuner_a4_down, a4Hz > A4_HZ_RANGE.first) { onStep(-1) }
            Text(
                text = numberText(stringResource(R.string.tuner_a4, a4Hz)),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 80.dp)
            )
            StepButton(R.string.tuner_plus, R.string.tuner_a4_up, a4Hz < A4_HZ_RANGE.last) { onStep(1) }
        }
    }
}

@Composable
internal fun VolumeRow(volume: Float, onChange: (Float) -> Unit) {
    DodoSettingRow(stringResource(R.string.metronome_volume)) {
        val description = stringResource(R.string.metronome_volume)
        Slider(
            value = volume,
            onValueChange = onChange,
            colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.padding(start = DodoSpacing.card).semantics { contentDescription = description }
        )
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
