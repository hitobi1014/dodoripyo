package com.dodoripyo.app.feature.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import com.dodoripyo.app.data.repository.HistoryRepository
import com.dodoripyo.app.data.repository.SessionRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 위젯이 읽는 상태를 주고, 기록이 바뀌거나 날이 바뀌면 다시 그린다. 위젯을 놓지 않았으면 아무 일도 하지 않는다. */
@Singleton
class WidgetUpdater @Inject constructor(
    @param:ApplicationContext private val context: Context,
    historyRepository: HistoryRepository,
    settingsRepository: SettingsRepository,
    sessionRepository: SessionRepository,
    private val clock: Clock
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val isPlaced = MutableStateFlow(false)

    // 날짜가 바뀌면 기록이 그대로여도 다시 계산해야 한다.
    private val refreshes = MutableStateFlow(0)

    val state: Flow<WidgetUiState> = combine(
        historyRepository.observeRecords(),
        settingsRepository.settings,
        sessionRepository.observeActive().map { it != null }.distinctUntilChanged(),
        refreshes
    ) { records, settings, isPracticing, _ -> widgetUiState(records, settings, isPracticing, clock) }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun start() {
        isPlaced.value = hasWidgets()
        scope.launch {
            isPlaced.flatMapLatest { if (it) state else emptyFlow() }.collectLatest {
                // 백업을 가져올 때처럼 잇따라 바뀌면 마지막 것만 그린다.
                delay(SETTLE_MS)
                SmallWidget().updateAll(context)
                WideWidget().updateAll(context)
            }
        }
    }

    /** 위젯을 놓거나 치웠을 때, 자정이 지났을 때, 휴대폰의 시각이 바뀌었을 때 부른다. */
    fun refresh() {
        isPlaced.value = hasWidgets()
        refreshes.update { it + 1 }
        scheduleMidnight()
    }

    private fun hasWidgets(): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return listOf(SmallWidgetReceiver::class.java, WideWidgetReceiver::class.java)
            .any { manager.getAppWidgetIds(ComponentName(context, it)).isNotEmpty() }
    }

    // 폰을 깨우지 않는 알람이다. 자고 있었으면 다음에 켜질 때 그린다.
    private fun scheduleMidnight() {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, WidgetRefreshReceiver::class.java).setAction(WidgetRefreshReceiver.ACTION_MIDNIGHT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        if (!isPlaced.value) {
            alarms.cancel(intent)
            return
        }
        val midnight = LocalDate.now(clock).plusDays(1).atStartOfDay(clock.zone).toInstant()
        alarms.set(AlarmManager.RTC, midnight.toEpochMilli(), intent)
    }

    private companion object {
        const val SETTLE_MS = 300L
    }
}

/** 위젯은 시스템이 만들어 생성자로 주입받을 수 없다. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun updater(): WidgetUpdater
}

internal fun widgetUpdater(context: Context): WidgetUpdater =
    EntryPointAccessors.fromApplication(context, WidgetEntryPoint::class.java).updater()
