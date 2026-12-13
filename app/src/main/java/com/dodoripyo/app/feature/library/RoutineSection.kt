package com.dodoripyo.app.feature.library

import com.dodoripyo.app.domain.model.Routine

/** 목록의 묶음. 즐겨찾기가 맨 위, 그다음 폴더 이름순, 폴더 없는 루틴이 마지막이다. */
data class RoutineSection(val folder: String?, val isFavorite: Boolean, val routines: List<Routine>)

fun routineSections(routines: List<Routine>): List<RoutineSection> {
    val (favorites, others) = routines.partition { it.favorite }
    val byFolder = others.groupBy { it.folder }
    return buildList {
        if (favorites.isNotEmpty()) add(RoutineSection(null, true, favorites))
        byFolder.keys.filterNotNull().sorted().forEach {
            add(RoutineSection(it, false, byFolder[it].orEmpty()))
        }
        byFolder[null]?.let { add(RoutineSection(null, false, it)) }
    }
}
