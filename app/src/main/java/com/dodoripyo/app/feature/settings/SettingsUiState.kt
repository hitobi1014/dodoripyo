package com.dodoripyo.app.feature.settings

import com.dodoripyo.app.domain.model.Instrument

data class SettingsUiState(val instruments: List<Instrument> = emptyList(), val defaultInstrumentId: String? = null)
