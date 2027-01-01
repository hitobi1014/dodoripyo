package com.dodoripyo.app.feature.books

import androidx.compose.foundation.layout.size
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.data.repository.BookRepository
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.domain.model.Book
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
class BookEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val bookRepository: BookRepository,
    instrumentRepository: InstrumentRepository
) : ViewModel() {
    // 라우트 인자 이름과 같다. 없으면 새 교재다.
    private val bookId: String? = savedStateHandle["bookId"]
    private var original = Book()
    private var isWorking = false

    private val state = MutableStateFlow(BookEditUiState(isNew = bookId == null))
    val uiState: StateFlow<BookEditUiState> = state.asStateFlow()

    private val effectChannel = Channel<BookEditEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            val book = if (bookId == null) Book() else bookRepository.observeBook(bookId).first()
            if (book == null) {
                effectChannel.send(BookEditEffect.Close)
                return@launch
            }
            original = book
            state.update {
                it.copy(
                    isLoading = false,
                    isArchived = book.archivedAt != null,
                    form = BookForm.from(book),
                    savedTitle = book.title,
                    savedChapterCount = book.chapters.size,
                    savedSectionIds = book.sections.map { section -> section.id }.toSet()
                )
            }
        }
        viewModelScope.launch {
            instrumentRepository.observeInstruments().collect { list -> state.update { it.copy(instruments = list) } }
        }
    }

    fun onFormChange(form: BookForm) = state.update { it.copy(form = form) }

    fun onSave() {
        val form = state.value.form
        if (!form.isValid) {
            state.update { it.copy(showErrors = true) }
            return
        }
        runAndClose { bookRepository.save(form.toBook(original), form.chapters, form.drafts) }
    }

    fun onArchive() = runAndClose { bookRepository.archive(original.id) }

    fun onUnarchive() = runAndClose { bookRepository.unarchive(original.id) }

    /** 남을 기록을 세어 확인 창을 연다. */
    fun onDeleteRequest() {
        if (isWorking) return
        viewModelScope.launch {
            val usage = bookRepository.usage(original.id)
            state.update { it.copy(deleting = usage) }
        }
    }

    fun onDeleteCancel() = state.update { it.copy(deleting = null) }

    fun onDeleteConfirm() {
        onDeleteCancel()
        runAndClose { bookRepository.delete(original.id) }
    }

    // 버튼을 연달아 눌러도 한 번만 처리한다.
    private fun runAndClose(block: suspend () -> Unit) {
        if (isWorking || state.value.isLoading) return
        isWorking = true
        viewModelScope.launch {
            block()
            effectChannel.send(BookEditEffect.Close)
        }
    }
}
