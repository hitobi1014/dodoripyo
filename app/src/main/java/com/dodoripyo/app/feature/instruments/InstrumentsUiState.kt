package com.dodoripyo.app.feature.instruments

import com.dodoripyo.app.domain.model.Instrument
import com.dodoripyo.app.domain.model.InstrumentUsage

data class InstrumentsUiState(
    val isLoading: Boolean = true,
    val instruments: List<Instrument> = emptyList(),
    val archived: List<Instrument> = emptyList(),
    val defaultInstrumentId: String? = null,
    /** 삭제할지 묻는 중인 악기. */
    val deleting: InstrumentDeletion? = null
)

data class InstrumentDeletion(val instrument: Instrument, val usage: InstrumentUsage)
