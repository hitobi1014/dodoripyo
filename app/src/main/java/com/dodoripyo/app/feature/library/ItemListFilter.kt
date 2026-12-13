package com.dodoripyo.app.feature.library

import com.dodoripyo.app.domain.model.ItemGroup

/** 검색어가 있으면 이름이 맞는 항목만 남기고 빈 카테고리는 뺀다. */
fun filterGroups(groups: List<ItemGroup>, query: String): List<ItemGroup> {
    val keyword = query.trim()
    if (keyword.isEmpty()) return groups
    return groups.mapNotNull { group ->
        val items = group.items.filter { it.name.contains(keyword, ignoreCase = true) }
        if (items.isEmpty()) null else group.copy(items = items)
    }
}
