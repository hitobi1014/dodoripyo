package com.dodoripyo.app.feature.metronome

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.R
import com.dodoripyo.app.core.designsystem.BeatBoxes
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.MeterAndRhythm
import com.dodoripyo.app.core.designsystem.SectionPlayer
import com.dodoripyo.app.core.designsystem.SectionTurnOnButton
import com.dodoripyo.app.core.designsystem.keepScreenOnWhile

@Composable
fun MetronomeScreen(onCreateSong: () -> Unit, viewModel: MetronomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is MetronomeEffect.Saved -> Toast.makeText(
                    context,
                    resources.getString(R.string.metronome_saved_to_song, effect.title),
                    Toast.LENGTH_SHORT
                ).show()

                is MetronomeEffect.SavedWithoutTempo -> Toast.makeText(
                    context,
                    resources.getString(R.string.metronome_saved_sections_song, effect.title),
                    Toast.LENGTH_LONG
                ).show()

                MetronomeEffect.CreateSong -> onCreateSong()
            }
        }
    }
    if (uiState.isSongSheetOpen) {
        SongPickerSheet(uiState, viewModel::onSongSelect, viewModel::onSongSheetDismiss)
    }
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
            .keepScreenOnWhile(uiState.isPlaying)
            .verticalScroll(rememberScrollState())
            .padding(DodoSpacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.card)
    ) {
        MetronomeHeader(uiState.selectedSong?.title, onLoadSong = viewModel::onLoadSong)
        BeatBoxes(uiState.settings.resolvedAccents(), uiState.currentBeat, viewModel::onBeatTap)
        Caption(
            stringResource(
                if (uiState.isCountIn) R.string.metronome_counting_in else R.string.metronome_accent_hint
            )
        )
        BpmDisplay(uiState, viewModel::onBpmChange)
        val sections = uiState.sections
        if (sections.isActive) {
            SectionPlayer(
                playback = sections,
                beatUnit = uiState.settings.beatUnit,
                onSelect = viewModel::onSectionSelect,
                onTurnOff = { viewModel.onSectionsOnChange(false) },
                onLoopChange = viewModel::onSectionLoopChange
            )
        } else {
            BpmControls(uiState.settings.bpm, viewModel::onBpmChange, viewModel::onBpmStep)
            if (sections.sections.isNotEmpty()) {
                SectionTurnOnButton(sections.sections.size, onClick = { viewModel.onSectionsOnChange(true) })
            }
        }
        TransportControls(
            isPlaying = uiState.isPlaying,
            onTapTempo = viewModel::onTapTempo.takeUnless { sections.isActive },
            onTogglePlay = onTogglePlay,
            onSaveToSong = viewModel::onSaveToSong
        )
        MeterAndRhythm(
            beatsPerBar = uiState.settings.beatsPerBar,
            beatUnit = uiState.settings.beatUnit,
            rhythm = uiState.rhythm,
            onMeterChange = viewModel::onTimeSignatureChange,
            onRhythmChange = viewModel::onRhythmChange.takeUnless { sections.isActive }
        )
        PracticeAidsCard(
            aids = uiState.aids,
            isTrainerPaused = sections.isActive,
            onCountInChange = viewModel::onCountInChange,
            onTrainerChange = viewModel::onTrainerChange
        )
        MetronomeSettingsCard(uiState.settings, viewModel::onSoundChange, viewModel::onVolumeChange)
    }
}
