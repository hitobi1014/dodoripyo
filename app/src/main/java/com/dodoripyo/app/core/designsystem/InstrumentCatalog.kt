package com.dodoripyo.app.core.designsystem

import androidx.annotation.ArrayRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.core.common.matchesSearch
import com.dodoripyo.app.domain.model.Instrument

/** 악기를 고를 때의 묶음. 순서대로 보여 준다. */
enum class InstrumentGroup(
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
    @param:ArrayRes val namesRes: Int
) {
    STRINGS(R.string.instrument_group_strings, R.drawable.ic_group_strings, R.array.instrument_names_strings),
    WOODWIND(R.string.instrument_group_woodwind, R.drawable.ic_group_woodwind, R.array.instrument_names_woodwind),
    BRASS(R.string.instrument_group_brass, R.drawable.ic_group_brass, R.array.instrument_names_brass),
    KEYBOARD(R.string.instrument_group_keyboard, R.drawable.ic_group_keyboard, R.array.instrument_names_keyboard),
    BAND(R.string.instrument_group_band, R.drawable.ic_group_band, R.array.instrument_names_band),
    PERCUSSION(
        R.string.instrument_group_percussion,
        R.drawable.ic_group_percussion,
        R.array.instrument_names_percussion
    ),
    KOREAN(R.string.instrument_group_korean, R.drawable.ic_group_korean, R.array.instrument_names_korean),
    ETC(R.string.instrument_group_etc, R.drawable.ic_mic, R.array.instrument_names_etc)
}

/** 묶음 하나와 그 안의 악기 이름. */
data class InstrumentNames(val group: InstrumentGroup, val label: String, val names: List<String>)

@Composable
internal fun instrumentCatalog(): List<InstrumentNames> = InstrumentGroup.entries.map {
    InstrumentNames(it, stringResource(it.labelRes), stringArrayResource(it.namesRes).toList())
}

/** 악기 이름에 맞는 묶음 그림. 직접 적은 이름이면 음표다. */
@Composable
@DrawableRes
fun instrumentIcon(name: String): Int =
    instrumentCatalog().firstOrNull { name in it.names }?.group?.iconRes ?: R.drawable.ic_music_note

/**
 * [query]가 이름 어디에든 나오는 악기만 남긴다. 맞는 악기가 없으면 "금관"처럼 묶음 이름으로 찾는다.
 * 빈 묶음은 뺀다.
 */
internal fun filterCatalog(catalog: List<InstrumentNames>, query: String): List<InstrumentNames> {
    if (query.isBlank()) return catalog
    val byName = catalog.map { group -> group.copy(names = group.names.filter { it.matchesSearch(query) }) }
        .filter { it.names.isNotEmpty() }
    return byName.ifEmpty { catalog.filter { it.label.matchesSearch(query) } }
}

/** 새 악기에 줄 색. 내 악기끼리 구분되게 가장 적게 쓴 색을 앞에서부터 고른다. */
internal fun nextInstrumentColor(mine: List<Instrument>): Color {
    val used = mine.groupingBy { instrumentColor(it.color) }.eachCount()
    return InstrumentColors.minBy { used[it] ?: 0 }
}
