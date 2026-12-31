package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R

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

/** 지금 BPM의 빠르기말. 누르면 빠르기말로 BPM을 맞추는 시트가 열린다. [onSelect]가 없으면 글자만 보여 준다. */
@Composable
internal fun TempoMarkingButton(text: String, selected: TempoMarking, onSelect: ((Int) -> Unit)?) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    if (isOpen && onSelect != null) TempoMarkingSheet(selected, onSelect) { isOpen = false }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(DodoRadius.button))
            .clickable(
                enabled = onSelect != null,
                onClickLabel = stringResource(R.string.tempo_sheet_title),
                role = Role.Button
            ) { isOpen = true }
            .heightIn(min = if (onSelect != null) DodoSpacing.xLarge else 0.dp)
            .padding(horizontal = DodoSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.tiny),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (onSelect != null) {
            Icon(
                painterResource(R.drawable.ic_expand),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
