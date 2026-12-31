package com.dodoripyo.app.data.repository

import com.dodoripyo.app.domain.model.LevelUp
import com.dodoripyo.app.domain.model.ManualEntry
import com.dodoripyo.app.domain.model.PracticeRecord
import com.dodoripyo.app.domain.model.PracticeReminder
import com.dodoripyo.app.domain.model.SessionSavedResult
import com.dodoripyo.app.domain.progress.AchievementStats
import com.dodoripyo.app.domain.progress.LevelCalculator
import com.dodoripyo.app.domain.progress.ManualEntryError
import com.dodoripyo.app.domain.progress.ReminderCalculator
import com.dodoripyo.app.domain.progress.StreakCalculator
import com.dodoripyo.app.domain.progress.XpCalculator
import com.dodoripyo.app.domain.progress.canOfferHome
import com.dodoripyo.app.domain.progress.canOfferReminder
import com.dodoripyo.app.domain.progress.checkManualEntry
import com.dodoripyo.app.domain.progress.toSessionRecord
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.first

sealed interface ManualSaveResult {
    data class Saved(val result: SessionSavedResult) : ManualSaveResult

    /** [minutesThatDay]는 그날 이미 있는 연습 시간이다. */
    data class Rejected(val error: ManualEntryError, val minutesThatDay: Int) : ManualSaveResult
}

/** 연습을 저장하고, 저장 전후의 기록을 비교해 얻은 것을 알려 준다. */
class SaveSessionUseCase @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val historyRepository: HistoryRepository,
    private val achievementRepository: AchievementRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: Clock
) {
    /** 진행 중 세션을 저장한다. 진행 중 세션이 없으면 null. */
    suspend operator fun invoke(memo: String, applyToRoutine: Boolean): SessionSavedResult? {
        val session = sessionRepository.observeActive().first() ?: return null
        val before = historyRepository.observeRecords().first()
        val now = clock.millis()
        sessionRepository.finish(now = now, memo = memo, applyToRoutine = applyToRoutine)
        return reward(before, now)
    }

    /** 사후 입력을 검사해 source=MANUAL로 저장한다. */
    suspend fun saveManual(entry: ManualEntry): ManualSaveResult {
        val before = historyRepository.observeRecords().first()
        val now = clock.millis()
        val date = dateOf(entry.startedAt)
        val secondsThatDay = before.filter { dateOf(it.startedAt) == date }.sumOf { it.activeSeconds }
        checkManualEntry(entry, secondsThatDay, now)?.let {
            return ManualSaveResult.Rejected(it, secondsThatDay / 60)
        }
        sessionRepository.addManual(entry, now)
        return ManualSaveResult.Saved(reward(before, now))
    }

    private fun dateOf(millis: Long) = Instant.ofEpochMilli(millis).atZone(clock.zone).toLocalDate()

    /** 저장 전후를 비교해 얻은 것을 알려 주고 새 업적을 저장한다. */
    private suspend fun reward(before: List<PracticeRecord>, now: Long): SessionSavedResult {
        val after = historyRepository.observeRecords().first()
        val sessions = after.map { it.toSessionRecord() }
        val settings = settingsRepository.settings.first()
        val streak = StreakCalculator(clock).streak(sessions, settings.streakMinMinutes)
        val achievements = achievementRepository.award(
            AchievementStats(
                sessionCount = sessions.size,
                totalSeconds = sessions.sumOf { it.activeSeconds.toLong() },
                streakDays = streak
            ),
            now
        )
        val levelUp = levelUp(totalXp(before), totalXp(after))
        return SessionSavedResult(
            gainedXp = totalXp(after) - totalXp(before),
            levelUp = levelUp,
            newAchievements = achievements,
            canOfferHome = levelUp != null &&
                canOfferHome(settings.homeIcon, levelUp.fromLevel, levelUp.progress.level),
            reminderOffer = reminderOffer(settings.reminder, streak, after)
        )
    }

    /** 연습 알림은 한 번만 권한다. */
    private suspend fun reminderOffer(
        reminder: PracticeReminder,
        streak: Int,
        records: List<PracticeRecord>
    ): LocalTime? {
        if (!canOfferReminder(reminder, streak) || settingsRepository.isReminderOffered()) return null
        settingsRepository.markReminderOffered()
        return ReminderCalculator(clock).suggestedTime(records.filterNot { it.isManual }.map { it.toSessionRecord() })
    }

    private fun totalXp(records: List<PracticeRecord>) = XpCalculator.totalXp(records.map { it.toSessionRecord() })

    private fun levelUp(beforeXp: Int, afterXp: Int): LevelUp? {
        val from = LevelCalculator.progress(beforeXp).level
        val progress = LevelCalculator.progress(afterXp)
        return if (progress.level > from) LevelUp(from, progress) else null
    }
}
