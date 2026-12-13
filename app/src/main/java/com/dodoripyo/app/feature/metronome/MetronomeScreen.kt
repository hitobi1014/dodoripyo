package com.dodoripyo.app.feature.metronome

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R

@Composable
fun MetronomeScreen(viewModel: MetronomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // 알림(정지 버튼)을 보여 주려면 Android 13+에서 알림 권한이 필요하다. 거절해도 재생은 한다.
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.onTogglePlay() }
    MetronomeContent(
        uiState = uiState,
        onTogglePlay = {
            val needsPermission = !uiState.isPlaying &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            if (needsPermission) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.onTogglePlay()
            }
        },
        onBpmChange = viewModel::onBpmChange,
        onBpmStep = viewModel::onBpmStep
    )
}

@Composable
private fun MetronomeContent(
    uiState: MetronomeUiState,
    onTogglePlay: () -> Unit,
    onBpmChange: (Int) -> Unit,
    onBpmStep: (Int) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Text(
            text = stringResource(R.string.tab_metronome),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.align(Alignment.TopStart)
        )
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MetronomeControls(uiState, onTogglePlay, onBpmChange, onBpmStep)
        }
    }
}

@Composable
private fun ColumnScope.MetronomeControls(
    uiState: MetronomeUiState,
    onTogglePlay: () -> Unit,
    onBpmChange: (Int) -> Unit,
    onBpmStep: (Int) -> Unit
) {
    Text(text = uiState.bpm.toString(), style = MaterialTheme.typography.displayLarge)
    Text(text = stringResource(R.string.metronome_bpm_unit), style = MaterialTheme.typography.titleMedium)

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
    ) {
        OutlinedButton(onClick = { onBpmStep(-5) }) { Text(stringResource(R.string.metronome_minus_5)) }
        OutlinedButton(onClick = { onBpmStep(-1) }) { Text(stringResource(R.string.metronome_minus_1)) }
        OutlinedButton(onClick = { onBpmStep(1) }) { Text(stringResource(R.string.metronome_plus_1)) }
        OutlinedButton(onClick = { onBpmStep(5) }) { Text(stringResource(R.string.metronome_plus_5)) }
    }

    Slider(
        value = uiState.bpm.toFloat(),
        onValueChange = { onBpmChange(it.toInt()) },
        valueRange = uiState.minBpm.toFloat()..uiState.maxBpm.toFloat()
    )

    Button(onClick = onTogglePlay, modifier = Modifier.padding(top = 32.dp)) {
        Text(stringResource(if (uiState.isPlaying) R.string.metronome_stop else R.string.metronome_play))
    }
}
