package com.dodoripyo.app.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import app.cash.turbine.test
import com.dodoripyo.app.domain.model.AccentColor
import com.dodoripyo.app.domain.model.AppSettings
import com.dodoripyo.app.domain.model.AppTab
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.InstrumentKey
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.NoteNaming
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.PolyrhythmLine
import com.dodoripyo.app.domain.model.PracticeAids
import com.dodoripyo.app.domain.model.PracticeReminder
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.TempoTrainer
import com.dodoripyo.app.domain.model.legacyAccents
import com.dodoripyo.app.domain.progress.LevelIcon
import java.io.File
import java.time.DayOfWeek
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.createDataStore() = PreferenceDataStoreFactory.create(scope = backgroundScope) {
        File(folder.root, "test.preferences_pb")
    }

    @Test
    fun `예비 박과 템포 올리기는 저장한 값을 읽고 처음에는 꺼져 있다`() = runTest {
        val repository = SettingsRepository(createDataStore())
        assertEquals(PracticeAids(), repository.practiceAids.first())

        val aids = PracticeAids(
            countInBars = 1,
            trainer = TempoTrainer(isOn = true, startBpm = 70, targetBpm = 100, step = 2, everyBars = 8),
            loopSections = false
        )
        repository.savePracticeAids(aids)

        assertEquals(aids, repository.practiceAids.first())
    }

    @Test
    fun `폴리리듬의 마지막 설정을 다시 읽는다`() = runTest {
        val repository = SettingsRepository(createDataStore())
        assertEquals(Polyrhythm(), repository.polyrhythm.first())

        val last = Polyrhythm(
            isSelected = true,
            bpm = 72,
            upper = PolyrhythmLine(5, ClickSound.ELECTRONIC, volume = 0.4f, isOn = false),
            lower = PolyrhythmLine(4, ClickSound.CLICK, volume = 0.8f)
        )
        repository.savePolyrhythm(last)
        assertEquals(last, repository.polyrhythm.first())

        repository.setPolyrhythmSelected(false)
        assertEquals(last.copy(isSelected = false), repository.polyrhythm.first())
    }

    @Test
    fun `저장한 값이 없으면 기본값을 읽는다`() = runTest {
        val settings = SettingsRepository(createDataStore()).settings.first()

        assertNull(settings.defaultInstrumentId)
        assertEquals(440, settings.a4Hz)
        assertEquals(NoteNaming.LETTER, settings.noteNaming)
        assertEquals(ClickSound.CLICK, settings.defaultSound)
        assertEquals(1f, settings.volume, 0f)
        assertEquals(AccentColor.MINT, settings.accent)
        assertEquals(10, settings.streakMinMinutes)
        assertEquals(AppTab.LOG, settings.lastTab)
        assertTrue(settings.isMiniMetronomeExpanded)
    }

    @Test
    fun `쓴 값을 다시 읽는다`() = runTest {
        val repository = SettingsRepository(createDataStore())

        repository.setDefaultInstrumentId("flute")
        repository.setA4Hz(442)
        repository.setNoteNaming(NoteNaming.SOLFEGE)
        repository.setTunerKey(InstrumentKey.B_FLAT)
        repository.setDefaultSound(ClickSound.WOOD)
        repository.setVolume(0.5f)
        repository.setAccent(AccentColor.CORAL)
        repository.setStreakMinMinutes(20)
        repository.setLastTab(AppTab.TUNER)
        repository.setMiniMetronomeExpanded(false)
        repository.setSessionTunerOn(true)
        repository.setHomeIcon(LevelIcon.VIOLIN)

        val expected = AppSettings(
            defaultInstrumentId = "flute",
            a4Hz = 442,
            noteNaming = NoteNaming.SOLFEGE,
            tunerKey = InstrumentKey.B_FLAT,
            defaultSound = ClickSound.WOOD,
            volume = 0.5f,
            accent = AccentColor.CORAL,
            streakMinMinutes = 20,
            lastTab = AppTab.TUNER,
            isMiniMetronomeExpanded = false,
            isSessionTunerOn = true,
            homeIcon = LevelIcon.VIOLIN
        )
        assertEquals(expected, repository.settings.first())
    }

    @Test
    fun `값이 바뀌면 Flow가 새 설정을 내보낸다`() = runTest {
        val repository = SettingsRepository(createDataStore())

        repository.settings.test {
            assertEquals(440, awaitItem().a4Hz)
            repository.setA4Hz(443)
            assertEquals(443, awaitItem().a4Hz)
        }
    }

    @Test
    fun `기본 악기를 비우고 음량은 0과 1 사이로 맞춘다`() = runTest {
        val repository = SettingsRepository(createDataStore())

        repository.setDefaultInstrumentId("flute")
        repository.setDefaultInstrumentId(null)
        repository.setVolume(2f)

        val settings = repository.settings.first()
        assertNull(settings.defaultInstrumentId)
        assertEquals(1f, settings.volume, 0f)
    }

    @Test
    fun `홈 악기를 비우거나 모르는 악기면 지금 레벨을 따라간다`() = runTest {
        val dataStore = createDataStore()
        val repository = SettingsRepository(dataStore)

        repository.setHomeIcon(LevelIcon.HARP)
        repository.setHomeIcon(null)
        assertNull(repository.settings.first().homeIcon)

        dataStore.edit { it[stringPreferencesKey("home_icon")] = "KAZOO" }
        assertNull(repository.settings.first().homeIcon)
    }

    @Test
    fun `연습 알림은 처음에 꺼져 있고 바꾼 값을 다시 읽는다`() = runTest {
        val dataStore = createDataStore()
        val repository = SettingsRepository(dataStore)
        assertEquals(PracticeReminder(), repository.settings.first().reminder)

        val reminder = PracticeReminder(true, LocalTime.of(19, 30), setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY))
        repository.updateReminder { reminder }
        assertEquals(reminder, repository.settings.first().reminder)

        dataStore.edit {
            it[intPreferencesKey("reminder_time")] = 9_999
            it[stringPreferencesKey("reminder_days")] = "x9"
        }
        assertEquals(PracticeReminder(isOn = true), repository.settings.first().reminder)
    }

    @Test
    fun `기준음은 430과 450 사이로 맞춘다`() = runTest {
        val repository = SettingsRepository(createDataStore())

        repository.setA4Hz(400)
        assertEquals(430, repository.settings.first().a4Hz)
        repository.setA4Hz(500)
        assertEquals(450, repository.settings.first().a4Hz)
    }

    @Test
    fun `알 수 없는 저장값은 기본값으로 읽는다`() = runTest {
        val dataStore = createDataStore()
        dataStore.edit { it[stringPreferencesKey("accent_color")] = "SEPIA" }

        assertEquals(AccentColor.MINT, SettingsRepository(dataStore).settings.first().accent)
    }

    @Test
    fun `초기화 플래그는 표시한 뒤에 true다`() = runTest {
        val repository = SettingsRepository(createDataStore())

        assertFalse(repository.isDefaultDataInitialized())
        repository.markDefaultDataInitialized()
        assertTrue(repository.isDefaultDataInitialized())
    }

    @Test
    fun `메트로놈의 마지막 설정을 다시 읽는다`() = runTest {
        val repository = SettingsRepository(createDataStore())
        assertEquals(MetronomeSettings(), repository.metronome.first())

        val last = MetronomeSettings(
            bpm = 77,
            beatsPerBar = 6,
            rhythm = Rhythm.TRIPLET,
            accents = legacyAccents(6, false),
            sound = ClickSound.WOOD,
            volume = 0.3f
        )
        repository.saveMetronome(last)

        assertEquals(last, repository.metronome.first())
    }

    @Test
    fun `범위를 벗어난 메트로놈 저장값은 범위 안으로 읽는다`() = runTest {
        val repository = SettingsRepository(createDataStore())
        repository.saveMetronome(MetronomeSettings(bpm = 999))

        assertEquals(300, repository.metronome.first().bpm)
    }
}
