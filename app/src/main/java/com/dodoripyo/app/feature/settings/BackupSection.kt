package com.dodoripyo.app.feature.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoSettingRow
import com.dodoripyo.app.core.designsystem.DodoSpacing
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
internal fun BackupSection(backup: BackupUiState, onExport: () -> Unit, onImport: () -> Unit) {
    SettingsSection(R.string.settings_section_data) {
        BackupRow(R.string.settings_backup_export, backup.isExporting, !backup.isBusy, onExport)
        RowDivider()
        BackupRow(R.string.settings_backup_import, backup.isReading, !backup.isBusy, onImport)
    }
}

@Composable
private fun BackupRow(label: Int, inProgress: Boolean, enabled: Boolean, onClick: () -> Unit) {
    DodoSettingRow(
        label = stringResource(label),
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick)
    ) {
        if (inProgress) CircularProgressIndicator(modifier = Modifier.size(DodoSpacing.card))
    }
}

/** 파일 창을 열고 결과를 알린다. */
@Composable
internal fun BackupEffects(viewModel: SettingsViewModel, snackbar: SnackbarHostState, onImported: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val createFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(viewModel::onBackupFilePicked) }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::onImportFilePicked)
    }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.PickBackupFile -> createFile.launch(effect.fileName)

                // JSON을 다른 형식으로 알려 주는 저장소가 있다.
                SettingsEffect.PickImportFile ->
                    openFile.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))

                is SettingsEffect.Message -> launch { snackbar.showSnackbar(resources.getString(effect.text)) }

                // 화면을 떠나므로 스낵바 대신 토스트를 쓴다.
                is SettingsEffect.Imported -> {
                    Toast.makeText(context, resources.getString(effect.text), Toast.LENGTH_LONG).show()
                    onImported()
                }
            }
        }
    }
}

@Composable
internal fun BackupDialogs(backup: BackupUiState, onConfirm: () -> Unit, onCancel: () -> Unit) {
    backup.confirm?.let { ImportConfirmDialog(it, onConfirm, onCancel) }
    // 바꾸는 동안에는 화면을 벗어나지 못하게 막는다.
    if (backup.isImporting) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DodoSpacing.card)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(DodoSpacing.xLarge))
                    Text(stringResource(R.string.backup_importing))
                }
            }
        )
    }
}

@Composable
private fun ImportConfirmDialog(summary: BackupSummary, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val date = DateTimeFormatter.ofPattern(stringResource(R.string.backup_date_pattern), Locale.KOREA)
        .format(Instant.ofEpochMilli(summary.exportedAt).atZone(ZoneId.systemDefault()))
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.settings_backup_import)) },
        text = {
            Text(stringResource(R.string.backup_confirm_message, date, summary.sessionCount, summary.songCount))
        },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.backup_confirm)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } }
    )
}
