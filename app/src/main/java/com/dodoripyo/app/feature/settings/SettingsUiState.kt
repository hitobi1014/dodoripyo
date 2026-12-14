package com.dodoripyo.app.feature.settings

import com.dodoripyo.app.domain.model.AppSettings
import com.dodoripyo.app.domain.model.Instrument

data class SettingsUiState(
    val instruments: List<Instrument> = emptyList(),
    val defaultInstrumentId: String? = null,
    val settings: AppSettings = AppSettings(),
    val isExporting: Boolean = false
)

/** 연속 연습일 기준으로 고를 수 있는 분. */
val STREAK_MINUTE_OPTIONS = listOf(5, 10, 15, 20, 30, 60)
