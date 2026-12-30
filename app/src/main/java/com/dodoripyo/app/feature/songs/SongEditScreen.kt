package com.dodoripyo.app.feature.songs

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import com.dodoripyo.app.core.designsystem.BeatBoxes
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoMenuRow
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTextField
import com.dodoripyo.app.core.designsystem.MeterAndRhythm
import com.dodoripyo.app.domain.model.BpmBasis
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Rhythm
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
        DodoTextField(
            value = form.title,
            onValueChange = { viewModel.onFormChange(form.copy(title = it)) },
            label = stringResource(R.string.song_field_title),
            error = stringResource(R.string.song_error_title).takeIf { uiState.showErrors && !form.isTitleValid }
        )
        DodoTextField(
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
            // 구간이 있으면 1구간의 BPM을 쓴다.
            if (!form.isSectionsOn) {
                DodoTextField(
                    value = form.bpm,
                    onValueChange = { viewModel.onFormChange(form.copy(bpm = it)) },
                    label = stringResource(R.string.song_field_bpm),
                    error = bpmError.takeIf { uiState.showErrors && !form.isBpmValid },
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f)
                )
            }
            DodoTextField(
                value = form.targetBpm,
                onValueChange = { viewModel.onFormChange(form.copy(targetBpm = it)) },
                label = stringResource(R.string.song_field_target_bpm),
                error = bpmError.takeIf { uiState.showErrors && !form.isTargetBpmValid },
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
        }
        SongMetronomeSection(form, viewModel::onFormChange)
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
        if (uiState.folders.isNotEmpty()) {
            Column {
                Caption(stringResource(R.string.song_field_folders))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
                ) {
                    uiState.folders.forEach { folder ->
                        FilterChip(
                            selected = folder.id in uiState.folderIds,
                            onClick = { viewModel.onFolderToggle(folder.id) },
                            label = { Text(folder.name) }
                        )
                    }
                }
            }
        }
        DodoTextField(
            value = form.memo,
            onValueChange = { viewModel.onFormChange(form.copy(memo = it)) },
            label = stringResource(R.string.song_field_memo),
            singleLine = false
        )
        DodoButton(onClick = viewModel::onSave, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text(stringResource(R.string.save))
        }
        if (!uiState.isNew) {
            DodoOutlinedButton(
                onClick = if (uiState.isArchived) viewModel::onUnarchive else viewModel::onArchive,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(stringResource(if (uiState.isArchived) R.string.song_unarchive else R.string.song_archive))
            }
        }
    }
}

@Composable
private fun SongMetronomeSection(form: SongForm, onChange: (SongForm) -> Unit) {
    MeterAndRhythm(
        beatsPerBar = form.beatsPerBar,
        beatUnit = form.beatUnit,
        // 구간이 있으면 리듬은 구간마다 고른다.
        rhythm = form.rhythm.takeUnless { form.isSectionsOn },
        onMeterChange = { beats, unit -> onChange(form.withTimeSignature(beats, unit)) },
        onRhythmChange = { onChange(form.copy(rhythm = it)) }
    )
    BeatBoxes(form.resolvedAccents, current = null, onTap = { onChange(form.withAccentTapped(it)) }, height = 48.dp)
    Caption(stringResource(R.string.metronome_accent_hint))
    SongSectionsEditor(form, onChange)
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        if (form.beatUnit == 8) {
            DodoMenuRow(
                label = stringResource(R.string.song_field_bpm_basis),
                selected = form.bpmBasis,
                options = listOf(
                    BpmBasis.BEAT to stringResource(R.string.song_bpm_basis_beat),
                    BpmBasis.DOTTED to stringResource(R.string.song_bpm_basis_dotted)
                ),
                onSelect = { onChange(form.copy(bpmBasis = it)) }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        }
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
