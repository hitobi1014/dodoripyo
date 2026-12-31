package com.dodoripyo.app.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dodoripyo.app.R
import com.dodoripyo.app.core.common.matchesSearch
import com.dodoripyo.app.domain.model.Instrument

/**
 * 악기군별 목록에서 악기를 고르는 창. 내 악기를 누르면 [onSelect], 목록의 새 악기나 직접 등록은 [onAdd]로 알리고 닫는다.
 * [selectedId]는 지금 골라 둔 내 악기다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstrumentPickerSheet(
    title: String,
    mine: List<Instrument>,
    selectedId: String?,
    onAdd: (name: String, color: Int) -> Unit,
    onSelect: (id: String) -> Unit,
    onDismiss: () -> Unit
) {
    var customName by rememberSaveable { mutableStateOf<String?>(null) }
    customName?.let { name ->
        InstrumentDialog(
            instrument = null,
            onSave = { saved, color ->
                onAdd(saved, color)
                onDismiss()
            },
            onDismiss = { customName = null },
            initialName = name,
            initialColor = nextInstrumentColor(mine)
        )
        return
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        InstrumentPickerContent(
            title = title,
            mine = mine,
            selectedId = selectedId,
            onAdd = { name ->
                onAdd(name, nextInstrumentColor(mine).toArgb())
                onDismiss()
            },
            onSelect = { id ->
                onSelect(id)
                onDismiss()
            },
            onCustom = { customName = it }
        )
    }
}

/** 시트 안의 내용. 시트 없이도 그릴 수 있어 테스트에 쓴다. */
@Composable
fun InstrumentPickerContent(
    title: String,
    mine: List<Instrument>,
    selectedId: String?,
    onAdd: (String) -> Unit,
    onSelect: (String) -> Unit,
    onCustom: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf<InstrumentGroup?>(null) }
    val catalog = instrumentCatalog()
    // 찾는 동안에는 묶음을 가리지 않고 모두에서 찾는다.
    val isSearching = query.isNotBlank()
    val shown = filterCatalog(catalog, query).filter { isSearching || group == null || it.group == group }
    val shownMine = if (isSearching || group == null) mine.filter { it.name.matchesSearch(query) } else emptyList()
    val listState = rememberLazyListState()
    ScrollToTopOnSearch(listState, query)

    Column(
        modifier = Modifier.fillMaxHeight().padding(horizontal = DodoSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        DodoSearchField(query, { query = it }, stringResource(R.string.instrument_search_hint))
        if (!isSearching) GroupFilter(catalog, group) { group = it }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
        ) {
            if (shownMine.isNotEmpty()) {
                item(key = "mine") {
                    GroupCard(R.drawable.ic_music_note, stringResource(R.string.instrument_mine)) {
                        shownMine.forEach { instrument ->
                            InstrumentTile(
                                name = instrument.name,
                                isSelected = instrument.id == selectedId,
                                dot = instrumentColor(instrument.color),
                                onClick = { onSelect(instrument.id) }
                            )
                        }
                    }
                }
            }
            items(shown, key = { it.group.name }) { (group, label, names) ->
                GroupCard(group.iconRes, label) {
                    names.forEach { name ->
                        val owned = mine.firstOrNull { it.name == name }
                        InstrumentTile(
                            name = name,
                            isSelected = owned != null && owned.id == selectedId,
                            dot = owned?.let { instrumentColor(it.color) },
                            onClick = { if (owned == null) onAdd(name) else onSelect(owned.id) }
                        )
                    }
                }
            }
            if (shown.isEmpty() && shownMine.isEmpty()) {
                item { Caption(stringResource(R.string.instrument_search_empty)) }
            }
        }
        DodoOutlinedButton(
            onClick = { onCustom(query.trim()) },
            modifier = Modifier.fillMaxWidth().padding(bottom = DodoSpacing.card)
        ) {
            val label = if (isSearching) {
                stringResource(R.string.instrument_custom_query, query.trim())
            } else {
                stringResource(R.string.instrument_custom_hint)
            }
            Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun GroupFilter(
    catalog: List<InstrumentNames>,
    selected: InstrumentGroup?,
    onSelect: (InstrumentGroup?) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)
    ) {
        DodoChip(stringResource(R.string.picker_filter_all), isSelected = selected == null, { onSelect(null) })
        catalog.forEach { (group, label) ->
            DodoChip(label, isSelected = selected == group, { onSelect(group) }, icon = group.iconRes)
        }
    }
}

/** 악기군 하나. 왼쪽 위에 아이콘과 이름, 아래에 악기를 늘어놓는다. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupCard(@DrawableRes icon: Int, label: String, tiles: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(DodoRadius.card))
            .padding(DodoSpacing.medium),
        verticalArrangement = Arrangement.spacedBy(DodoSpacing.medium)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(IconTileSize)
                    .background(colors.primaryContainer, RoundedCornerShape(DodoRadius.button)),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(20.dp), tint = colors.primary)
            }
            Text(text = label, style = MaterialTheme.typography.titleSmall)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small),
            verticalArrangement = Arrangement.spacedBy(DodoSpacing.small)
        ) { tiles() }
    }
}

/** 악기 하나. 내 악기에 있으면 [dot]으로 그 색을 보여 준다. */
@Composable
private fun InstrumentTile(name: String, isSelected: Boolean, dot: Color?, onClick: () -> Unit) {
    val description = if (dot == null) name else stringResource(R.string.instrument_owned, name)
    DodoChip(
        label = name,
        isSelected = isSelected,
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = description },
        dot = dot
    )
}

private val IconTileSize = 32.dp
