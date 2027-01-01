package com.dodoripyo.app.feature.tuner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.DodoSelectButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.HapticScope
import com.dodoripyo.app.core.designsystem.LocalHapticScope
import com.dodoripyo.app.core.designsystem.keepScreenOnWhile
import com.dodoripyo.app.domain.model.InstrumentKey
import com.dodoripyo.app.domain.model.NoteNaming

private const val MIC = Manifest.permission.RECORD_AUDIO

/** 화면에서 사용자가 할 수 있는 일. */
internal data class TunerActions(
    val onRequestPermission: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onA4Step: (Int) -> Unit = {},
    val onPlayReference: () -> Unit = {},
    val onNamingChange: (NoteNaming) -> Unit = {},
    val onKeyChange: (InstrumentKey) -> Unit = {}
)

@Composable
fun TunerScreen(viewModel: TunerViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val showRationale = {
        context.findActivity()?.let { ActivityCompat.shouldShowRequestPermissionRationale(it, MIC) } ?: false
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.onPermissionResult(it, showRationale())
    }
    LaunchedEffect(Unit) {
        viewModel.effects.collect { launcher.launch(MIC) }
    }
    // 화면이 보이는 동안에만 마이크를 연다. 설정에서 권한을 켜고 돌아와도 여기서 다시 확인한다.
    LifecycleStartEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, MIC) == PackageManager.PERMISSION_GRANTED
        viewModel.onScreenStart(granted, showRationale())
        onStopOrDispose { viewModel.onScreenStop() }
    }
    // 진동 소리가 마이크에 들어가므로 이 화면에서는 진동하지 않는다.
    CompositionLocalProvider(LocalHapticScope provides HapticScope.NONE) {
        TunerContent(
            uiState = uiState,
            actions = TunerActions(
                onRequestPermission = viewModel::onRequestPermission,
                onOpenSettings = { context.openAppSettings() },
                onRetry = viewModel::onRetry,
                onA4Step = viewModel::onA4Step,
                onPlayReference = viewModel::onPlayReference,
                onNamingChange = viewModel::onNamingChange,
                onKeyChange = viewModel::onKeyChange
            )
        )
    }
}

@Composable
internal fun TunerContent(uiState: TunerUiState, actions: TunerActions) {
    val key = uiState.instrumentKey()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .keepScreenOnWhile(uiState.isListening)
            .verticalScroll(rememberScrollState())
            .padding(DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.card)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = stringResource(R.string.tab_tuner), style = MaterialTheme.typography.headlineMedium)
            DodoSelectButton(
                title = stringResource(R.string.tuner_key),
                selected = key,
                options = instrumentKeyOptions(),
                onSelect = actions.onKeyChange,
                hint = stringResource(R.string.tuner_key_hint)
            )
        }
        when (uiState.permission) {
            MicPermission.GRANTED -> if (uiState.isListening) {
                ReadingCard(uiState, key)
            } else {
                MicNotice(R.string.tuner_mic_failed, R.string.tuner_retry, actions.onRetry)
            }

            MicPermission.UNKNOWN ->
                MicNotice(R.string.tuner_mic_needed, R.string.tuner_allow_mic, actions.onRequestPermission)

            MicPermission.DENIED ->
                MicNotice(R.string.tuner_mic_denied, R.string.tuner_allow_mic, actions.onRequestPermission)

            MicPermission.BLOCKED ->
                MicNotice(R.string.tuner_mic_blocked, R.string.tuner_open_settings, actions.onOpenSettings)
        }
        TunerSettingsCard(uiState, key, actions)
        Row(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium)) {
            Icon(
                painterResource(R.drawable.ic_mic),
                contentDescription = null,
                modifier = Modifier.size(DodoSpacing.card),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.tuner_mic_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun Context.findActivity(): Activity? =
    generateSequence(this) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()

private fun Context.openAppSettings() {
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
}
