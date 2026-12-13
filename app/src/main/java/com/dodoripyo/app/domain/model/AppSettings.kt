package com.dodoripyo.app.domain.model

/** 앱 설정. 기본값은 여기 한 곳에만 둔다. */
data class AppSettings(
    val defaultInstrumentId: String? = null,
    val a4Hz: Int = 440,
    val noteNaming: NoteNaming = NoteNaming.LETTER,
    val defaultSound: ClickSound = ClickSound.CLICK,
    val volume: Float = 1f,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val streakMinMinutes: Int = 10,
    val lastTab: AppTab = AppTab.LOG
)

// DataStore에는 이름 문자열로 저장된다.

/** LETTER = C D E, SOLFEGE = 도레미 */
enum class NoteNaming { LETTER, SOLFEGE }

enum class ClickSound { CLICK, WOOD, ELECTRONIC, COWBELL }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class AppTab { LOG, METRONOME, SONGS, TUNER }
