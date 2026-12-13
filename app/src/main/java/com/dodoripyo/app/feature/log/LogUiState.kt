package com.dodoripyo.app.feature.log

import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.RecentSession
import com.dodoripyo.app.domain.model.Routine

data class LogUiState(
    val isLoading: Boolean = true,
    val instruments: List<Instrument> = emptyList(),
    /** 칩에서 직접 고른 악기. 없으면 루틴의 악기나 기본 악기를 쓴다. */
    val pickedId: String? = null,
    val defaultId: String? = null,
    val routines: List<Routine> = emptyList(),
    val hasActiveSession: Boolean = false,
    val recent: RecentSession? = null,
    /** 최근 기록의 악기 이름. 보관한 악기도 보여 준다. */
    val recentInstrumentName: String = ""
) {
    val selectedId: String? get() = pickedId?.takeIf { id -> instruments.any { it.id == id } } ?: defaultId

    fun instrumentFor(routine: Routine): String? =
        pickedId ?: routine.instrumentId?.takeIf { id -> instruments.any { it.id == id } } ?: defaultId
}

sealed interface LogEffect {
    data object OpenSession : LogEffect
}
