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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.audio.Note
import com.dodoripyo.app.core.audio.noteName
import com.dodoripyo.app.core.designsystem.DodoButton
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoOutlinedButton
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.PretendardFontFamily
import com.dodoripyo.app.core.designsystem.numberText
import com.dodoripyo.app.domain.model.A4_HZ_RANGE
import com.dodoripyo.app.domain.model.NoteNaming
import kotlin.math.roundToInt

private const val MIC = Manifest.permission.RECORD_AUDIO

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

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(DodoSpacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.card)
    ) {
        Text(
            text = stringResource(R.string.tab_tuner),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.fillMaxWidth()
        )
        when (uiState.permission) {
            MicPermission.GRANTED -> if (uiState.micFailed) {
                MicNotice(R.string.tuner_mic_failed, R.string.tuner_retry, viewModel::onRetry)
            } else {
                Reading(uiState)
            }

            MicPermission.UNKNOWN ->
                MicNotice(R.string.tuner_mic_needed, R.string.tuner_allow_mic, viewModel::onRequestPermission)

            MicPermission.DENIED ->
                MicNotice(R.string.tuner_mic_denied, R.string.tuner_allow_mic, viewModel::onRequestPermission)

            MicPermission.BLOCKED ->
                MicNotice(R.string.tuner_mic_blocked, R.string.tuner_open_settings) { context.openAppSettings() }
        }
        ReferenceCard(uiState.a4Hz, viewModel::onA4Step, viewModel::onPlayReference)
    }
}

@Composable
private fun ColumnScope.Reading(uiState: TunerUiState) {
    val note = uiState.note
    val frequency = uiState.frequency
    if (note == null || frequency == null) {
        Text(
            text = stringResource(R.string.tuner_listening),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    NoteText(note, uiState.naming)
    Text(
        text = numberText(stringResource(R.string.tuner_frequency_cents, frequency, note.cents.roundToInt())),
        style = MaterialTheme.typography.titleLarge
    )
}

@Composable
private fun NoteText(note: Note, naming: NoteNaming) {
    val names = stringArrayResource(
        if (naming == NoteNaming.SOLFEGE) R.array.note_names_solfege else R.array.note_names_letter
    )
    val style = MaterialTheme.typography.displayMedium
    Text(
        text = stringResource(R.string.tuner_note, noteName(note, names.toList()), note.octave),
        // 숫자용 글꼴에는 한글이 없다.
        style = if (naming == NoteNaming.SOLFEGE) style.copy(fontFamily = PretendardFontFamily) else style,
        maxLines = 1
    )
}

@Composable
private fun MicNotice(message: Int, action: Int, onAction: () -> Unit) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Text(text = stringResource(message), style = MaterialTheme.typography.bodyMedium)
            DodoButton(onClick = onAction, modifier = Modifier.fillMaxWidth()) { Text(stringResource(action)) }
        }
    }
}

@Composable
private fun ReferenceCard(a4Hz: Int, onStep: (Int) -> Unit, onPlay: () -> Unit) {
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DodoSpacing.card),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
            ) {
                A4StepButton(R.string.metronome_minus_1, R.string.tuner_a4_down, a4Hz > A4_HZ_RANGE.first) {
                    onStep(-1)
                }
                Text(
                    text = numberText(stringResource(R.string.tuner_a4, a4Hz)),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                A4StepButton(R.string.metronome_plus_1, R.string.tuner_a4_up, a4Hz < A4_HZ_RANGE.last) { onStep(1) }
            }
            DodoOutlinedButton(onClick = onPlay, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.tuner_play_reference))
            }
        }
    }
}

@Composable
private fun A4StepButton(label: Int, description: Int, enabled: Boolean, onClick: () -> Unit) {
    val name = stringResource(description)
    DodoOutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics {
            contentDescription = name
        }
    ) {
        Text(stringResource(label))
    }
}

private fun Context.findActivity(): Activity? =
    generateSequence(this) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()

private fun Context.openAppSettings() {
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
}
