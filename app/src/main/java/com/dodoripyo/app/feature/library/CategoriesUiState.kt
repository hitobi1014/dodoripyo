package com.dodoripyo.app.feature.library

import com.dodoripyo.app.domain.model.ItemCategory

data class CategoriesUiState(
    val categories: List<ItemCategory> = emptyList(),
    val archived: List<ItemCategory> = emptyList()
)
