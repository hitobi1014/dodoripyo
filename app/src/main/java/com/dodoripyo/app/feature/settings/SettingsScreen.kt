package com.dodoripyo.app.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.ColorSwatches
import com.dodoripyo.app.core.designsystem.DodoMenuRow
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSnackbarHost
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.DodoSwitch
import com.dodoripyo.app.core.designsystem.DodoTopBar
import com.dodoripyo.app.core.designsystem.DodoValueText
import com.dodoripyo.app.core.designsystem.SoundPickerRow
import com.dodoripyo.app.core.designsystem.color
import com.dodoripyo.app.domain.model.AccentColor
import com.dodoripyo.app.domain.model.NoteNaming

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenLicenses: () -> Unit,
    onImported: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    BackupEffects(viewModel, snackbar, onImported)
    BackupDialogs(uiState.backup, viewModel::onImportConfirm, viewModel::onImportCancel)
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DodoSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            DodoTopBar(stringResource(R.string.settings_title), stringResource(R.string.back), onBack)
            PracticeSection(uiState, viewModel)
            ReminderSection(
                reminder = uiState.settings.reminder,
                onToggle = viewModel::onReminderToggle,
                onTime = viewModel::onReminderTimeChange,
                onDay = viewModel::onReminderDayToggle
            )
            TunerSection(uiState, viewModel)
            MetronomeSection(uiState, viewModel)
            DisplaySection(uiState, viewModel)
            BackupSection(uiState.backup, viewModel::onExportClick, viewModel::onImportClick)
            AboutSection(onOpenFeedback, onOpenLicenses, viewModel::onGuideReset)
            EtcSection()
        }
        DodoSnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun PracticeSection(uiState: SettingsUiState, viewModel: SettingsViewModel) {
    SettingsSection(R.string.settings_section_practice) {
        DodoMenuRow(
            label = stringResource(R.string.settings_streak),
            selected = uiState.settings.streakMinMinutes,
            options = STREAK_MINUTE_OPTIONS.map { it to stringResource(R.string.settings_minutes, it) },
            onSelect = viewModel::onStreakMinutesChange
        )
        RowDivider()
        val isExpanded = uiState.settings.isMiniMetronomeExpanded
        DodoSettingRow(
            label = stringResource(R.string.settings_mini_metronome_expanded),
            modifier = Modifier.clickable { viewModel.onMiniMetronomeExpandedChange(!isExpanded) }
        ) {
            DodoSwitch(checked = isExpanded, onCheckedChange = viewModel::onMiniMetronomeExpandedChange)
        }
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
        SoundPickerRow(
            label = stringResource(R.string.settings_default_sound),
            selected = uiState.settings.defaultSound,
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
private fun AboutSection(onOpenFeedback: () -> Unit, onOpenLicenses: () -> Unit, onGuideReset: () -> Unit) {
    val context = LocalContext.current
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    SettingsSection(R.string.settings_section_about) {
        DodoSettingRow(
            label = stringResource(R.string.feedback_title),
            modifier = Modifier.clickable(onClick = onOpenFeedback)
        ) {
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
        RowDivider()
        DodoSettingRow(stringResource(R.string.settings_guide), Modifier.clickable(onClick = onGuideReset)) {}
        RowDivider()
        DodoSettingRow(stringResource(R.string.settings_version)) { DodoValueText(version) }
        RowDivider()
        DodoSettingRow(
            label = stringResource(R.string.settings_licenses),
            modifier = Modifier.clickable(onClick = onOpenLicenses)
        ) {
            DodoValueText(stringResource(R.string.settings_license_count, OPEN_SOURCES.size))
        }
        RowDivider()
        LinkRow(R.string.settings_privacy, stringResource(R.string.privacy_policy_url))
    }
}

@Composable
private fun EtcSection() {
    SettingsSection(R.string.settings_section_etc) {
        LinkRow(R.string.settings_release_notes, stringResource(R.string.release_notes_url))
    }
}

/** 브라우저로 여는 항목. 주소를 아직 정하지 않았으면 자리만 보여 준다. */
@Composable
private fun LinkRow(label: Int, url: String) {
    if (url.isBlank()) {
        PendingRow(label)
        return
    }
    val uriHandler = LocalUriHandler.current
    DodoSettingRow(
        label = stringResource(label),
        // 브라우저가 없는 기기에서는 openUri가 예외를 던진다.
        modifier = Modifier.clickable { runCatching { uriHandler.openUri(url) } }
    ) {}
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
