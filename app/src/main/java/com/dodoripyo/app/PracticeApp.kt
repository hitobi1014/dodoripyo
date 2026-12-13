package com.dodoripyo.app

import android.app.Application
import com.dodoripyo.app.data.repository.DefaultDataInitializer
import com.dodoripyo.app.service.AppVisibility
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

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(appVisibility)
        sessionNotifier.start()
        applicationScope.launch { defaultDataInitializer.initialize() }
    }
}
