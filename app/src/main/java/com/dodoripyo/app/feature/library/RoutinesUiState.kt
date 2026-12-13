package com.dodoripyo.app.feature.library

data class RoutinesUiState(
    val isLoading: Boolean = true,
    val sections: List<RoutineSection> = emptyList(),
    /** 악기 id → 이름. */
    val instrumentNames: Map<String, String> = emptyMap()
)
