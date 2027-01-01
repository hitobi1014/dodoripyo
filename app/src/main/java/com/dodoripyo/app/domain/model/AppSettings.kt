package com.dodoripyo.app.domain.model

import com.dodoripyo.app.domain.progress.LevelIcon

/** 고를 수 있는 기준음 A4(Hz). */
val A4_HZ_RANGE = 430..450

/** 앱 설정. 기본값은 여기 한 곳에만 둔다. */
data class AppSettings(
    val defaultInstrumentId: String? = null,
    val a4Hz: Int = 440,
    val noteNaming: NoteNaming = NoteNaming.LETTER,
    /** 튜너 탭에서 직접 고른 악기의 조. null이면 연습 중인 악기나 기본 악기를 따라간다. */
    val tunerKey: InstrumentKey? = null,
    /** 연습 화면의 튜너를 켜 두었는지. */
    val isSessionTunerOn: Boolean = false,
    val defaultSound: ClickSound = ClickSound.CLICK,
    val volume: Float = 1f,
    val accent: AccentColor = AccentColor.MINT,
    val streakMinMinutes: Int = 10,
    val lastTab: AppTab = AppTab.LOG,
    /** 연습 화면을 열 때 미니 메트로놈을 펼쳐 둘지. */
    val isMiniMetronomeExpanded: Boolean = true,
    /** 홈에 세워 둔 악기. null이면 지금 레벨의 악기를 따라간다. */
    val homeIcon: LevelIcon? = null,
    val reminder: PracticeReminder = PracticeReminder()
)

// DataStore에는 이름 문자열로 저장된다.

/** LETTER = C D E, SOLFEGE = 도레미 */
enum class NoteNaming { LETTER, SOLFEGE }

/** 메트로놈 소리. DB와 백업에도 이름으로 남으므로 이름을 바꾸거나 지우지 않는다. */
enum class ClickSound { CLICK, WOOD, ELECTRONIC, COWBELL, CLAVES, RIMSHOT, HIHAT, SHAKER, TRIANGLE, MARIMBA }

/** 화면의 강조 색. 실제 색 값은 core/designsystem에 있다. */
enum class AccentColor { MINT, VIOLET, CYAN, LIME, CORAL, AMBER }

enum class AppTab { LOG, METRONOME, SONGS, TUNER }
