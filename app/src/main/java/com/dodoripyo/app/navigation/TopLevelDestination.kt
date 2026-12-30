package com.dodoripyo.app.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.dodoripyo.app.R
import kotlin.reflect.KClass

/** 하단 탭 5개. 선언 순서가 탭 표시 순서다. */
enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
    @param:DrawableRes val selectedIconRes: Int
) {
    LOG(
        LogRoute,
        LogRoute::class,
        R.string.tab_log,
        R.drawable.ic_tab_log,
        R.drawable.ic_tab_log_filled
    ),
    SONGS(
        SongsRoute,
        SongsRoute::class,
        R.string.tab_library,
        R.drawable.ic_tab_songs,
        R.drawable.ic_tab_songs_filled
    ),
    METRONOME(
        MetronomeRoute,
        MetronomeRoute::class,
        R.string.tab_metronome,
        R.drawable.ic_tab_metronome,
        R.drawable.ic_tab_metronome_filled
    ),
    TUNER(
        TunerRoute,
        TunerRoute::class,
        R.string.tab_tuner,
        R.drawable.ic_tab_tuner,
        R.drawable.ic_tab_tuner_filled
    ),
    PROFILE(
        ProfileRoute,
        ProfileRoute::class,
        R.string.tab_profile,
        R.drawable.ic_tab_profile,
        R.drawable.ic_tab_profile_filled
    )
}
