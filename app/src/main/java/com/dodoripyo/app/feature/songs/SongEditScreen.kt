package com.dodoripyo.app.feature.songs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoMenuRow
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.domain.model.BpmBasis
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings
import kotlinx.coroutines.Dispatchers

@Composable
fun SongEditScreen(onClose: () -> Unit, viewModel: SongEditViewModel = hiltViewModel()) {
    // 입력값이 한 프레임 늦게 돌아오면 한글 조합이 깨지므로 즉시 수집한다.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(context = Dispatchers.Main.immediate)
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SongEditEffect.Close -> onClose()
            }
        }
    }
    if (uiState.isLoading) return

    val form = uiState.form
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(if (uiState.isNew) R.string.songs_add else R.string.song_edit_title),
                style = MaterialTheme.typography.headlineMedium
            )
            TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) }
        }
        FormTextField(
            value = form.title,
            onValueChange = { viewModel.onFormChange(form.copy(title = it)) },
            label = stringResource(R.string.song_field_title),
            error = stringResource(R.string.song_error_title).takeIf { uiState.showErrors && !form.isTitleValid }
        )
        FormTextField(
            value = form.composer,
            onValueChange = { viewModel.onFormChange(form.copy(composer = it)) },
            label = stringResource(R.string.song_field_composer)
        )
        val bpmError = stringResource(
            R.string.song_error_bpm,
            MetronomeSettings.MIN_BPM,
            MetronomeSettings.MAX_BPM
        )
        Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
            FormTextField(
                value = form.bpm,
                onValueChange = { viewModel.onFormChange(form.copy(bpm = it)) },
                label = stringResource(R.string.song_field_bpm),
                error = bpmError.takeIf { uiState.showErrors && !form.isBpmValid },
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
            FormTextField(
                value = form.targetBpm,
                onValueChange = { viewModel.onFormChange(form.copy(targetBpm = it)) },
                label = stringResource(R.string.song_field_target_bpm),
                error = bpmError.takeIf { uiState.showErrors && !form.isTargetBpmValid },
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
        }
        SongMetronomeCard(form, viewModel::onFormChange)
        DodoCard(modifier = Modifier.fillMaxWidth()) {
            val none = stringResource(R.string.song_instrument_none)
            DodoMenuRow(
                label = stringResource(R.string.song_field_instrument),
                selected = form.instrumentId,
                options = listOf<Pair<String?, String>>(null to none) +
                    uiState.instruments.map { it.id to it.name },
                onSelect = { viewModel.onFormChange(form.copy(instrumentId = it)) }
            )
        }
        FormTextField(
            value = form.memo,
            onValueChange = { viewModel.onFormChange(form.copy(memo = it)) },
            label = stringResource(R.string.song_field_memo),
            singleLine = false
        )
        Button(onClick = viewModel::onSave, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(stringResource(R.string.save))
        }
        if (!uiState.isNew) {
            OutlinedButton(
                onClick = if (uiState.isArchived) viewModel::onUnarchive else viewModel::onArchive,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(stringResource(if (uiState.isArchived) R.string.song_unarchive else R.string.song_archive))
            }
        }
    }
}

@Composable
private fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    error: String? = null,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier
    )
}

@Composable
private fun SongMetronomeCard(form: SongForm, onChange: (SongForm) -> Unit) {
    val divider = MaterialTheme.colorScheme.surfaceVariant
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        DodoMenuRow(
            label = stringResource(R.string.song_field_beats),
            selected = form.beatsPerBar,
            options = (1..MetronomeSettings.MAX_BEATS_PER_BAR).map { it to it.toString() },
            onSelect = { onChange(form.copy(beatsPerBar = it)) }
        )
        HorizontalDivider(color = divider)
        DodoSettingRow(stringResource(R.string.song_field_beat_unit)) {
            Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
                listOf(2, 4, 8).forEach { unit ->
                    FilterChip(
                        selected = form.beatUnit == unit,
                        onClick = { onChange(form.copy(beatUnit = unit)) },
                        label = { Text(stringResource(R.string.song_beat_unit, unit)) }
                    )
                }
            }
        }
        if (form.beatUnit == 8) {
            HorizontalDivider(color = divider)
            DodoMenuRow(
                label = stringResource(R.string.song_field_bpm_basis),
                selected = form.bpmBasis,
                options = listOf(
                    BpmBasis.BEAT to stringResource(R.string.song_bpm_basis_beat),
                    BpmBasis.DOTTED to stringResource(R.string.song_bpm_basis_dotted)
                ),
                onSelect = { onChange(form.copy(bpmBasis = it)) }
            )
        }
        HorizontalDivider(color = divider)
        DodoMenuRow(
            label = stringResource(R.string.metronome_subdivision),
            selected = form.subdivision,
            options = listOf(
                1 to stringResource(R.string.metronome_subdivision_none),
                2 to stringResource(R.string.metronome_subdivision_eighth),
                3 to stringResource(R.string.metronome_subdivision_triplet),
                4 to stringResource(R.string.metronome_subdivision_sixteenth)
            ),
            onSelect = { onChange(form.copy(subdivision = it)) }
        )
        HorizontalDivider(color = divider)
        DodoSettingRow(
            label = stringResource(R.string.metronome_accent_first),
            modifier = Modifier.clickable { onChange(form.copy(accentFirst = !form.accentFirst)) }
        ) {
            Switch(checked = form.accentFirst, onCheckedChange = { onChange(form.copy(accentFirst = it)) })
        }
        HorizontalDivider(color = divider)
        DodoMenuRow(
            label = stringResource(R.string.metronome_sound),
            selected = form.sound,
            options = listOf(
                ClickSound.CLICK to stringResource(R.string.metronome_sound_click),
                ClickSound.WOOD to stringResource(R.string.metronome_sound_wood),
                ClickSound.ELECTRONIC to stringResource(R.string.metronome_sound_beep)
            ),
            onSelect = { onChange(form.copy(sound = it)) }
        )
    }
}
