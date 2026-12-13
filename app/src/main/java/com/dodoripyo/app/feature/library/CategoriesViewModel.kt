package com.dodoripyo.app.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.CategoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class CategoriesViewModel @Inject constructor(private val repository: CategoryRepository) : ViewModel() {
    val uiState: StateFlow<CategoriesUiState> = combine(
        repository.observeCategories(),
        repository.observeArchivedCategories(),
        ::CategoriesUiState
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CategoriesUiState())

    /** [id]가 null이면 새 카테고리를 만든다. */
    fun onSave(id: String?, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            if (id == null) repository.add(name) else repository.rename(id, name)
        }
    }

    fun onReorder(ids: List<String>) {
        viewModelScope.launch { repository.reorder(ids) }
    }

    fun onArchive(id: String) {
        viewModelScope.launch { repository.archive(id) }
    }

    fun onUnarchive(id: String) {
        viewModelScope.launch { repository.unarchive(id) }
    }
}
