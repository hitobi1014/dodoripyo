package com.dodoripyo.app.feature.session

import com.dodoripyo.app.core.audio.ClickMask
import com.dodoripyo.app.core.audio.NoteMapper
import com.dodoripyo.app.core.audio.SteadyPitch
import com.dodoripyo.app.core.audio.TunerEngine
import com.dodoripyo.app.core.audio.inTuneCounts
import com.dodoripyo.app.core.audio.steady
import com.dodoripyo.app.core.designsystem.MicPermission
import com.dodoripyo.app.core.designsystem.PitchReading
import com.dodoripyo.app.core.designsystem.micPermissionAfterRequest
import com.dodoripyo.app.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * 연습 화면의 튜너. [SessionViewModel]이 갖고 화면에 건넨다.
 * 켜 두었고 연습이 가고 있는 화면이 보이는 동안에만 마이크를 연다.
 */
internal class SessionTuner(
    private val scope: CoroutineScope,
    private val engine: TunerEngine,
    private val settingsRepository: SettingsRepository,
    clickCount: Flow<Long>
) {
    private val permission = MutableStateFlow(MicPermission.UNKNOWN)
    private var isVisible = false
    private val mask = ClickMask()

    private val pitch = combine(
        engine.reading,
        settingsRepository.settings.map { it.a4Hz }.distinctUntilChanged()
    ) { reading, a4Hz ->
        reading?.let { SteadyPitch(it.frequency, NoteMapper.map(it.frequency, a4Hz.toDouble())) }
    }.steady(mask)

    private val reading = combine(
        pitch,
        pitch.map { heard -> heard?.takeUnless { it.isFading }?.note }.inTuneCounts(),
        settingsRepository.settings.map { it.noteNaming }.distinctUntilChanged()
    ) { heard, count, naming ->
        PitchReading(heard?.frequency, heard?.note, naming, count, heard?.isFading == true)
    }

    val state: Flow<SessionTunerState> = combine(
        settingsRepository.settings.map { it.isSessionTunerOn }.distinctUntilChanged(),
        permission,
        engine.failed,
        reading,
        ::SessionTunerState
    )

    init {
        scope.launch {
            // 처음 값은 지난 재생의 것이다.
            clickCount.drop(1).collect { mask.onClick(System.nanoTime() / NANOS_PER_MS) }
        }
    }

    fun onToggle(isOn: Boolean) {
        scope.launch { settingsRepository.setSessionTunerOn(isOn) }
    }

    /** 튜너를 켠 연습 화면이 보이기 시작했거나 연습을 이어 간다. */
    fun onScreenStart(granted: Boolean, shouldExplain: Boolean) {
        isVisible = true
        when {
            granted -> {
                permission.value = MicPermission.GRANTED
                engine.start(this)
            }

            shouldExplain -> permission.value = MicPermission.DENIED

            // 다시 묻지 않음으로 막혔는지는 물어본 뒤에야 안다.
            permission.value != MicPermission.BLOCKED -> permission.value = MicPermission.UNKNOWN
        }
    }

    fun onScreenStop() {
        isVisible = false
        engine.stop(this)
    }

    fun onPermissionResult(granted: Boolean, shouldExplain: Boolean) {
        permission.value = micPermissionAfterRequest(granted, shouldExplain)
        if (granted && isVisible) engine.start(this)
    }

    fun onRetry() {
        if (isVisible) engine.start(this)
    }

    private companion object {
        const val NANOS_PER_MS = 1_000_000L
    }
}
