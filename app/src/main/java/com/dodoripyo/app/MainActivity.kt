package com.dodoripyo.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dodoripyo.app.core.designsystem.DODORIPYOTheme
import com.dodoripyo.app.core.designsystem.LocalHapticScope
import com.dodoripyo.app.core.designsystem.color
import com.dodoripyo.app.navigation.DodoripyoApp
import com.dodoripyo.app.navigation.LaunchViewModel
import com.dodoripyo.app.navigation.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    // 앱이 떠 있을 때 알림을 눌러 온 요청. 새로 켤 때는 LaunchViewModel이 진행 화면을 연다.
    private val openSessionRequests = Channel<Unit>(Channel.CONFLATED)

    private val openHomeRequests = Channel<Unit>(Channel.CONFLATED)

    private val themeViewModel: ThemeViewModel by viewModels()
    private val launchViewModel: LaunchViewModel by viewModels()

    // 색을 바꿔도 같은 Flow를 넘겨야 알림 요청 수집이 다시 시작되지 않는다.
    private val openSessions = openSessionRequests.receiveAsFlow()
    private val openHomes = openHomeRequests.receiveAsFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // 강조 색, 진행 중 세션 확인, 첫 화면 데이터가 준비될 때까지 시작 화면을 둔다.
        // 화면을 돌리거나 최근 앱에서 다시 열 때는 예전 요청이 따라오므로 새로 시작하지 않는다.
        val isFromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !isFromHistory) startPracticeIfRequested(intent)
        splash.setKeepOnScreenCondition { !launchViewModel.isReady }
        // 앱이 항상 어두우므로 휴대폰이 라이트 모드여도 막대 아이콘은 밝게 둔다.
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            val accent by themeViewModel.accent.collectAsStateWithLifecycle()
            val hapticScope by themeViewModel.hapticScope.collectAsStateWithLifecycle()
            // 저장한 색을 읽기 전에 그리면 기본 색이 잠깐 보인다. 그동안은 창 바탕만 둔다.
            accent?.let {
                DODORIPYOTheme(accent = it.color) {
                    CompositionLocalProvider(LocalHapticScope provides hapticScope) {
                        DodoripyoApp(
                            openSessionRequests = openSessions,
                            openHomeRequests = openHomes,
                            launchViewModel = launchViewModel
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_SESSION, false)) openSessionRequests.trySend(Unit)
        if (intent.getBooleanExtra(EXTRA_OPEN_HOME, false)) openHomeRequests.trySend(Unit)
        startPracticeIfRequested(intent)
    }

    /** 위젯의 [연습 시작]과 [이어서 하기]. */
    private fun startPracticeIfRequested(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_START_PRACTICE, false)) launchViewModel.onStartPractice()
    }

    companion object {
        const val EXTRA_OPEN_SESSION = "com.dodoripyo.app.extra.OPEN_SESSION"
        const val EXTRA_OPEN_HOME = "com.dodoripyo.app.extra.OPEN_HOME"
        const val EXTRA_START_PRACTICE = "com.dodoripyo.app.extra.START_PRACTICE"
    }
}
