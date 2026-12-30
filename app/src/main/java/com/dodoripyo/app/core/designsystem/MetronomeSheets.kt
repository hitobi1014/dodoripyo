package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Rhythm

private val COMMON_METERS = listOf(2 to 4, 3 to 4, 4 to 4, 6 to 8, 9 to 8, 12 to 8)

/**
 * "박자"와 "리듬 패턴" 두 칸. 누르면 고르는 창이 뜬다. [isCompact]는 연습 화면의 작은 칸.
 * [rhythm]이 없으면 리듬 칸을 그리지 않고, [onRhythmChange]가 없으면 보여 주기만 한다.
 */
@Composable
fun MeterAndRhythm(
    beatsPerBar: Int,
    beatUnit: Int,
    rhythm: Rhythm?,
    onMeterChange: (Int, Int) -> Unit,
    onRhythmChange: ((Rhythm) -> Unit)?,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    var isMeterOpen by rememberSaveable { mutableStateOf(false) }
    var isRhythmOpen by rememberSaveable { mutableStateOf(false) }
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        PickerCard(stringResource(R.string.metronome_time_signature), isCompact, { isMeterOpen = true }) {
            Text(
                text = numberText(stringResource(R.string.metronome_signature, beatsPerBar, beatUnit)),
                style = MaterialTheme.typography.titleLarge
            )
        }
        if (rhythm != null) {
            val openRhythm = { isRhythmOpen = true }.takeIf { onRhythmChange != null }
            PickerCard(stringResource(R.string.metronome_rhythm), isCompact, openRhythm) {
                RhythmGlyph(rhythm, beatUnit, height = 28.dp)
                Text(
                    text = rhythmName(rhythm, beatUnit),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(start = DodoSpacing.small)
                )
            }
        }
    }
    if (isMeterOpen) {
        TimeSignatureSheet(beatsPerBar, beatUnit, onMeterChange) { isMeterOpen = false }
    }
    if (isRhythmOpen && rhythm != null && onRhythmChange != null) {
        RhythmSheet(rhythm, beatUnit, onRhythmChange) { isRhythmOpen = false }
    }
}

@Composable
private fun RowScope.PickerCard(
    label: String,
    isCompact: Boolean,
    onClick: (() -> Unit)?,
    value: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        modifier = Modifier.weight(1f),
        shape = RoundedCornerShape(DodoRadius.card),
        color = colors.surface,
        contentColor = if (onClick != null) colors.onSurface else colors.onSurfaceVariant,
        // 고를 수 없으면 카드와 같은 옅은 테두리로 둔다.
        border = BorderStroke(1.dp, if (onClick != null) colors.outline else colors.outlineVariant)
    ) {
        Column(Modifier.padding(horizontal = DodoSpacing.medium, vertical = DodoSpacing.small)) {
            if (!isCompact) Caption(label)
            Row(Modifier.heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically) { value() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = DodoSpacing.screen, end = DodoSpacing.screen, bottom = DodoSpacing.large),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
private fun RhythmSheet(selected: Rhythm, beatUnit: Int, onSelect: (Rhythm) -> Unit, onDismiss: () -> Unit) {
    PickerSheet(stringResource(R.string.metronome_rhythm), onDismiss) {
        RhythmGrid(selected, beatUnit) {
            onSelect(it)
            onDismiss()
        }
    }
}

/** 리듬 10개를 세 칸씩 늘어놓고 고른다. 시트 안에서 쓴다. */
@Composable
fun RhythmGrid(selected: Rhythm, beatUnit: Int, onSelect: (Rhythm) -> Unit) {
    OptionGrid(Rhythm.entries, columns = 3) { rhythm, modifier ->
        Option(
            isSelected = rhythm == selected,
            onClick = { onSelect(rhythm) },
            modifier = modifier.height(80.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RhythmGlyph(rhythm, beatUnit, height = 36.dp)
                Text(rhythmName(rhythm, beatUnit), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun TimeSignatureSheet(beats: Int, unit: Int, onChange: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    PickerSheet(stringResource(R.string.metronome_time_signature), onDismiss) {
        Caption(stringResource(R.string.metronome_beats_per_bar))
        OptionGrid((1..MetronomeSettings.MAX_BEATS_PER_BAR).toList(), columns = 4) { count, modifier ->
            Option(count == beats, { onChange(count, unit) }, modifier.height(48.dp)) { Text(count.toString()) }
        }
        Caption(stringResource(R.string.metronome_beat_unit))
        OptionGrid(MetronomeSettings.BEAT_UNITS, columns = 4) { value, modifier ->
            Option(value == unit, { onChange(beats, value) }, modifier.height(48.dp)) { Text(value.toString()) }
        }
        Caption(stringResource(R.string.metronome_common_meters))
        OptionGrid(COMMON_METERS, columns = 3) { meter, modifier ->
            Option(
                isSelected = meter == beats to unit,
                onClick = {
                    onChange(meter.first, meter.second)
                    onDismiss()
                },
                modifier = modifier.height(48.dp)
            ) {
                Text(stringResource(R.string.metronome_signature, meter.first, meter.second))
            }
        }
    }
}

@Composable
internal fun <T> OptionGrid(items: List<T>, columns: Int, cell: @Composable (T, Modifier) -> Unit) {
    items.chunked(columns).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
            row.forEach { cell(it, Modifier.weight(1f)) }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Option(isSelected: Boolean, onClick: () -> Unit, modifier: Modifier, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = isSelected,
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(DodoRadius.button),
        color = if (isSelected) colors.primaryContainer else colors.surface,
        contentColor = if (isSelected) colors.primary else colors.onSurface,
        border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outline)
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
