package com.dodoripyo.app.feature.profile

import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.progress.Orchestra
import com.dodoripyo.app.domain.progress.OrchestraCalculator
import com.dodoripyo.app.domain.progress.toSessionRecord
import java.time.Clock
import java.time.LocalDate

data class OrchestraUiState(
    val today: LocalDate = LocalDate.MIN,
    /** 기록을 읽기 전에는 null이다. */
    val orchestra: Orchestra? = null
)

fun orchestraUiState(records: List<PracticeRecord>, clock: Clock) = OrchestraUiState(
    today = LocalDate.now(clock),
    orchestra = OrchestraCalculator(clock.zone).orchestra(records.map { it.toSessionRecord() })
)
