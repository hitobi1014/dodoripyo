package com.dodoripyo.app.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.PracticeItemRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@HiltViewModel
class ItemsViewModel @Inject constructor(repository: PracticeItemRepository) : ViewModel() {
    private val query = MutableStateFlow("")
    private val collapsedIds = MutableStateFlow(emptySet<String>())

    val uiState: StateFlow<ItemsUiState> = combine(
        repository.observeGroups(),
        query,
        collapsedIds
    ) { groups, query, collapsed ->
        // 검색 중에는 접어 둔 카테고리도 결과를 보여 준다.
        ItemsUiState(false, query, filterGroups(groups, query), if (query.isBlank()) collapsed else emptySet())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), ItemsUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onToggleCategory(id: String) = collapsedIds.update { if (id in it) it - id else it + id }
}
