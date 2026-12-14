package com.dodoripyo.app.core.designsystem

import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.ClickSound

/** 화면에서 고를 수 있는 클릭 소리와 이름. 카우벨은 아직 고를 수 없다. */
val SOUND_LABELS = listOf(
    ClickSound.CLICK to R.string.metronome_sound_click,
    ClickSound.WOOD to R.string.metronome_sound_wood,
    ClickSound.ELECTRONIC to R.string.metronome_sound_beep
)
