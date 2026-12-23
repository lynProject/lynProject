package com.example.lynproject.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.lynproject.LynApplication
import com.example.lynproject.data.MusicSearchRepository
import com.example.lynproject.data.OnlineSong
import com.example.lynproject.data.Song
import com.example.lynproject.data.SongRepository
import com.example.lynproject.data.SongStatus
import com.example.lynproject.data.songKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

/** The five states of an online search. The screen shows exactly one of them. */
sealed interface SearchStatus {
    /** Nothing searched yet. */
    data object Idle : SearchStatus
    /** Waiting for the API. */
    data object Loading : SearchStatus
    /** The API answered with at least one song. */
    data class Results(val songs: List<OnlineSong>) : SearchStatus
    /** The API answered, but found nothing. */
    data class Empty(val query: String) : SearchStatus
    /** No internet, server error, or bad data. [message] is shown to the user. */
    data class Error(val message: String) : SearchStatus
}

/** One row on screen: the song found online + whether it is already in the repertoire. */
data class SearchResultItem(val song: OnlineSong, val isInRepertoire: Boolean)

data class SongSearchUiState(
    val status: SearchStatus = SearchStatus.Idle,
    val results: List<SearchResultItem> = emptyList()
)

/**
 * Online song search (Lyn, final).
 *
 * Data flow:
 *  - search():  screen → ViewModel → MusicSearchRepository → Retrofit → iTunes API
 *  - uiState:   combine(search status, songs from Room) → screen
 * Combining with Room means a result shows "Added ✓" the moment it is saved.
 */
class SongSearchViewModel(
    private val musicSearchRepository: MusicSearchRepository,
    private val songRepository: SongRepository
) : ViewModel() {

    /**
     * The text in the search box. Compose state (not a StateFlow) because Google recommends
     * it for text fields: typing updates instantly, with no delay or cursor jumps.
     */
    var query by mutableStateOf("")
        private set

    private val status = MutableStateFlow<SearchStatus>(SearchStatus.Idle)
    private var searchJob: Job? = null
    private var lastSearched = ""

    val uiState: StateFlow<SongSearchUiState> =
        combine(status, songRepository.allSongs) { currentStatus, savedSongs ->
            val savedKeys = savedSongs.map { songKey(it.title, it.artist) }.toSet()
            SongSearchUiState(
                status = currentStatus,
                results = if (currentStatus is SearchStatus.Results) {
                    currentStatus.songs.map { song ->
                        SearchResultItem(song, songKey(song.title, song.artist) in savedKeys)
                    }
                } else emptyList()
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SongSearchUiState()
        )

    fun onQueryChange(value: String) {
        query = value
    }

    fun search() {
        val term = query.trim()
        if (term.isEmpty()) return
        lastSearched = term
        searchJob?.cancel() // a new search replaces the previous one
        searchJob = viewModelScope.launch {
            status.value = SearchStatus.Loading
            status.value = try {
                val songs = musicSearchRepository.searchSongs(term)
                if (songs.isEmpty()) SearchStatus.Empty(term) else SearchStatus.Results(songs)
            } catch (e: CancellationException) {
                throw e // the search was cancelled on purpose: not an error to show
            } catch (e: IOException) {
                SearchStatus.Error("No internet connection. Check your connection and try again.")
            } catch (e: HttpException) {
                SearchStatus.Error("The music service is not available right now (error ${e.code()}). Try again later.")
            } catch (e: Exception) {
                SearchStatus.Error("Something went wrong while searching. Try again.")
            }
        }
    }

    fun retry() {
        if (lastSearched.isEmpty()) return
        query = lastSearched
        search()
    }

    /**
     * Saves the online song in Room as a new repertoire song, with the status the user picked
     * (key left empty and difficulty 3, both editable later in the repertoire).
     */
    fun addToRepertoire(song: OnlineSong, status: SongStatus = SongStatus.LEARNING) {
        val alreadySaved = uiState.value.results.any { it.song.id == song.id && it.isInRepertoire }
        if (alreadySaved) return
        viewModelScope.launch {
            songRepository.addSong(
                Song(
                    title = song.title,
                    artist = song.artist,
                    musicalKey = "",
                    difficulty = 3,
                    status = status
                )
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as LynApplication
                SongSearchViewModel(app.musicSearchRepository, app.songRepository)
            }
        }
    }
}
