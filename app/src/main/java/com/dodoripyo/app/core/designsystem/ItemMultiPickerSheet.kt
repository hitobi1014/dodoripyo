package com.dodoripyo.app.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.dodoripyo.app.R
import com.dodoripyo.app.domain.model.ItemGroup
import com.dodoripyo.app.domain.model.PracticeItem

/** 시트를 여는 곳에 따라 달라지는 문구. */
enum class ItemPickerPurpose { START_PRACTICE, ADD_TO_PRACTICE, ADD_TO_ROUTINE }

/**
 * 연습 항목 여러 개를 고른 순서대로 한 번에 더하는 시트. 카테고리 칩과 검색으로 거른다.
 * [addedIds]의 항목에는 "담김"을 붙인다.
 */
@Composable
fun ItemMultiPickerSheet(
    groups: List<ItemGroup>,
    purpose: ItemPickerPurpose,
    onConfirm: (List<PracticeItem>) -> Unit,
    onDismiss: () -> Unit,
    addedIds: Set<String> = emptySet()
) {
    var categoryId by rememberSaveable { mutableStateOf<String?>(null) }
    val shown = groups.filter { categoryId == null || it.category.id == categoryId }.flatMap { it.items }
    val hint = when (purpose) {
        ItemPickerPurpose.ADD_TO_ROUTINE -> R.string.picker_multi_hint_routine
        else -> R.string.picker_multi_hint
    }
    val confirm = when (purpose) {
        ItemPickerPurpose.START_PRACTICE -> R.string.picker_multi_start
        else -> R.string.picker_multi_add
    }
    MultiPickerSheet(
        title = stringResource(R.string.picker_multi_title),
        hint = stringResource(hint),
        searchHint = stringResource(R.string.items_search_hint),
        options = shown.map { MultiPickerOption(it.id, it.name, { itemSummary(it) }, isAdded = it.id in addedIds) },
        emptyText = stringResource(R.string.picker_empty),
        confirmText = { count -> stringResource(confirm, count) },
        onConfirm = { ids ->
            val byId = groups.flatMap { it.items }.associateBy { it.id }
            onConfirm(ids.mapNotNull { byId[it] })
        },
        onDismiss = onDismiss
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(DodoSpacing.small)) {
            item {
                FilterChip(
                    selected = categoryId == null,
                    onClick = { categoryId = null },
                    label = { Text(stringResource(R.string.picker_filter_all)) }
                )
            }
            items(groups, key = { it.category.id }) { group ->
                FilterChip(
                    selected = categoryId == group.category.id,
                    onClick = { categoryId = group.category.id },
                    label = { Text(group.category.name) }
                )
            }
        }
    }
}
