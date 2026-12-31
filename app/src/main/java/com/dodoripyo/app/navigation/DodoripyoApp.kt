package com.dodoripyo.app.navigation

import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.dodoripyo.app.core.designsystem.CoachTargets
import com.dodoripyo.app.core.designsystem.DodoBottomBar
import com.dodoripyo.app.core.designsystem.DodoBottomBarItem
import com.dodoripyo.app.core.designsystem.LocalCoachTargets
import com.dodoripyo.app.core.designsystem.iconRes
import com.dodoripyo.app.core.designsystem.labelRes
import com.dodoripyo.app.domain.model.Guide
import com.dodoripyo.app.feature.books.BookDetailScreen
import com.dodoripyo.app.feature.books.BookEditScreen
import com.dodoripyo.app.feature.books.BooksContent
import com.dodoripyo.app.feature.feedback.FeedbackScreen
import com.dodoripyo.app.feature.guide.GuideOverlay
import com.dodoripyo.app.feature.guide.GuideViewModel
import com.dodoripyo.app.feature.guide.anchor
import com.dodoripyo.app.feature.instruments.InstrumentsScreen
import com.dodoripyo.app.feature.library.CategoriesScreen
import com.dodoripyo.app.feature.library.ItemEditScreen
import com.dodoripyo.app.feature.library.ItemHistoryScreen
import com.dodoripyo.app.feature.library.ItemsContent
import com.dodoripyo.app.feature.library.RoutineEditScreen
import com.dodoripyo.app.feature.library.RoutinesContent
import com.dodoripyo.app.feature.log.HomeScreen
import com.dodoripyo.app.feature.log.RecordListScreen
import com.dodoripyo.app.feature.log.SessionDetailScreen
import com.dodoripyo.app.feature.metronome.MetronomeScreen
import com.dodoripyo.app.feature.profile.OrchestraScreen
import com.dodoripyo.app.feature.profile.ProfileScreen
import com.dodoripyo.app.feature.session.ManualEntryScreen
import com.dodoripyo.app.feature.session.SessionScreen
import com.dodoripyo.app.feature.session.SummaryScreen
import com.dodoripyo.app.feature.settings.LicensesScreen
import com.dodoripyo.app.feature.settings.SettingsScreen
import com.dodoripyo.app.feature.songs.SongEditScreen
import com.dodoripyo.app.feature.songs.SongFolderScreen
import com.dodoripyo.app.feature.songs.SongsScreen
import com.dodoripyo.app.feature.tuner.TunerScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.merge

private val NavDestination.isTopLevel: Boolean
    get() = TopLevelDestination.entries.any { hasRoute(it.routeClass) }

@Composable
fun DodoripyoApp(
    openSessionRequests: Flow<Unit> = emptyFlow(),
    openHomeRequests: Flow<Unit> = emptyFlow(),
    launchViewModel: LaunchViewModel = hiltViewModel(),
    sessionBarViewModel: SessionBarViewModel = hiltViewModel(),
    guideViewModel: GuideViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    // 탭을 옮길 때는 탭별 화면 상태를 남긴다.
    val openTab: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // 요약을 보는 중에 알림을 눌러도 요약에 머문다.
    val openSession: () -> Unit = {
        if (navController.currentDestination?.hasRoute(SummaryRoute::class) != true) {
            navController.navigate(SessionRoute) { launchSingleTop = true }
        }
    }

    // 연습 화면을 접는 순간 바가 바로 보이도록 바가 숨어 있을 때도 구독한다. 읽는 곳은 bottomBar뿐이라 거기만 다시 그린다.
    val sessionBar by sessionBarViewModel.uiState.collectAsStateWithLifecycle()

    var isHomeLoaded by remember { mutableStateOf(false) }
    var isSessionLoaded by remember { mutableStateOf(false) }
    val hasSessionToResume by launchViewModel.hasSessionToResume.collectAsStateWithLifecycle()
    val entryState = backStackEntry?.lifecycle?.currentStateAsState()?.value
    val isContentReady = when {
        hasSessionToResume == null || currentDestination == null -> false

        // 이어 할 연습이 있으면 진행 화면으로 옮겨 가기 전의 홈은 보여 주지 않는다.
        currentDestination.hasRoute(LogRoute::class) -> hasSessionToResume == false && isHomeLoaded

        // 전환 애니메이션이 끝난 뒤에 걷어야 홈이 비치지 않는다.
        currentDestination.hasRoute(SessionRoute::class) ->
            isSessionLoaded && entryState?.isAtLeast(Lifecycle.State.RESUMED) == true

        // 시스템이 앱을 되살려 다른 화면에서 시작한 경우.
        else -> true
    }
    LaunchedEffect(isContentReady) {
        if (isContentReady) launchViewModel.onReady()
    }

    // 처음 보는 화면이면 안내를 덮는다. 자리를 모두 알게 되는 때는 화면이 정한다.
    val coachTargets = remember { CoachTargets() }
    val seenGuides by guideViewModel.seen.collectAsStateWithLifecycle()
    val guide = when {
        !isContentReady -> null
        currentDestination?.hasRoute(LogRoute::class) == true -> Guide.LOG
        currentDestination?.hasRoute(SongsRoute::class) == true -> Guide.LIBRARY
        else -> null
    }?.takeIf { seenGuides?.contains(it) == false && it.anchor in coachTargets }

    Box {
        CompositionLocalProvider(LocalCoachTargets provides coachTargets) {
            // 안내가 떠 있는 동안 낭독기는 안내만 읽는다.
            Box(if (guide == null) Modifier else Modifier.clearAndSetSemantics {}) {
                Scaffold(
                    bottomBar = {
                        // 편집 화면처럼 탭이 아닌 화면에서는 하단 탭을 숨긴다.
                        if (currentDestination?.isTopLevel == false) return@Scaffold
                        Column {
                            sessionBar?.let { SessionBar(it, onClick = openSession) }
                            DodoBottomBar(
                                items = TopLevelDestination.entries.map { tab ->
                                    DodoBottomBarItem(
                                        label = stringResource(tab.labelRes),
                                        iconRes = tab.iconRes,
                                        selectedIconRes = tab.selectedIconRes,
                                        selected = currentDestination?.hasRoute(tab.routeClass) == true,
                                        onClick = { openTab(tab.route) }
                                    )
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = LogRoute,
                        modifier = Modifier.padding(innerPadding),
                        // 화면은 애니메이션 없이 바로 바뀐다. None은 이전 화면과 한 프레임 겹쳐 보여 snap으로 맞바꾼다.
                        // 뒤로 가기도 같은 효과를 쓴다. 손가락으로 미는 동안의 효과는 기본값 그대로다.
                        enterTransition = { fadeIn(snap()) },
                        exitTransition = { fadeOut(snap()) }
                    ) {
                        composable<LogRoute> {
                            HomeScreen(
                                onOpenInstruments = { navController.navigate(InstrumentsRoute) },
                                onOpenSession = openSession,
                                onAddPast = { navController.navigate(ManualEntryRoute()) },
                                onOpenList = { instrumentId, date ->
                                    navController.navigate(RecordListRoute(instrumentId, date?.toString()))
                                },
                                onOpenRecord = { navController.navigate(SessionDetailRoute(it)) },
                                onLoaded = { isHomeLoaded = true }
                            )
                        }
                        composable<RecordListRoute> {
                            RecordListScreen(
                                onBack = { navController.popBackStack() },
                                onOpenRecord = { navController.navigate(SessionDetailRoute(it)) },
                                onAddPast = { navController.navigate(ManualEntryRoute(it.toString())) }
                            )
                        }
                        composable<SessionDetailRoute> {
                            SessionDetailScreen(
                                onClose = { navController.popBackStack() },
                                onOpenItem = { navController.navigate(ItemHistoryRoute(it)) }
                            )
                        }
                        composable<ItemHistoryRoute> { ItemHistoryScreen(onBack = { navController.popBackStack() }) }
                        composable<ManualEntryRoute> { ManualEntryScreen(onClose = { navController.popBackStack() }) }
                        composable<SessionRoute> {
                            SessionScreen(
                                // 접으면 연습을 열기 전에 보던 화면으로 돌아간다.
                                onCollapse = { navController.popBackStack(SessionRoute, inclusive = true) },
                                onClose = { navController.popBackStack(LogRoute, inclusive = false) },
                                onOpenSummary = { navController.navigate(SummaryRoute(it)) { launchSingleTop = true } },
                                onLoaded = { isSessionLoaded = true }
                            )
                        }
                        composable<SummaryRoute> {
                            SummaryScreen(
                                onContinue = { navController.popBackStack() },
                                onClose = { navController.popBackStack(LogRoute, inclusive = false) }
                            )
                        }
                        composable<SettingsRoute> {
                            SettingsScreen(
                                onBack = { navController.popBackStack() },
                                onOpenFeedback = { navController.navigate(FeedbackRoute) },
                                onOpenLicenses = { navController.navigate(LicensesRoute) },
                                onImported = {
                                    navController.popBackStack(LogRoute, inclusive = false)
                                    // 다른 탭에 남은 화면은 바뀌기 전 데이터를 가리킨다.
                                    listOf(MetronomeRoute, SongsRoute, TunerRoute, ProfileRoute).forEach {
                                        navController.clearBackStack(it)
                                    }
                                }
                            )
                        }
                        composable<LicensesRoute> { LicensesScreen(onBack = { navController.popBackStack() }) }
                        composable<FeedbackRoute> { FeedbackScreen(onClose = { navController.popBackStack() }) }
                        composable<InstrumentsRoute> { InstrumentsScreen(onBack = { navController.popBackStack() }) }
                        composable<MetronomeRoute> {
                            MetronomeScreen(onCreateSong = {
                                navController.navigate(SongEditRoute(fromMetronome = true))
                            })
                        }
                        composable<SongsRoute> {
                            SongsScreen(
                                onAddSong = { navController.navigate(SongEditRoute()) },
                                onEditSong = { navController.navigate(SongEditRoute(it)) },
                                onOpenFolder = { navController.navigate(SongFolderRoute(it)) },
                                onOpenMetronome = { openTab(MetronomeRoute) },
                                booksContent = {
                                    BooksContent(
                                        onAddBook = { navController.navigate(BookEditRoute()) },
                                        onOpenBook = { navController.navigate(BookDetailRoute(it)) }
                                    )
                                },
                                routinesContent = {
                                    RoutinesContent(
                                        onAddRoutine = { navController.navigate(RoutineEditRoute()) },
                                        onEditRoutine = { navController.navigate(RoutineEditRoute(it)) },
                                        onOpenSession = openSession
                                    )
                                },
                                itemsContent = { query ->
                                    ItemsContent(
                                        query = query,
                                        onOpenSong = { navController.navigate(SongEditRoute(it)) },
                                        onOpenBook = { navController.navigate(BookDetailRoute(it)) },
                                        onManageCategories = { navController.navigate(CategoriesRoute) },
                                        onAddItem = { navController.navigate(ItemEditRoute()) },
                                        onEditItem = { navController.navigate(ItemEditRoute(it)) }
                                    )
                                }
                            )
                        }
                        composable<SongEditRoute> { SongEditScreen(onClose = { navController.popBackStack() }) }
                        composable<SongFolderRoute> {
                            SongFolderScreen(
                                onBack = { navController.popBackStack() },
                                onOpenMetronome = { openTab(MetronomeRoute) }
                            )
                        }
                        composable<BookEditRoute> { BookEditScreen(onClose = { navController.popBackStack() }) }
                        composable<BookDetailRoute> {
                            BookDetailScreen(
                                onBack = { navController.popBackStack() },
                                onEdit = { navController.navigate(BookEditRoute(it)) }
                            )
                        }
                        composable<CategoriesRoute> { CategoriesScreen(onBack = { navController.popBackStack() }) }
                        composable<ItemEditRoute> {
                            ItemEditScreen(
                                onClose = { navController.popBackStack() },
                                onOpenHistory = { navController.navigate(ItemHistoryRoute(it)) }
                            )
                        }
                        composable<RoutineEditRoute> { RoutineEditScreen(onClose = { navController.popBackStack() }) }
                        composable<TunerRoute> { TunerScreen() }
                        composable<ProfileRoute> {
                            ProfileScreen(
                                onOpenSettings = { navController.navigate(SettingsRoute) },
                                onOpenInstruments = { navController.navigate(InstrumentsRoute) },
                                onOpenOrchestra = { navController.navigate(OrchestraRoute) }
                            )
                        }
                        composable<OrchestraRoute> { OrchestraScreen(onBack = { navController.popBackStack() }) }
                    }
                    // 화면 그래프가 만들어진 뒤에 받는다.
                    LaunchedEffect(Unit) {
                        merge(launchViewModel.resumeSession, openSessionRequests).collect { openSession() }
                    }
                    LaunchedEffect(Unit) {
                        openHomeRequests.collect { navController.popBackStack(LogRoute, inclusive = false) }
                    }
                }
            }
        }
        guide?.let { GuideOverlay(it, coachTargets) { guideViewModel.onFinish(it) } }
    }
}
