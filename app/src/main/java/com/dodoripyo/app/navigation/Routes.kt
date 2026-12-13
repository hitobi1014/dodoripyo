package com.dodoripyo.app.navigation

import kotlinx.serialization.Serializable

@Serializable
data object LogRoute

@Serializable
data object MetronomeRoute

@Serializable
data object SongsRoute

@Serializable
data object TunerRoute

/** [songId]가 없으면 새 곡 추가. */
@Serializable
data class SongEditRoute(val songId: String? = null)
