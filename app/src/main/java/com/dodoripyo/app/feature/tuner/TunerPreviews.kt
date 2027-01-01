package com.dodoripyo.app.feature.tuner

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.dodoripyo.app.core.audio.NoteMapper
import com.dodoripyo.app.core.designsystem.DODORIPYOTheme
import com.dodoripyo.app.core.designsystem.MicPermission
import com.dodoripyo.app.core.designsystem.PitchReading
import com.dodoripyo.app.domain.model.InstrumentKey

private fun reading(frequency: Double) = TunerUiState(
    permission = MicPermission.GRANTED,
    pitch = PitchReading(frequency, NoteMapper.map(frequency, 440.0))
)

@Composable
private fun PreviewOf(uiState: TunerUiState) {
    DODORIPYOTheme {
        // 앱에서는 Scaffold가 주는 바탕과 글자색이다.
        Surface(color = MaterialTheme.colorScheme.background) { TunerContent(uiState, TunerActions()) }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E1012)
@Composable
private fun TunerInTunePreview() = PreviewOf(reading(440.5))

@Preview(showBackground = true, backgroundColor = 0xFF0E1012)
@Composable
private fun TunerTrumpetPreview() = PreviewOf(reading(467.0).copy(selectedKey = InstrumentKey.B_FLAT))

@Preview(showBackground = true, backgroundColor = 0xFF0E1012)
@Composable
private fun TunerLowPreview() = PreviewOf(reading(437.0))

@Preview(showBackground = true, backgroundColor = 0xFF0E1012)
@Composable
private fun TunerSilentPreview() = PreviewOf(TunerUiState(permission = MicPermission.GRANTED))

@Preview(showBackground = true, backgroundColor = 0xFF0E1012)
@Composable
private fun TunerNoPermissionPreview() = PreviewOf(TunerUiState(permission = MicPermission.BLOCKED))
