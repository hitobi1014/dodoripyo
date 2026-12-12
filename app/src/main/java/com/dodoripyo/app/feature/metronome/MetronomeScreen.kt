package com.dodoripyo.app.feature.metronome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R

@Composable
fun MetronomeScreen(viewModel: MetronomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MetronomeContent(
        uiState = uiState,
        onTogglePlay = viewModel::onTogglePlay,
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
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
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
}
