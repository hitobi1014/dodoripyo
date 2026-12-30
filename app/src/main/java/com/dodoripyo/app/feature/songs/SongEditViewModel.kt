package com.dodoripyo.app.feature.songs

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dodoripyo.app.core.audio.ClickPreviewPlayer
import com.dodoripyo.app.data.repository.InstrumentRepository
import com.dodoripyo.app.data.repository.SettingsRepository
import com.dodoripyo.app.data.repository.SongFolderRepository
import com.dodoripyo.app.data.repository.SongRepository
import com.dodoripyo.app.domain.model.ClickSound
import com.dodoripyo.app.domain.model.Song
import com.dodoripyo.app.domain.model.withMetronome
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
class SongEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val songRepository: SongRepository,
    private val folderRepository: SongFolderRepository,
    private val settingsRepository: SettingsRepository,
    private val previewPlayer: ClickPreviewPlayer,
    instrumentRepository: InstrumentRepository
) : ViewModel() {
    // 라우트 인자 이름과 같다. 없으면 새 곡이다.
    private val songId: String? = savedStateHandle["songId"]
    private val fromMetronome: Boolean = savedStateHandle["fromMetronome"] ?: false
    private var original = Song()
    private var isWorking = false

    private val state = MutableStateFlow(SongEditUiState(isNew = songId == null))
    val uiState: StateFlow<SongEditUiState> = state.asStateFlow()

    private val effectChannel = Channel<SongEditEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            val song = if (fromMetronome) {
                Song().withMetronome(settingsRepository.metronome.first())
            } else if (songId == null) {
                Song(sound = settingsRepository.settings.first().defaultSound)
            } else {
                songRepository.observeSong(songId).first()
            }
            if (song == null) {
                effectChannel.send(SongEditEffect.Close)
                return@launch
            }
            original = song
            val folderIds = if (song.id.isEmpty()) emptySet() else folderRepository.folderIdsOf(song.id)
            state.update {
                it.copy(
                    isLoading = false,
                    isArchived = song.archivedAt != null,
                    form = SongForm.from(song),
                    folderIds = folderIds
                )
            }
        }
        viewModelScope.launch {
            instrumentRepository.observeInstruments().collect { list -> state.update { it.copy(instruments = list) } }
        }
        viewModelScope.launch {
            folderRepository.observeFolders().collect { list -> state.update { it.copy(folders = list) } }
        }
    }

    fun onFormChange(form: SongForm) = state.update { it.copy(form = form) }

    fun onSoundChange(sound: ClickSound) {
        state.update { it.copy(form = it.form.copy(sound = sound)) }
        previewPlayer.play(sound)
    }

    override fun onCleared() = previewPlayer.stop()

    fun onFolderToggle(id: String) = state.update {
        it.copy(folderIds = if (id in it.folderIds) it.folderIds - id else it.folderIds + id)
    }

    fun onSave() {
        val form = state.value.form
        val folderIds = state.value.folderIds
        if (!form.isValid) {
            state.update { it.copy(showErrors = true) }
            return
        }
        runAndClose {
            val id = songRepository.save(form.toSong(original))
            folderRepository.setFolders(id, folderIds)
            // 메트로놈에서 만든 곡은 바로 선택된 곡이 된다.
            if (fromMetronome) settingsRepository.setMetronomeSongId(id)
        }
    }

    fun onArchive() = runAndClose { songRepository.archive(original.id) }

    fun onUnarchive() = runAndClose { songRepository.unarchive(original.id) }

    // 버튼을 연달아 눌러도 한 번만 처리한다.
    private fun runAndClose(block: suspend () -> Unit) {
        if (isWorking || state.value.isLoading) return
        isWorking = true
        viewModelScope.launch {
            block()
            effectChannel.send(SongEditEffect.Close)
        }
    }
}
