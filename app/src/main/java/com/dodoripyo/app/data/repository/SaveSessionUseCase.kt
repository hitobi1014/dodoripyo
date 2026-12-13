package com.dodoripyo.app.data.repository

import com.dodoripyo.app.domain.model.LevelUp
import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.model.SessionSavedResult
import com.dodoripyo.app.domain.progress.AchievementStats
import com.dodoripyo.app.domain.progress.LevelCalculator
import com.dodoripyo.app.domain.progress.StreakCalculator
import com.dodoripyo.app.domain.progress.XpCalculator
import com.dodoripyo.app.domain.progress.toSessionRecord
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** 진행 중 세션을 저장하고, 저장 전후의 기록을 비교해 얻은 것을 알려 준다. */
class SaveSessionUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val historyRepository: HistoryRepository,
    private val achievementRepository: AchievementRepository,
    private val instrumentRepository: InstrumentRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock
) {
    /** 진행 중 세션이 없으면 null. */
    suspend operator fun invoke(memo: String, applyToRoutine: Boolean): SessionSavedResult? {
        val session = sessionRepository.observeActive().first() ?: return null
        val before = historyRepository.observeRecords().first()
        val now = clock.millis()
        sessionRepository.finish(now = now, memo = memo, applyToRoutine = applyToRoutine)
        val after = historyRepository.observeRecords().first()

        val sessions = after.map { it.toSessionRecord() }
        val minMinutes = settingsRepository.settings.first().streakMinMinutes
        val achievements = achievementRepository.award(
            AchievementStats(
                sessionCount = sessions.size,
                totalSeconds = sessions.sumOf { it.activeSeconds.toLong() },
                streakDays = StreakCalculator(clock).streak(sessions, minMinutes)
            ),
            now
        )
        val instrumentName = (
            instrumentRepository.observeInstruments().first() +
                instrumentRepository.observeArchivedInstruments().first()
            ).firstOrNull { it.id == session.instrumentId }?.name
        return SessionSavedResult(
            gainedXp = totalXp(after) - totalXp(before),
            levelUps = listOfNotNull(
                levelUp(null, totalXp(before), totalXp(after)),
                instrumentName?.let {
                    levelUp(it, instrumentXp(before, session.instrumentId), instrumentXp(after, session.instrumentId))
                }
            ),
            newAchievements = achievements
        )
    }

    private fun totalXp(records: List<PracticeRecord>) = XpCalculator.totalXp(records.map { it.toSessionRecord() })

    private fun instrumentXp(records: List<PracticeRecord>, instrumentId: String) =
        XpCalculator.instrumentXp(records.map { it.toSessionRecord() }, instrumentId)

    private fun levelUp(instrumentName: String?, beforeXp: Int, afterXp: Int): LevelUp? {
        val from = LevelCalculator.progress(beforeXp).level
        val progress = LevelCalculator.progress(afterXp)
        return if (progress.level > from) LevelUp(instrumentName, from, progress) else null
    }
}
