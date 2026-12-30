package com.dodoripyo.app.service

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.domain.model.BpmBasis
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.TempoSection
import com.dodoripyo.app.domain.model.withMetronome
import com.dodoripyo.app.domain.model.withSections
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SongMetronomeLoaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val song = Song(id = "a", title = "캐논", bpm = 60, beatsPerBar = 6, beatUnit = 8, bpmBasis = BpmBasis.DOTTED)

    @Test
    fun `곡 설정을 적용하고 저장된 음량은 유지한다`() = runTest {
        val repository = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                File(folder.root, "test.preferences_pb")
            }
        )
        repository.saveMetronome(MetronomeSettings(volume = 0.3f))
        val engine = MetronomeEngine()

        SongMetronomeLoader(engine, repository).load(song)

        val saved = repository.metronome.first()
        assertEquals(engine.state.value.settings, saved)
        assertEquals(0.3f, saved.volume)
        assertEquals("a", repository.metronomeSongId.first())
        assertEquals(song, song.copy(bpm = 1).withMetronome(saved))
    }

    @Test
    fun `구간이 있는 곡은 구간 재생을 켜고 저장값에는 1구간의 BPM만 남긴다`() = runTest {
        val repository = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                File(folder.root, "test.preferences_pb")
            }
        )
        val engine = MetronomeEngine()
        val sections = listOf(TempoSection(2, 100, Rhythm.EIGHTH), TempoSection(4, 160, Rhythm.QUARTER))

        SongMetronomeLoader(engine, repository).load(song.withSections(sections))
        assertTrue(engine.state.value.sections.isActive)
        assertEquals(100, repository.metronome.first().bpm)

        SongMetronomeLoader(engine, repository).load(song)
        assertFalse(engine.state.value.sections.isActive)
    }
}
