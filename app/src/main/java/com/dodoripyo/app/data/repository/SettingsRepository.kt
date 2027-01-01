package com.dodoripyo.app.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.dodoripyo.app.domain.model.A4_HZ_RANGE
import com.dodoripyo.app.domain.model.AccentColor
import com.dodoripyo.app.domain.model.AppSettings
import com.dodoripyo.app.domain.model.AppTab
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.Guide
import com.dodoripyo.app.domain.model.InstrumentKey
import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.NoteNaming
import com.dodoripyo.app.domain.model.Polyrhythm
import com.dodoripyo.app.domain.model.PolyrhythmLine
import com.dodoripyo.app.domain.model.PracticeAids
import com.dodoripyo.app.domain.model.PracticeReminder
import com.dodoripyo.app.domain.model.Rhythm
import com.dodoripyo.app.domain.model.TempoTrainer
import com.dodoripyo.app.domain.model.decodeAccents
import com.dodoripyo.app.domain.model.encodeAccents
import com.dodoripyo.app.domain.model.legacyAccents
import com.dodoripyo.app.domain.model.reminderDays
import com.dodoripyo.app.domain.model.reminderTime
import com.dodoripyo.app.domain.progress.LevelIcon
import com.dodoripyo.app.domain.progress.ReminderUsage
import com.dodoripyo.app.domain.progress.homeIcon
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Singleton
class SettingsRepository @Inject constructor(private val dataStore: DataStore<Preferences>) {
    private val preferences: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val settings: Flow<AppSettings> = preferences.map { it.toSettings() }.distinctUntilChanged()

    /** 메트로놈의 마지막 설정. 소리와 음량은 default_sound, volume 키를 함께 쓴다. */
    val metronome: Flow<MetronomeSettings> = preferences.map { it.toMetronome() }.distinctUntilChanged()

    /** 메트로놈에 선택된 곡. */
    val metronomeSongId: Flow<String?> = preferences.map { it[METRONOME_SONG_ID] }.distinctUntilChanged()

    val practiceAids: Flow<PracticeAids> = preferences.map { it.toPracticeAids() }.distinctUntilChanged()

    suspend fun savePracticeAids(aids: PracticeAids) {
        dataStore.edit { it.put(aids.coerced()) }
    }

    /** 폴리리듬의 마지막 설정. */
    val polyrhythm: Flow<Polyrhythm> = preferences.map { it.toPolyrhythm() }.distinctUntilChanged()

    suspend fun savePolyrhythm(polyrhythm: Polyrhythm) {
        dataStore.edit { it.put(polyrhythm.coerced()) }
    }

    suspend fun setPolyrhythmSelected(isSelected: Boolean) = set(POLY_SELECTED, isSelected)

    suspend fun setMetronomeSongId(id: String?) {
        dataStore.edit { if (id == null) it.remove(METRONOME_SONG_ID) else it[METRONOME_SONG_ID] = id }
    }

    suspend fun saveMetronome(metronome: MetronomeSettings) {
        dataStore.edit {
            it[METRONOME_BPM] = metronome.bpm
            it[METRONOME_BEATS] = metronome.beatsPerBar
            it[METRONOME_SUBDIVISION] = metronome.subdivision
            it[METRONOME_ACCENT_FIRST] = metronome.accentFirst
            it[METRONOME_RHYTHM] = metronome.rhythm.name
            it[METRONOME_ACCENTS] = encodeAccents(metronome.resolvedAccents())
            it[DEFAULT_SOUND] = metronome.sound.name
            it[VOLUME] = metronome.volume
            it[METRONOME_BEAT_UNIT] = metronome.beatUnit
            it[METRONOME_BPM_BASIS] = metronome.bpmBasis.name
        }
    }

    /** 백업의 설정을 한 번에 쓴다. 권한을 물었는지 같은 기기 상태는 그대로 둔다. */
    suspend fun restore(
        app: AppSettings,
        metronome: MetronomeSettings,
        songId: String?,
        aids: PracticeAids,
        polyrhythm: Polyrhythm
    ) {
        dataStore.edit {
            it.put(polyrhythm.coerced())
            it.put(aids.coerced())
            val instrumentId = app.defaultInstrumentId
            if (instrumentId == null) it.remove(DEFAULT_INSTRUMENT_ID) else it[DEFAULT_INSTRUMENT_ID] = instrumentId
            if (songId == null) it.remove(METRONOME_SONG_ID) else it[METRONOME_SONG_ID] = songId
            it[A4_HZ] = app.a4Hz.coerceIn(A4_HZ_RANGE)
            it[NOTE_NAMING] = app.noteNaming.name
            val tunerKey = app.tunerKey
            if (tunerKey == null) it.remove(TUNER_KEY) else it[TUNER_KEY] = tunerKey.name
            it[SESSION_TUNER_ON] = app.isSessionTunerOn
            it[DEFAULT_SOUND] = app.defaultSound.name
            it[VOLUME] = app.volume.coerceIn(0f, 1f)
            it[ACCENT_COLOR] = app.accent.name
            it[STREAK_MIN_MINUTES] = app.streakMinMinutes
            it[LAST_TAB] = app.lastTab.name
            it[MINI_METRONOME_EXPANDED] = app.isMiniMetronomeExpanded
            it.putHomeIcon(app.homeIcon)
            it.put(app.reminder)
            it[METRONOME_BPM] = metronome.bpm
            it[METRONOME_BEATS] = metronome.beatsPerBar
            it[METRONOME_SUBDIVISION] = metronome.subdivision
            it[METRONOME_ACCENT_FIRST] = metronome.accentFirst
            it[METRONOME_RHYTHM] = metronome.rhythm.name
            it[METRONOME_ACCENTS] = encodeAccents(metronome.resolvedAccents())
            it[METRONOME_BEAT_UNIT] = metronome.beatUnit
            it[METRONOME_BPM_BASIS] = metronome.bpmBasis.name
        }
    }

    /** 기본 악기가 바뀌면 튜너 탭에서 직접 고른 조는 잊는다. */
    suspend fun setDefaultInstrumentId(id: String?) {
        dataStore.edit {
            if (it[DEFAULT_INSTRUMENT_ID] != id) it.remove(TUNER_KEY)
            if (id == null) it.remove(DEFAULT_INSTRUMENT_ID) else it[DEFAULT_INSTRUMENT_ID] = id
        }
    }

    suspend fun setA4Hz(hz: Int) = set(A4_HZ, hz.coerceIn(A4_HZ_RANGE))

    suspend fun setNoteNaming(naming: NoteNaming) = set(NOTE_NAMING, naming.name)

    suspend fun setTunerKey(key: InstrumentKey) = set(TUNER_KEY, key.name)

    /** 튜너 탭이 다시 악기의 조를 따르게 한다. */
    suspend fun clearTunerKey() {
        dataStore.edit { it.remove(TUNER_KEY) }
    }

    suspend fun setSessionTunerOn(isOn: Boolean) = set(SESSION_TUNER_ON, isOn)

    suspend fun setDefaultSound(sound: ClickSound) = set(DEFAULT_SOUND, sound.name)

    suspend fun setVolume(volume: Float) = set(VOLUME, volume.coerceIn(0f, 1f))

    suspend fun setAccent(accent: AccentColor) = set(ACCENT_COLOR, accent.name)

    suspend fun setStreakMinMinutes(minutes: Int) = set(STREAK_MIN_MINUTES, minutes)

    suspend fun setMiniMetronomeExpanded(isExpanded: Boolean) = set(MINI_METRONOME_EXPANDED, isExpanded)

    /** null이면 지금 레벨의 악기를 따라간다. */
    suspend fun setHomeIcon(icon: LevelIcon?) {
        dataStore.edit { it.putHomeIcon(icon) }
    }

    suspend fun updateReminder(change: (PracticeReminder) -> PracticeReminder) {
        dataStore.edit { it.put(change(it.toReminder())) }
    }

    /** 앱을 연 때와 알림을 보낸 때. 이 기기의 상태라 백업하지 않는다. */
    val reminderUsage: Flow<ReminderUsage> = preferences
        .map { ReminderUsage(lastOpenedAt = it[LAST_OPENED_AT], lastSentAt = it[REMINDER_SENT_AT]) }
        .distinctUntilChanged()

    suspend fun markOpened(at: Long) = set(LAST_OPENED_AT, at)

    suspend fun markReminderSent(at: Long) = set(REMINDER_SENT_AT, at)

    /** 저장 화면에서 연습 알림을 이미 권했는지. */
    suspend fun isReminderOffered(): Boolean = preferences.first()[REMINDER_OFFERED] == true

    suspend fun markReminderOffered() = set(REMINDER_OFFERED, true)

    /** 이미 본 첫 사용 안내. 이 기기의 상태라 백업하지 않는다. */
    val seenGuides: Flow<Set<Guide>> = preferences
        .map { stored -> Guide.entries.filter { it.name in stored[SEEN_GUIDES].orEmpty() }.toSet() }
        .distinctUntilChanged()

    suspend fun markGuideSeen(guide: Guide) {
        dataStore.edit { it[SEEN_GUIDES] = it[SEEN_GUIDES].orEmpty() + guide.name }
    }

    suspend fun resetGuides() {
        dataStore.edit { it.remove(SEEN_GUIDES) }
    }

    suspend fun setLastTab(tab: AppTab) = set(LAST_TAB, tab.name)

    suspend fun isDefaultDataInitialized(): Boolean = preferences.first()[DEFAULT_DATA_INITIALIZED] == true

    suspend fun markDefaultDataInitialized() = set(DEFAULT_DATA_INITIALIZED, true)

    suspend fun isNotificationPermissionAsked(): Boolean = preferences.first()[NOTIFICATION_PERMISSION_ASKED] == true

    suspend fun markNotificationPermissionAsked() = set(NOTIFICATION_PERMISSION_ASKED, true)

    private suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }

    private fun MutablePreferences.putHomeIcon(icon: LevelIcon?) {
        if (icon == null) remove(HOME_ICON) else this[HOME_ICON] = icon.name
    }

    private fun MutablePreferences.put(reminder: PracticeReminder) {
        this[REMINDER_ON] = reminder.isOn
        val time = reminder.time
        if (time == null) remove(REMINDER_TIME) else this[REMINDER_TIME] = time.toSecondOfDay() / 60
        this[REMINDER_DAYS] = reminder.days.sorted().joinToString("") { it.value.toString() }
    }

    private fun Preferences.toReminder(): PracticeReminder {
        val defaults = PracticeReminder()
        return PracticeReminder(
            isOn = this[REMINDER_ON] ?: defaults.isOn,
            time = reminderTime(this[REMINDER_TIME]),
            days = reminderDays(this[REMINDER_DAYS].orEmpty().map { it.digitToIntOrNull() ?: 0 })
        )
    }

    private fun MutablePreferences.put(aids: PracticeAids) {
        this[COUNT_IN_BARS] = aids.countInBars
        this[TRAINER_ON] = aids.trainer.isOn
        this[TRAINER_START] = aids.trainer.startBpm
        this[TRAINER_TARGET] = aids.trainer.targetBpm
        this[TRAINER_STEP] = aids.trainer.step
        this[TRAINER_BARS] = aids.trainer.everyBars
        this[SECTION_LOOP] = aids.loopSections
    }

    private fun MutablePreferences.put(polyrhythm: Polyrhythm) {
        this[POLY_SELECTED] = polyrhythm.isSelected
        this[POLY_BPM] = polyrhythm.bpm
        put(POLY_UPPER, polyrhythm.upper)
        put(POLY_LOWER, polyrhythm.lower)
    }

    private fun MutablePreferences.put(keys: PolyrhythmLineKeys, line: PolyrhythmLine) {
        this[keys.count] = line.count
        this[keys.sound] = line.sound.name
        this[keys.volume] = line.volume
        this[keys.isOn] = line.isOn
    }

    private fun Preferences.toPolyrhythm(): Polyrhythm {
        val defaults = Polyrhythm()
        return Polyrhythm(
            isSelected = this[POLY_SELECTED] ?: defaults.isSelected,
            bpm = this[POLY_BPM] ?: defaults.bpm,
            upper = toPolyrhythmLine(POLY_UPPER, defaults.upper),
            lower = toPolyrhythmLine(POLY_LOWER, defaults.lower)
        ).coerced()
    }

    private fun Preferences.toPolyrhythmLine(keys: PolyrhythmLineKeys, defaults: PolyrhythmLine) = PolyrhythmLine(
        count = this[keys.count] ?: defaults.count,
        sound = enumOr(this[keys.sound], defaults.sound),
        volume = this[keys.volume] ?: defaults.volume,
        isOn = this[keys.isOn] ?: defaults.isOn
    )

    private class PolyrhythmLineKeys(prefix: String) {
        val count = intPreferencesKey("${prefix}_count")
        val sound = stringPreferencesKey("${prefix}_sound")
        val volume = floatPreferencesKey("${prefix}_volume")
        val isOn = booleanPreferencesKey("${prefix}_on")
    }

    private fun Preferences.toPracticeAids(): PracticeAids {
        val defaults = TempoTrainer()
        return PracticeAids(
            countInBars = this[COUNT_IN_BARS] ?: 0,
            trainer = TempoTrainer(
                isOn = this[TRAINER_ON] ?: defaults.isOn,
                startBpm = this[TRAINER_START] ?: defaults.startBpm,
                targetBpm = this[TRAINER_TARGET] ?: defaults.targetBpm,
                step = this[TRAINER_STEP] ?: defaults.step,
                everyBars = this[TRAINER_BARS] ?: defaults.everyBars
            ),
            loopSections = this[SECTION_LOOP] ?: true
        ).coerced()
    }

    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            defaultInstrumentId = this[DEFAULT_INSTRUMENT_ID],
            a4Hz = this[A4_HZ]?.coerceIn(A4_HZ_RANGE) ?: defaults.a4Hz,
            noteNaming = enumOr(this[NOTE_NAMING], defaults.noteNaming),
            tunerKey = InstrumentKey.entries.firstOrNull { it.name == this[TUNER_KEY] },
            isSessionTunerOn = this[SESSION_TUNER_ON] ?: defaults.isSessionTunerOn,
            defaultSound = enumOr(this[DEFAULT_SOUND], defaults.defaultSound),
            volume = this[VOLUME] ?: defaults.volume,
            accent = enumOr(this[ACCENT_COLOR], defaults.accent),
            streakMinMinutes = this[STREAK_MIN_MINUTES] ?: defaults.streakMinMinutes,
            lastTab = enumOr(this[LAST_TAB], defaults.lastTab),
            isMiniMetronomeExpanded = this[MINI_METRONOME_EXPANDED] ?: defaults.isMiniMetronomeExpanded,
            homeIcon = LevelIcon.entries.firstOrNull { it.name == this[HOME_ICON] },
            reminder = toReminder()
        )
    }

    private fun Preferences.toMetronome(): MetronomeSettings {
        val defaults = MetronomeSettings()
        val app = toSettings()
        val beats = this[METRONOME_BEATS] ?: defaults.beatsPerBar
        return MetronomeSettings(
            bpm = this[METRONOME_BPM] ?: defaults.bpm,
            beatsPerBar = beats,
            rhythm = Rhythm.of(this[METRONOME_RHYTHM], this[METRONOME_SUBDIVISION] ?: 1),
            accents = decodeAccents(this[METRONOME_ACCENTS])
                ?: legacyAccents(beats, this[METRONOME_ACCENT_FIRST] ?: true),
            sound = app.defaultSound,
            volume = app.volume,
            beatUnit = this[METRONOME_BEAT_UNIT] ?: defaults.beatUnit,
            bpmBasis = enumOr(this[METRONOME_BPM_BASIS], defaults.bpmBasis)
        ).coerced()
    }

    // 알 수 없는 값(이전 버전, 손상)은 기본값으로 읽는다.
    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private companion object {
        val DEFAULT_INSTRUMENT_ID = stringPreferencesKey("default_instrument_id")
        val A4_HZ = intPreferencesKey("a4_hz")
        val NOTE_NAMING = stringPreferencesKey("note_naming")
        val TUNER_KEY = stringPreferencesKey("tuner_key")
        val SESSION_TUNER_ON = booleanPreferencesKey("session_tuner_on")
        val DEFAULT_SOUND = stringPreferencesKey("default_sound")
        val VOLUME = floatPreferencesKey("volume")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val STREAK_MIN_MINUTES = intPreferencesKey("streak_min_minutes")
        val LAST_TAB = stringPreferencesKey("last_tab")
        val MINI_METRONOME_EXPANDED = booleanPreferencesKey("mini_metronome_expanded")
        val HOME_ICON = stringPreferencesKey("home_icon")
        val REMINDER_ON = booleanPreferencesKey("reminder_on")
        val REMINDER_TIME = intPreferencesKey("reminder_time")
        val REMINDER_DAYS = stringPreferencesKey("reminder_days")
        val REMINDER_SENT_AT = longPreferencesKey("reminder_sent_at")
        val SEEN_GUIDES = stringSetPreferencesKey("seen_guides")
        val REMINDER_OFFERED = booleanPreferencesKey("reminder_offered")
        val LAST_OPENED_AT = longPreferencesKey("last_opened_at")
        val METRONOME_BPM = intPreferencesKey("metronome_bpm")
        val METRONOME_BEATS = intPreferencesKey("metronome_beats_per_bar")
        val METRONOME_SUBDIVISION = intPreferencesKey("metronome_subdivision")
        val METRONOME_ACCENT_FIRST = booleanPreferencesKey("metronome_accent_first")
        val METRONOME_RHYTHM = stringPreferencesKey("metronome_rhythm")
        val METRONOME_ACCENTS = stringPreferencesKey("metronome_accents")
        val METRONOME_BEAT_UNIT = intPreferencesKey("metronome_beat_unit")
        val METRONOME_BPM_BASIS = stringPreferencesKey("metronome_bpm_basis")
        val COUNT_IN_BARS = intPreferencesKey("count_in_bars")
        val TRAINER_ON = booleanPreferencesKey("tempo_trainer_on")
        val TRAINER_START = intPreferencesKey("tempo_trainer_start_bpm")
        val TRAINER_TARGET = intPreferencesKey("tempo_trainer_target_bpm")
        val TRAINER_STEP = intPreferencesKey("tempo_trainer_step")
        val TRAINER_BARS = intPreferencesKey("tempo_trainer_every_bars")
        val SECTION_LOOP = booleanPreferencesKey("section_loop")
        val POLY_SELECTED = booleanPreferencesKey("polyrhythm_selected")
        val POLY_BPM = intPreferencesKey("polyrhythm_bpm")
        val POLY_UPPER = PolyrhythmLineKeys("polyrhythm_upper")
        val POLY_LOWER = PolyrhythmLineKeys("polyrhythm_lower")
        val METRONOME_SONG_ID = stringPreferencesKey("metronome_song_id")
        val NOTIFICATION_PERMISSION_ASKED = booleanPreferencesKey("notification_permission_asked")
        val DEFAULT_DATA_INITIALIZED = booleanPreferencesKey("default_data_initialized")
    }
}
