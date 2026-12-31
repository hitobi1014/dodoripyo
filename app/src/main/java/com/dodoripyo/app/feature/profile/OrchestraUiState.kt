package com.dodoripyo.app.feature.profile

import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.progress.LevelCalculator
import com.dodoripyo.app.domain.progress.LevelIcon
import com.dodoripyo.app.domain.progress.Orchestra
import com.dodoripyo.app.domain.progress.OrchestraCalculator
import com.dodoripyo.app.domain.progress.XpCalculator
import com.dodoripyo.app.domain.progress.homeIcon
import com.dodoripyo.app.domain.progress.toSessionRecord
import java.time.Clock
import java.time.LocalDate

data class OrchestraUiState(
    val today: LocalDate = LocalDate.MIN,
    /** 기록을 읽기 전에는 null이다. */
    val orchestra: Orchestra? = null,
    /** 지금 홈에 서 있는 악기. */
    val homeIcon: LevelIcon = LevelIcon.TRIANGLE,
    /** 직접 골라 세웠으면 true, 지금 레벨의 악기를 따라가는 중이면 false다. */
    val isHomeChosen: Boolean = false
)

fun orchestraUiState(records: List<PracticeRecord>, chosenIcon: LevelIcon?, clock: Clock): OrchestraUiState {
    val sessions = records.map { it.toSessionRecord() }
    val icon = homeIcon(chosenIcon, LevelCalculator.progress(XpCalculator.totalXp(sessions)).level)
    return OrchestraUiState(
        today = LocalDate.now(clock),
        orchestra = OrchestraCalculator(clock.zone).orchestra(sessions),
        homeIcon = icon,
        isHomeChosen = icon == chosenIcon
    )
}
