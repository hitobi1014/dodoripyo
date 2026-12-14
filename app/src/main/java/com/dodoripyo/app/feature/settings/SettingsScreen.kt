package com.dodoripyo.app.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.ColorSwatches
import com.dodoripyo.app.core.designsystem.DodoMenuRow
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.DodoValueText
import com.dodoripyo.app.core.designsystem.SOUND_LABELS
import com.dodoripyo.app.core.designsystem.color
import com.dodoripyo.app.domain.model.AccentColor
import com.dodoripyo.app.domain.model.NoteNaming
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenInstruments: () -> Unit,
    onOpenLicenses: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val createFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(viewModel::onBackupFilePicked) }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.PickBackupFile -> createFile.launch(effect.fileName)
                is SettingsEffect.Message -> launch { snackbar.showSnackbar(resources.getString(effect.text)) }
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DodoSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            DodoTopBar(stringResource(R.string.settings_title), stringResource(R.string.back), onBack)
            PracticeSection(uiState, viewModel, onOpenInstruments)
            TunerSection(uiState, viewModel)
            MetronomeSection(uiState, viewModel)
            DisplaySection(uiState, viewModel)
            // 백업은 M7-2, M7-3에서 연결한다.
            SettingsSection(R.string.settings_section_data) {
                ExportRow(uiState.isExporting, viewModel::onExportClick)
                RowDivider()
                PendingRow(R.string.settings_backup_import)
            }
            AboutSection(onOpenLicenses)
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun ExportRow(isExporting: Boolean, onClick: () -> Unit) {
    DodoSettingRow(
        label = stringResource(R.string.settings_backup_export),
        modifier = Modifier.clickable(enabled = !isExporting, onClick = onClick)
    ) {
        if (isExporting) CircularProgressIndicator(modifier = Modifier.size(DodoSpacing.card))
    }
}

@Composable
private fun PracticeSection(uiState: SettingsUiState, viewModel: SettingsViewModel, onOpenInstruments: () -> Unit) {
    SettingsSection(R.string.settings_section_practice) {
        val label = stringResource(R.string.settings_default_instrument)
        if (uiState.instruments.isEmpty()) {
            DodoSettingRow(label) { DodoValueText(stringResource(R.string.settings_no_instrument)) }
        } else {
            DodoMenuRow(
                label = label,
                selected = uiState.defaultInstrumentId.orEmpty(),
                options = uiState.instruments.map { it.id to it.name },
                onSelect = viewModel::onDefaultInstrumentChange
            )
        }
        RowDivider()
        DodoSettingRow(
            label = stringResource(R.string.instruments_title),
            modifier = Modifier.clickable(onClick = onOpenInstruments)
        ) {
            DodoValueText(stringResource(R.string.instruments_count, uiState.instruments.size))
        }
        RowDivider()
        DodoMenuRow(
            label = stringResource(R.string.settings_streak),
            selected = uiState.settings.streakMinMinutes,
            options = STREAK_MINUTE_OPTIONS.map { it to stringResource(R.string.settings_minutes, it) },
            onSelect = viewModel::onStreakMinutesChange
        )
    }
}

@Composable
private fun TunerSection(uiState: SettingsUiState, viewModel: SettingsViewModel) {
    SettingsSection(R.string.tab_tuner) {
        A4Row(uiState.settings.a4Hz, viewModel::onA4Step)
        RowDivider()
        DodoMenuRow(
            label = stringResource(R.string.tuner_naming),
            selected = uiState.settings.noteNaming,
            options = listOf(
                NoteNaming.LETTER to stringResource(R.string.tuner_naming_letter),
                NoteNaming.SOLFEGE to stringResource(R.string.tuner_naming_solfege)
            ),
            onSelect = viewModel::onNamingChange
        )
    }
}

@Composable
private fun MetronomeSection(uiState: SettingsUiState, viewModel: SettingsViewModel) {
    SettingsSection(R.string.tab_metronome) {
        DodoMenuRow(
            label = stringResource(R.string.settings_default_sound),
            selected = uiState.settings.defaultSound,
            options = SOUND_LABELS.map { it.first to stringResource(it.second) },
            onSelect = viewModel::onSoundChange
        )
        RowDivider()
        VolumeRow(uiState.settings.volume, viewModel::onVolumeChange)
    }
}

@Composable
private fun DisplaySection(uiState: SettingsUiState, viewModel: SettingsViewModel) {
    SettingsSection(R.string.settings_section_display) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Text(stringResource(R.string.settings_accent), style = MaterialTheme.typography.bodyMedium)
            ColorSwatches(
                colors = AccentColor.entries.map { it.color },
                descriptions = AccentColor.entries.map { stringResource(it.labelRes) },
                selectedIndex = uiState.settings.accent.ordinal,
                onSelect = { viewModel.onAccentChange(AccentColor.entries[it]) }
            )
        }
    }
}

@Composable
private fun AboutSection(onOpenLicenses: () -> Unit) {
    val context = LocalContext.current
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    SettingsSection(R.string.settings_section_about) {
        DodoSettingRow(stringResource(R.string.settings_version)) { DodoValueText(version) }
        RowDivider()
        DodoSettingRow(
            label = stringResource(R.string.settings_licenses),
            modifier = Modifier.clickable(onClick = onOpenLicenses)
        ) {
            DodoValueText(stringResource(R.string.settings_license_count, OPEN_SOURCES.size))
        }
        RowDivider()
        PendingRow(R.string.settings_privacy)
    }
}

private val AccentColor.labelRes: Int
    get() = when (this) {
        AccentColor.MINT -> R.string.accent_mint
        AccentColor.VIOLET -> R.string.accent_violet
        AccentColor.CYAN -> R.string.accent_cyan
        AccentColor.LIME -> R.string.accent_lime
        AccentColor.CORAL -> R.string.accent_coral
        AccentColor.AMBER -> R.string.accent_amber
    }
