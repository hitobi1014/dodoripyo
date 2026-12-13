package com.dodoripyo.app.feature.metronome

import androidx.annotation.StringRes
import com.dodoripyo.app.R

/** BPM에 해당하는 빠르기말. [minBpm] 이상이면 해당한다. */
enum class TempoMarking(val minBpm: Int, @param:StringRes val labelRes: Int) {
    LARGO(0, R.string.tempo_largo),
    LARGHETTO(60, R.string.tempo_larghetto),
    ADAGIO(66, R.string.tempo_adagio),
    ANDANTE(76, R.string.tempo_andante),
    MODERATO(108, R.string.tempo_moderato),
    ALLEGRO(120, R.string.tempo_allegro),
    PRESTO(168, R.string.tempo_presto),
    PRESTISSIMO(200, R.string.tempo_prestissimo);

    companion object {
        fun of(bpm: Int): TempoMarking = entries.last { bpm >= it.minBpm }
    }
}
