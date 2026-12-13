package com.dodoripyo.app.feature.library

import com.dodoripyo.app.domain.model.Instrument

data class RoutinesUiState(
    val isLoading: Boolean = true,
    val sections: List<RoutineSection> = emptyList(),
    val instruments: List<Instrument> = emptyList(),
    val defaultInstrumentId: String? = null,
    val hasActiveSession: Boolean = false
)

sealed interface RoutinesEffect {
    data object OpenSession : RoutinesEffect
}
