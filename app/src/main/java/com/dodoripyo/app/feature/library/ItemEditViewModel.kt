package com.dodoripyo.app.feature.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.PracticeItemRepository
import com.dodoripyo.app.domain.model.ItemType
import com.dodoripyo.app.domain.model.PracticeItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ItemEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: PracticeItemRepository
) : ViewModel() {
    // 라우트 인자 이름과 같다. 없으면 새 항목이다.
    val itemId: String? = savedStateHandle["itemId"]
    private var original = PracticeItem("", "", "", ItemType.REPS, listOf(1))
    private var others = emptyList<PracticeItem>()
    private var isWorking = false

    private val state = MutableStateFlow(ItemEditUiState(isNew = itemId == null))
    val uiState: StateFlow<ItemEditUiState> = state.asStateFlow()

    private val effectChannel = Channel<ItemEditEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            val groups = repository.observeGroups().first()
            val categories = groups.map { it.category }.filterNot { it.isLinked }
            others = groups.flatMap { it.items }
            val item = itemId?.let { repository.observeItem(it).first() }
            // 없는 항목이나 곡·교재 항목은 여기서 고치지 않는다.
            if (itemId != null && (item == null || item.songId != null || item.bookId != null)) {
                effectChannel.send(ItemEditEffect.Close)
                return@launch
            }
            val form = if (item == null) {
                ItemForm(categoryId = categories.firstOrNull()?.id.orEmpty())
            } else {
                original = item
                ItemForm.from(item)
            }
            val isTypeLocked = item != null && repository.isTypeLocked(item.id)
            state.update { it.copy(isLoading = false, categories = categories, isTypeLocked = isTypeLocked) }
            onFormChange(form)
        }
    }

    fun onFormChange(form: ItemForm) =
        state.update { it.copy(form = form, isDuplicateName = isDuplicateName(others, form, original.id)) }

    fun onSave() {
        val form = state.value.form
        if (!form.isValid) {
            state.update { it.copy(showErrors = true) }
            return
        }
        runAndClose { repository.save(form.toItem(original)) }
    }

    fun onArchive() = runAndClose { repository.archive(original.id) }

    // 버튼을 연달아 눌러도 한 번만 처리한다.
    private fun runAndClose(block: suspend () -> Unit) {
        if (isWorking || state.value.isLoading) return
        isWorking = true
        viewModelScope.launch {
            block()
            effectChannel.send(ItemEditEffect.Close)
        }
    }
}
