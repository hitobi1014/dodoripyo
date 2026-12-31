package com.dodoripyo.app.service

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.core.database.song
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.data.repository.SongRepository
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.PracticeAids
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.TempoSection
import com.dodoripyo.app.domain.model.TempoTrainer
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** 연습을 접어 두고 다른 화면에 다녀온 뒤에도 미니 메트로놈이 그 곡의 설정을 쓰는지 확인한다. */
@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class SessionMetronomeTest {
    @get:Rule
    val hilt = HiltAndroidRule(this)

    @Inject
    lateinit var database: AppDatabase

    @Inject
    lateinit var engine: MetronomeEngine

    @Inject
    lateinit var metronome: SessionMetronome

    @Inject
    lateinit var loader: SongMetronomeLoader

    @Inject
    lateinit var sessions: SessionRepository

    @Inject
    lateinit var settings: SettingsRepository

    @Inject
    lateinit var songs: SongRepository

    private lateinit var entryId: String

    @Before
    fun startPractice() = runBlocking {
        hilt.inject()
        database.instrumentDao().insert(instrument())
        database.itemCategoryDao().insert(category())
        database.songDao().insert(song("canon").copy(bpm = 144, beatsPerBar = 6, beatUnit = 8, accents = null))
        database.songDao().insert(song("other").copy(bpm = 70))
        database.practiceItemDao().insert(practiceItem().copy(songId = "canon"))
        sessions.start("instrument")
        sessions.addItem("item")
        entryId = requireNotNull(sessions.observeActive().first()).entries.single().id
        metronome.load(entryId)
        // 재생하면 그때의 설정이 이번 연습에 남는다.
        metronome.remember(entryId)
        assertEquals(144, engine.state.value.settings.bpm)
    }

    @Test
    fun songEditedDuringPracticeIsUsedWhenReopened() = runBlocking {
        val sections = listOf(TempoSection(4, 120, Rhythm.QUARTER), TempoSection(3, 80, Rhythm.TRIPLET))
        val edited = requireNotNull(songs.observeSong("canon").first())
            .copy(beatsPerBar = 4, beatUnit = 4, accents = emptyList(), bpm = 120, sections = sections)
        songs.save(edited)

        metronome.load(entryId)

        val state = engine.state.value
        assertEquals(120, state.settings.bpm)
        assertEquals(4, state.settings.beatsPerBar)
        assertEquals(sections, state.sections.sections)
        assertTrue(state.sections.isActive)
        assertEquals(120, sessions.metronomeSource(entryId)?.inSession?.bpm)
    }

    @Test
    fun anotherSongLoadedInTheMetronomeTabDoesNotStay() = runBlocking {
        loader.load(requireNotNull(songs.observeSong("other").first()))
        assertEquals(70, engine.state.value.settings.bpm)

        metronome.load(entryId)

        assertEquals(144, engine.state.value.settings.bpm)
        assertEquals(6, engine.state.value.settings.beatsPerBar)
    }

    @Test
    fun tempoChangedForTheSameSongIsKept() = runBlocking {
        metronome.update(entryId) { it.copy(bpm = 100) }

        metronome.load(entryId)

        assertEquals(100, engine.state.value.settings.bpm)
    }

    // 메트로놈 탭에서 켜 둔 템포 올리기가 연습 항목의 BPM을 바꾸면 안 된다.
    @Test
    fun trainerBelongsToTheItemAndStartsFromItsTempo() = runBlocking {
        settings.savePracticeAids(PracticeAids(trainer = TempoTrainer(isOn = true, startBpm = 80, targetBpm = 120)))
        assertEquals(TempoTrainer(startBpm = 144, targetBpm = 164), metronome.options.value.trainer)

        metronome.update(entryId) { it.copy(bpm = 90) }
        assertEquals(90, metronome.options.value.trainer.startBpm)

        metronome.setTrainer(metronome.options.value.trainer.copy(isOn = true))
        // 같은 항목의 화면을 다시 열면 그대로다.
        metronome.load(entryId)
        assertTrue(metronome.options.value.trainer.isOn)

        metronome.load(addSecondItem())
        assertFalse(metronome.options.value.trainer.isOn)
        assertTrue(settings.practiceAids.first().trainer.isOn)
    }

    @Test
    fun polyrhythmIsTurnedOffForTheNextItemAndLeavesTheMetronomeTabAlone() = runBlocking {
        settings.savePolyrhythm(Polyrhythm(bpm = 72))
        metronome.setPolyrhythm(true)
        metronome.updatePolyrhythm { it.withCounts(4, 3) }
        assertEquals(72, engine.state.value.polyrhythm.bpm)
        assertEquals(4, settings.polyrhythm.first().upper.count)
        assertFalse(settings.polyrhythm.first().isSelected)

        metronome.load(addSecondItem())

        assertFalse(metronome.options.value.isPolyrhythm)
    }

    @Test
    fun currentSettingsAreSavedToTheSongOnlyForSongItems() = runBlocking {
        metronome.update(entryId) { it.copy(bpm = 100, sound = ClickSound.MARIMBA) }

        assertEquals("canon", metronome.saveToSong()?.id)

        val saved = requireNotNull(songs.observeSong("canon").first())
        assertEquals(100, saved.bpm)
        assertEquals(ClickSound.MARIMBA, saved.sound)

        metronome.load(addSecondItem())
        assertNull(metronome.saveToSong())
    }

    @Test
    fun soundStaysWithTheItem() = runBlocking {
        val songSound = engine.state.value.settings.sound
        val second = addSecondItem()
        metronome.load(second)
        metronome.update(second) { it.copy(sound = ClickSound.COWBELL) }

        metronome.load(entryId)
        assertEquals(songSound, engine.state.value.settings.sound)

        metronome.load(second)
        assertEquals(ClickSound.COWBELL, engine.state.value.settings.sound)
    }

    private suspend fun addSecondItem(): String {
        database.practiceItemDao().insert(practiceItem("second"))
        sessions.addItem("second")
        return requireNotNull(sessions.observeActive().first()).entries.last().id
    }
}
