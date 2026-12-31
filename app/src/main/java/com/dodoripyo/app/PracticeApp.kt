package com.dodoripyo.app

import android.app.Application
import com.dodoripyo.app.data.repository.DefaultDataInitializer
import com.dodoripyo.app.feature.widget.WidgetUpdater
import com.dodoripyo.app.service.AppVisibility
import com.dodoripyo.app.service.ReminderScheduler
import com.dodoripyo.app.service.SessionNotifier
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class PracticeApp : Application() {
    @Inject
    lateinit var defaultDataInitializer: DefaultDataInitializer

    @Inject
    lateinit var appVisibility: AppVisibility

    @Inject
    lateinit var sessionNotifier: SessionNotifier

    @Inject
    lateinit var reminderScheduler: ReminderScheduler

    @Inject
    lateinit var widgetUpdater: WidgetUpdater

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(appVisibility)
        sessionNotifier.start()
        reminderScheduler.start()
        widgetUpdater.start()
        applicationScope.launch { defaultDataInitializer.initialize() }
    }
}
