package com.dodoripyo.app.service

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dodoripyo.app.core.audio.MetronomeEngine
import com.dodoripyo.app.core.database.AppDatabase
import com.dodoripyo.app.core.database.category
import com.dodoripyo.app.core.database.instrument
import com.dodoripyo.app.core.database.practiceItem
import com.dodoripyo.app.core.database.song
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.data.repository.SongRepository
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.TempoSection
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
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
}
