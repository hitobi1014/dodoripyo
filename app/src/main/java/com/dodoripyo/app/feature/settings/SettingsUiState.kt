package com.dodoripyo.app.feature.settings

import com.dodoripyo.app.domain.model.AppSettings
import com.dodoripyo.app.domain.model.Instrument

data class SettingsUiState(
    val instruments: List<Instrument> = emptyList(),
    val defaultInstrumentId: String? = null,
    val settings: AppSettings = AppSettings(),
    val backup: BackupUiState = BackupUiState()
)

data class BackupUiState(
    val isExporting: Boolean = false,
    /** 고른 파일을 읽는 중. */
    val isReading: Boolean = false,
    val isImporting: Boolean = false,
    /** 값이 있으면 가져오기 확인 창을 띄운다. */
    val confirm: BackupSummary? = null
) {
    val isBusy: Boolean get() = isExporting || isReading || isImporting || confirm != null
}

data class BackupSummary(val exportedAt: Long, val sessionCount: Int, val songCount: Int)

/** 연속 연습일 기준으로 고를 수 있는 분. */
val STREAK_MINUTE_OPTIONS = listOf(5, 10, 15, 20, 30, 60)
