package com.example.lynproject.ui.practice

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.lynproject.LynApplication
import com.example.lynproject.data.PracticeRepository
import com.example.lynproject.data.PracticeSession
import com.example.lynproject.data.SongRepository
import com.example.lynproject.data.parsePracticeMinutes
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PracticeLogUiState(
    val songTitle: String = "",
    val sessions: List<PracticeSession> = emptyList(),
    val totalMinutes: Int = 0,
    val isLoading: Boolean = true
)

/**
 * One song's practice log (Rym, final): its sessions + the "Log practice" form.
 * The song id comes from the route "practice_log/{songId}".
 */
class PracticeLogViewModel(
    savedStateHandle: SavedStateHandle,
    private val practiceRepository: PracticeRepository,
    songRepository: SongRepository
) : ViewModel() {

    private val songId: Long = checkNotNull(savedStateHandle.get<Long>(SONG_ID_ARG))

    val uiState: StateFlow<PracticeLogUiState> =
        combine(
            songRepository.allSongs.map { songs -> songs.firstOrNull { it.id == songId } },
            practiceRepository.sessionsForSong(songId)
        ) { song, sessions ->
            PracticeLogUiState(
                songTitle = song?.title.orEmpty(),
                sessions = sessions,
                totalMinutes = sessions.sumOf { it.durationMinutes },
                isLoading = false
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PracticeLogUiState()
        )

    // ---- "Log practice" dialog. Compose state, as recommended for text fields. ----

    var isAddDialogOpen by mutableStateOf(false)
        private set
    var minutesText by mutableStateOf("")
        private set
    var notesText by mutableStateOf("")
        private set
    var minutesError by mutableStateOf(false)
        private set

    fun openAddDialog() {
        minutesText = ""
        notesText = ""
        minutesError = false
        isAddDialogOpen = true
    }

    fun closeAddDialog() {
        isAddDialogOpen = false
    }

    fun onMinutesChange(value: String) {
        minutesText = value.filter { it.isDigit() }.take(3) // digits only, at most 3
        minutesError = false
    }

    fun onNotesChange(value: String) {
        notesText = value
    }

    /** Validates the minutes (1–600), saves the session in Room, and closes the dialog. */
    fun saveSession() {
        val minutes = parsePracticeMinutes(minutesText)
        if (minutes == null) {
            minutesError = true
            return
        }
        val notes = notesText
        viewModelScope.launch {
            practiceRepository.logSession(songId = songId, minutes = minutes, notes = notes)
        }
        isAddDialogOpen = false
    }

    fun deleteSession(session: PracticeSession) {
        viewModelScope.launch { practiceRepository.deleteSession(session) }
    }

    companion object {
        const val SONG_ID_ARG = "songId"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as LynApplication
                PracticeLogViewModel(createSavedStateHandle(), app.practiceRepository, app.songRepository)
            }
        }
    }
}
