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
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.dodoripyo.app.core.designsystem.BeatSwing
import com.dodoripyo.app.core.designsystem.Caption
import com.dodoripyo.app.core.designsystem.CountInRow
import com.dodoripyo.app.core.designsystem.DodoCard
import com.dodoripyo.app.core.designsystem.DodoSegments
import com.dodoripyo.app.core.designsystem.DodoSpacing
import com.dodoripyo.app.core.designsystem.MeterAndRhythm
import com.dodoripyo.app.core.designsystem.MetronomeSettingsRows
import com.dodoripyo.app.core.designsystem.PolyrhythmBoxes
import com.dodoripyo.app.core.designsystem.PolyrhythmBpm
import com.dodoripyo.app.core.designsystem.PolyrhythmLinesRows
import com.dodoripyo.app.core.designsystem.PracticeAidsRows
import com.dodoripyo.app.core.designsystem.RatioChips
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
        MetronomeHeader(
            songTitle = uiState.selectedSong?.title,
            // 폴리리듬은 곡과 상관없이 쓴다.
            onLoadSong = viewModel::onLoadSong.takeUnless { uiState.isPolyrhythm }
        )
        DodoSegments(
            options = listOf(
                false to stringResource(R.string.metronome_mode_basic),
                true to stringResource(R.string.metronome_mode_poly)
            ),
            selected = uiState.isPolyrhythm,
            onSelect = viewModel::onModeChange
        )
        if (uiState.isPolyrhythm) {
            PolyrhythmMetronome(uiState, viewModel, onTogglePlay)
        } else {
            BasicMetronome(uiState, viewModel, onTogglePlay)
        }
    }
}

@Composable
private fun BasicMetronome(uiState: MetronomeUiState, viewModel: MetronomeViewModel, onTogglePlay: () -> Unit) {
    Column {
        BeatBoxes(
            accents = uiState.settings.resolvedAccents(),
            current = uiState.currentBeat,
            onTap = viewModel::onBeatTap,
            beatCount = uiState.beatCount,
            beatMs = uiState.beatMs
        )
        BeatSwing(uiState.currentBeat != null, uiState.beatCount, uiState.beatMs)
    }
    // 구간이 있는 곡은 보여 줄 것이 많다. 안내 문구를 빼고 숫자를 줄여 박자와 리듬까지 한 화면에 담는다.
    val isCompact = uiState.sections.sections.isNotEmpty()
    if (!isCompact || (uiState.isCountIn && !uiState.sections.isActive)) {
        Caption(
            stringResource(
                if (uiState.isCountIn) R.string.metronome_counting_in else R.string.metronome_accent_hint
            )
        )
    }
    BpmDisplay(uiState, isCompact, viewModel::onBpmChange)
    val sections = uiState.sections
    if (sections.isActive) {
        SectionPlayer(
            playback = sections,
            beatUnit = uiState.settings.beatUnit,
            onSelect = viewModel::onSectionSelect,
            onTurnOff = { viewModel.onSectionsOnChange(false) },
            isCountIn = uiState.isCountIn,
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
        onRhythmChange = viewModel::onRhythmChange.takeUnless { sections.isActive },
        isCompact = isCompact
    )
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        PracticeAidsRows(
            aids = uiState.aids,
            isTrainerPaused = sections.isActive,
            onCountInChange = viewModel::onCountInChange,
            onTrainerChange = viewModel::onTrainerChange
        )
    }
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        MetronomeSettingsRows(uiState.settings, viewModel::onSoundChange, viewModel::onVolumeChange)
    }
}

@Composable
private fun PolyrhythmMetronome(uiState: MetronomeUiState, viewModel: MetronomeViewModel, onTogglePlay: () -> Unit) {
    val polyrhythm = uiState.polyrhythm
    PolyrhythmBoxes(polyrhythm, uiState.currentUpperBeat, uiState.currentBeat)
    RatioChips(polyrhythm, viewModel::onRatioSelect)
    PolyrhythmBpm(polyrhythm, uiState.isCountIn, viewModel::onPolyrhythmBpmChange)
    BpmControls(polyrhythm.bpm, viewModel::onPolyrhythmBpmChange, viewModel::onPolyrhythmBpmStep)
    TransportControls(
        isPlaying = uiState.isPlaying,
        onTapTempo = viewModel::onTapTempo,
        onTogglePlay = onTogglePlay,
        onSaveToSong = null
    )
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        PolyrhythmLinesRows(
            polyrhythm = polyrhythm,
            onUpperChange = viewModel::onUpperLineChange,
            onLowerChange = viewModel::onLowerLineChange,
            onUpperSoundChange = viewModel::onUpperSoundChange,
            onLowerSoundChange = viewModel::onLowerSoundChange
        )
    }
    DodoCard(modifier = Modifier.fillMaxWidth()) {
        CountInRow(uiState.aids.countInBars, viewModel::onCountInChange)
    }
}
