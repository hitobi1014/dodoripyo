package com.dodoripyo.app.feature.instruments

import com.dodoripyo.app.domain.model.Instrument

data class InstrumentsUiState(
    val isLoading: Boolean = true,
    val instruments: List<Instrument> = emptyList(),
    val archived: List<Instrument> = emptyList(),
    val defaultInstrumentId: String? = null
)
