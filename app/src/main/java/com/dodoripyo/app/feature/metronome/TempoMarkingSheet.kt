package com.dodoripyo.app.feature.metronome

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.PickerSheet
import com.dodoripyo.app.core.designsystem.numberText

/** 빠르기말을 고르면 대표 BPM을 [onSelect]로 알리고 닫는다. */
@Composable
internal fun TempoMarkingSheet(selected: TempoMarking, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    PickerSheet(stringResource(R.string.tempo_sheet_title), onDismiss) {
        Caption(stringResource(R.string.tempo_sheet_hint))
        TempoMarking.entries.forEach { marking ->
            TempoMarkingRow(marking, isSelected = marking == selected) {
                onSelect(marking.typicalBpm)
                onDismiss()
            }
        }
    }
}

@Composable
private fun TempoMarkingRow(marking: TempoMarking, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = isSelected,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DodoRadius.button),
        color = if (isSelected) colors.primaryContainer else colors.surface,
        border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outlineVariant)
    ) {
        Row(
            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = DodoSpacing.card),
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(marking.labelRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSelected) colors.primary else colors.onSurface
                )
                // 악보에는 원어로 적혀 있다.
                Caption(stringResource(marking.originalRes))
            }
            Caption(stringResource(R.string.metronome_bpm_input_range, marking.minBpm, marking.maxBpm))
            Text(
                text = numberText(stringResource(R.string.metronome_bpm_value, marking.typicalBpm)),
                style = MaterialTheme.typography.titleSmall,
                color = if (isSelected) colors.primary else colors.onSurface
            )
        }
    }
}
