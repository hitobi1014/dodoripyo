package com.dodoripyo.app.feature.metronome

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.core.designsystem.DodoSpacing

@Composable
fun MetronomeScreen(viewModel: MetronomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // 알림(정지 버튼)을 보여 주려면 Android 13+에서 알림 권한이 필요하다. 거절해도 재생은 한다.
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.onTogglePlay() }
    val onTogglePlay = {
        val needsPermission = !uiState.isPlaying &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onTogglePlay()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(DodoSpacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.card)
    ) {
        MetronomeHeader(onLoadSong = viewModel::onLoadSong)
        BeatIndicator(uiState)
        BpmDisplay(uiState)
        BpmControls(uiState.settings.bpm, viewModel::onBpmChange, viewModel::onBpmStep)
        TransportControls(uiState.isPlaying, viewModel::onTapTempo, onTogglePlay, viewModel::onSaveToSong)
        MetronomeSettingsCard(
            settings = uiState.settings,
            onBeatsPerBarChange = viewModel::onBeatsPerBarChange,
            onSubdivisionChange = viewModel::onSubdivisionChange,
            onAccentFirstToggle = viewModel::onAccentFirstToggle,
            onSoundChange = viewModel::onSoundChange,
            onVolumeChange = viewModel::onVolumeChange
        )
    }
}
