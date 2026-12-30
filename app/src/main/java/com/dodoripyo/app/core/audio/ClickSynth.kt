package com.dodoripyo.app.core.audio

import com.dodoripyo.app.domain.model.ClickSound
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** 메트로놈 소리를 미리 합성한다. 재생 중에는 만들어 둔 배열을 섞기만 한다. 외부 음원은 쓰지 않는다. */
object ClickSynth {
    private const val FADE_MS = 2
    private const val NOISE_SEED = 7
    private const val PREVIEW_INTERVAL_MS = 350
    private const val PREVIEW_HITS = 4

    /** 기준 높이의 [ratio]배로 울리는 성분. [decay]가 클수록 빨리 사라진다. */
    private class Partial(val ratio: Double, val gain: Double, val decay: Double)

    /** [centerHz] 근처만 남긴 잡음. [q]가 클수록 좁다. */
    private class Noise(val centerHz: Double, val q: Double, val gain: Double, val decay: Double)

    private class Recipe(
        val durationMs: Int,
        val baseHz: Double = 0.0,
        val partials: List<Partial> = emptyList(),
        val noise: Noise? = null,
        /** 강박은 이만큼 높게 낸다. */
        val accentPitch: Double = 1.5,
        val attackMs: Double = 0.0
    )

    private fun recipeOf(sound: ClickSound) = when (sound) {
        ClickSound.CLICK -> Recipe(30, 1500.0, listOf(Partial(1.0, 1.0, 150.0)))

        ClickSound.WOOD -> Recipe(40, 800.0, listOf(Partial(1.0, 1.0, 110.0), Partial(2.7, 0.5, 110.0)))

        ClickSound.ELECTRONIC -> Recipe(50, 1000.0, listOf(Partial(1.0, 1.0, 8.0)))

        // 음정이 어긋난 두 음이 함께 울려야 쇳소리가 난다.
        ClickSound.COWBELL -> Recipe(
            durationMs = 160,
            baseHz = 560.0,
            partials = listOf(
                Partial(1.0, 0.8, 24.0),
                Partial(1.48, 1.0, 22.0),
                Partial(3.0, 0.35, 50.0),
                Partial(4.44, 0.35, 60.0)
            ),
            accentPitch = 1.3
        )

        ClickSound.CLAVES -> Recipe(
            durationMs = 70,
            baseHz = 2500.0,
            partials = listOf(Partial(1.0, 1.0, 75.0), Partial(2.76, 0.2, 200.0)),
            accentPitch = 1.25
        )

        ClickSound.RIMSHOT -> Recipe(
            durationMs = 70,
            baseHz = 480.0,
            partials = listOf(Partial(1.0, 0.7, 80.0), Partial(1.62, 0.5, 95.0)),
            noise = Noise(centerHz = 3500.0, q = 0.8, gain = 1.0, decay = 130.0),
            accentPitch = 1.3
        )

        ClickSound.HIHAT -> Recipe(60, noise = Noise(centerHz = 6500.0, q = 0.9, gain = 1.0, decay = 80.0))

        ClickSound.SHAKER -> Recipe(
            durationMs = 90,
            noise = Noise(centerHz = 3800.0, q = 1.4, gain = 1.0, decay = 45.0),
            attackMs = 3.0
        )

        ClickSound.TRIANGLE -> Recipe(
            durationMs = 220,
            baseHz = 2600.0,
            partials = listOf(
                Partial(1.0, 1.0, 15.0),
                Partial(1.62, 0.6, 18.0),
                Partial(2.47, 0.4, 25.0),
                Partial(3.3, 0.2, 35.0)
            ),
            accentPitch = 1.2
        )

        ClickSound.MARIMBA -> Recipe(
            durationMs = 180,
            baseHz = 523.25,
            partials = listOf(Partial(1.0, 1.0, 24.0), Partial(4.0, 0.3, 70.0), Partial(9.2, 0.08, 180.0))
        )
    }

    fun create(sound: ClickSound, level: ClickLevel, sampleRate: Int): ShortArray {
        val recipe = recipeOf(sound)
        val amplitude = when (level) {
            ClickLevel.ACCENT -> 0.9
            ClickLevel.BEAT -> 0.7
            ClickLevel.SUBDIVISION -> 0.35
        }
        val wave = waveOf(recipe, if (level == ClickLevel.ACCENT) recipe.accentPitch else 1.0, sampleRate)
        // 소리마다 재료가 달라 가장 큰 값을 맞춰야 크기가 고르다.
        val scale = amplitude * Short.MAX_VALUE / wave.maxOf { abs(it) }
        return ShortArray(wave.size) { (wave[it] * scale).toInt().toShort() }
    }

    /** 고르기 전에 들어 볼 소리. 강박 한 번 뒤에 보통 박이 이어진다. */
    fun createPreview(sound: ClickSound, sampleRate: Int): ShortArray {
        val interval = sampleRate * PREVIEW_INTERVAL_MS / 1000
        val preview = ShortArray(interval * PREVIEW_HITS)
        create(sound, ClickLevel.ACCENT, sampleRate).copyInto(preview)
        val beat = create(sound, ClickLevel.BEAT, sampleRate)
        for (hit in 1 until PREVIEW_HITS) beat.copyInto(preview, hit * interval)
        return preview
    }

    private fun waveOf(recipe: Recipe, pitch: Double, sampleRate: Int): DoubleArray {
        val length = sampleRate * recipe.durationMs / 1000
        val wave = DoubleArray(length)
        recipe.partials.forEach { partial ->
            val step = 2 * PI * recipe.baseHz * pitch * partial.ratio / sampleRate
            for (i in wave.indices) wave[i] += partial.gain * sin(step * i) * exp(-partial.decay * i / sampleRate)
        }
        recipe.noise?.let { addNoise(wave, it, pitch, sampleRate) }
        val fade = sampleRate * FADE_MS / 1000
        val attack = recipe.attackMs * sampleRate / 1000
        for (i in wave.indices) {
            // 끝이 뚝 끊기며 나는 잡음을 막는다.
            wave[i] *= min(1.0, (length - 1 - i).toDouble() / fade)
            if (i < attack) wave[i] *= i / attack
        }
        return wave
    }

    // 2차 대역 통과 필터. 들을 때마다 같은 소리가 나게 난수 씨앗을 고정한다.
    private fun addNoise(wave: DoubleArray, noise: Noise, pitch: Double, sampleRate: Int) {
        val random = Random(NOISE_SEED)
        val omega = 2 * PI * noise.centerHz * pitch / sampleRate
        val alpha = sin(omega) / (2 * noise.q)
        val a0 = 1 + alpha
        var x1 = 0.0
        var x2 = 0.0
        var y1 = 0.0
        var y2 = 0.0
        for (i in wave.indices) {
            val x = random.nextDouble(-1.0, 1.0)
            val y = (alpha * (x - x2) + 2 * cos(omega) * y1 - (1 - alpha) * y2) / a0
            x2 = x1
            x1 = x
            y2 = y1
            y1 = y
            wave[i] += noise.gain * y * exp(-noise.decay * i / sampleRate)
        }
    }
}
