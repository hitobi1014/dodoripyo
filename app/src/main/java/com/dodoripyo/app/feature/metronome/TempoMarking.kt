package com.dodoripyo.app.feature.metronome

import androidx.annotation.StringRes
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.MetronomeSettings

/**
 * BPM에 해당하는 빠르기말. [minBpm] 이상이면 해당한다.
 * 빠르기말을 직접 고르면 [typicalBpm]으로 맞춘다. 책마다 값이 달라 범위의 가운데쯤으로 잡았다.
 */
enum class TempoMarking(
    val minBpm: Int,
    val typicalBpm: Int,
    @param:StringRes val labelRes: Int,
    @param:StringRes val originalRes: Int
) {
    LARGO(MetronomeSettings.MIN_BPM, 50, R.string.tempo_largo, R.string.tempo_largo_original),
    LARGHETTO(60, 63, R.string.tempo_larghetto, R.string.tempo_larghetto_original),
    ADAGIO(66, 70, R.string.tempo_adagio, R.string.tempo_adagio_original),
    ANDANTE(76, 92, R.string.tempo_andante, R.string.tempo_andante_original),
    MODERATO(108, 114, R.string.tempo_moderato, R.string.tempo_moderato_original),
    ALLEGRO(120, 144, R.string.tempo_allegro, R.string.tempo_allegro_original),
    PRESTO(168, 184, R.string.tempo_presto, R.string.tempo_presto_original),
    PRESTISSIMO(200, 208, R.string.tempo_prestissimo, R.string.tempo_prestissimo_original);

    val maxBpm: Int get() = entries.getOrNull(ordinal + 1)?.let { it.minBpm - 1 } ?: MetronomeSettings.MAX_BPM

    companion object {
        fun of(bpm: Int): TempoMarking = entries.lastOrNull { bpm >= it.minBpm } ?: LARGO
    }
}
