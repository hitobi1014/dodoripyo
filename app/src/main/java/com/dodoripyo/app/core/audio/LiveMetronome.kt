package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.MetronomeSettings
import com.dodoripyo.app.domain.model.Polyrhythm

/** 재생 중에 화면이 바꾸고 오디오 스레드가 읽는 값. 읽는 쪽에 락이 없도록 값마다 통째로 갈아 끼운다. */
class LiveMetronome {
    @Volatile
    var settings = MetronomeSettings()

    @Volatile
    var isTrainerActive = false

    /** 구간 재생이 꺼져 있으면 null. */
    @Volatile
    var sections: SectionPlan? = null

    @Volatile
    var loopSections = true

    @Volatile
    var polyrhythm = Polyrhythm()
}
