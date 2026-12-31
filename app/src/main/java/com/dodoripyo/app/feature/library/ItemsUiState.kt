package com.dodoripyo.app.feature.library

import com.dodoripyo.app.domain.model.ItemGroup

data class ItemsUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val groups: List<ItemGroup> = emptyList(),
    val collapsedIds: Set<String> = emptySet()
) {
    val isAllCollapsed: Boolean get() = groups.isNotEmpty() && groups.all { it.category.id in collapsedIds }
}
