package com.dodoripyo.app.feature.songs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoRadius
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoSwitch
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.PickerSheet
import com.dodoripyo.app.core.designsystem.REORDER_ROW_HEIGHT
import com.dodoripyo.app.core.designsystem.ReorderableColumn
import com.dodoripyo.app.core.designsystem.RhythmGlyph
import com.dodoripyo.app.core.designsystem.RhythmGrid
import com.dodoripyo.app.core.designsystem.rememberToggleHaptic
import com.dodoripyo.app.core.designsystem.rhythmName
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.TempoSection
import com.dodoripyo.app.domain.model.startBar

/** 구간별 템포 스위치와 구간 목록. 행을 누르면 고치는 시트가 열린다. */
@Composable
internal fun SongSectionsEditor(form: SongForm, onChange: (SongForm) -> Unit) {
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
        val onTap = rememberToggleHaptic(form.isSectionsOn)
        DodoCard(modifier = Modifier.fillMaxWidth()) {
            DodoSettingRow(
                label = stringResource(R.string.song_sections),
                modifier = Modifier.toggleable(form.isSectionsOn, role = Role.Switch) {
                    onTap()
                    onChange(form.withSectionsOn(it))
                }
            ) {
                DodoSwitch(checked = form.isSectionsOn, onCheckedChange = null)
            }
        }
        Caption(
            stringResource(if (form.isSectionsOn) R.string.song_sections_on_hint else R.string.song_sections_off_hint)
        )
        if (form.isSectionsOn) {
            val sections = form.sections.map { it.section }
            ReorderableColumn(
                items = form.sections,
                keyOf = { it.id },
                handleDescription = {
                    stringResource(R.string.section_reorder, form.sections.indexOf(it) + 1)
                },
                onReorder = { onChange(form.withSectionOrder(it)) }
            ) { item, modifier, handle ->
                val index = form.sections.indexOfFirst { it.id == item.id }
                SectionRow(
                    number = index + 1,
                    section = item.section,
                    firstBar = sections.startBar(index.coerceAtLeast(0)),
                    beatUnit = form.beatUnit,
                    onClick = { editingId = item.id },
                    modifier = modifier,
                    handle = handle
                )
            }
            DodoOutlinedButton(
                onClick = { onChange(form.withSectionAdded()) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.section_add))
            }
        }
    }
    val editing = form.sections.firstOrNull { it.id == editingId }
    if (editing != null && form.isSectionsOn) {
        SectionSheet(
            number = form.sections.indexOf(editing) + 1,
            section = editing.section,
            beatUnit = form.beatUnit,
            onConfirm = {
                onChange(form.withSection(editing.id, it))
                editingId = null
            },
            onDuplicate = {
                onChange(form.withSection(editing.id, it).withSectionDuplicated(editing.id))
                editingId = null
            },
            onRemove = {
                onChange(form.withSectionRemoved(editing.id))
                editingId = null
            },
            onDismiss = { editingId = null }
        )
    }
}

@Composable
private fun SectionRow(
    number: Int,
    section: TempoSection,
    firstBar: Int,
    beatUnit: Int,
    onClick: () -> Unit,
    modifier: Modifier,
    handle: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(REORDER_ROW_HEIGHT),
        shape = RoundedCornerShape(DodoRadius.card),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            handle()
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.section_row_title, number, section.bpm),
                    style = MaterialTheme.typography.titleSmall
                )
                val lastBar = firstBar + section.bars - 1
                val bars = if (section.bars == 1) {
                    stringResource(R.string.section_bar_single, firstBar)
                } else {
                    stringResource(R.string.section_bar_range, firstBar, lastBar)
                }
                Caption("$bars · ${rhythmName(section.rhythm, beatUnit)}")
            }
            RhythmGlyph(section.rhythm, beatUnit, Modifier.padding(end = DodoSpacing.card), height = 28.dp)
        }
    }
}

@Composable
private fun SectionSheet(
    number: Int,
    section: TempoSection,
    beatUnit: Int,
    onConfirm: (TempoSection) -> Unit,
    onDuplicate: (TempoSection) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    var bars by rememberSaveable { mutableStateOf(section.bars.toString()) }
    var bpm by rememberSaveable { mutableStateOf(section.bpm.toString()) }
    var rhythm by rememberSaveable { mutableStateOf(section.rhythm) }
    val bpmRange = MetronomeSettings.MIN_BPM..MetronomeSettings.MAX_BPM
    val validBars = bars.toIntOrNull()?.takeIf { it in TempoSection.BARS_RANGE }
    val validBpm = bpm.toIntOrNull()?.takeIf { it in bpmRange }
    val edited = if (validBars != null && validBpm != null) TempoSection(validBars, validBpm, rhythm) else null
    PickerSheet(stringResource(R.string.section_name, number), onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
            NumberField(R.string.section_field_bars, bars, TempoSection.BARS_RANGE, validBars == null) { bars = it }
            NumberField(R.string.metronome_bpm_unit, bpm, bpmRange, validBpm == null) { bpm = it }
        }
        Caption(stringResource(R.string.metronome_rhythm))
        RhythmGrid(rhythm, beatUnit) { rhythm = it }
        Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
            DodoOutlinedButton(onClick = onRemove, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.section_remove))
            }
            DodoOutlinedButton(
                onClick = { edited?.let(onDuplicate) },
                modifier = Modifier.weight(1f),
                enabled = edited != null
            ) {
                Text(stringResource(R.string.section_duplicate))
            }
        }
        DodoButton(
            onClick = { edited?.let(onConfirm) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            enabled = edited != null
        ) {
            Text(stringResource(R.string.confirm))
        }
    }
}

@Composable
private fun RowScope.NumberField(
    label: Int,
    value: String,
    range: IntRange,
    isError: Boolean,
    onChange: (String) -> Unit
) {
    DodoTextField(
        value = value,
        onValueChange = { new -> if (new.length <= 3 && new.all { it.isDigit() }) onChange(new) },
        label = stringResource(label),
        error = stringResource(R.string.song_error_bpm, range.first, range.last).takeIf { isError },
        keyboardType = KeyboardType.Number,
        modifier = Modifier.weight(1f)
    )
}
