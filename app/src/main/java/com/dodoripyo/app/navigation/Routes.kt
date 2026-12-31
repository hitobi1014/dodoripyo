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

@Serializable
data object ProfileRoute

/** [songId]가 없으면 새 곡 추가. [fromMetronome]이면 지금 메트로놈 설정으로 채운다. */
@Serializable
data class SongEditRoute(val songId: String? = null, val fromMetronome: Boolean = false)

@Serializable
data class SongFolderRoute(val folderId: String)

/** [bookId]가 없으면 새 교재 추가. */
@Serializable
data class BookEditRoute(val bookId: String? = null)

@Serializable
data class BookDetailRoute(val bookId: String)

@Serializable
data object SettingsRoute

@Serializable
data object LicensesRoute

@Serializable
data object FeedbackRoute

@Serializable
data object InstrumentsRoute

@Serializable
data object OrchestraRoute

@Serializable
data object CategoriesRoute

/** [itemId]가 없으면 새 항목 추가. */
@Serializable
data class ItemEditRoute(val itemId: String? = null)

/** [routineId]가 없으면 새 루틴. */
@Serializable
data class RoutineEditRoute(val routineId: String? = null)

@Serializable
data object SessionRoute

/** [date](yyyy-MM-dd)가 있으면 그날로 채워 연다. */
@Serializable
data class ManualEntryRoute(val date: String? = null)

/** 기록 목록. [instrumentId]로 거르고 [date](yyyy-MM-dd)를 고른 채 연다. */
@Serializable
data class RecordListRoute(val instrumentId: String? = null, val date: String? = null)

@Serializable
data class SessionDetailRoute(val sessionId: String)

@Serializable
data class ItemHistoryRoute(val itemId: String)

/** [resumeOnContinue]면 계속 연습할 때 일시정지를 푼다. */
@Serializable
data class SummaryRoute(val resumeOnContinue: Boolean)
