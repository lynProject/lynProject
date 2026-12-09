package com.example.lynproject.data

import com.example.lynproject.data.remote.ITunesApi
import com.example.lynproject.data.remote.ITunesTrack

/** A song found online, already cleaned up for the app (no nulls). */
data class OnlineSong(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String
)

/**
 * The single door to the online music catalog.
 * The ViewModel never sees Retrofit or the raw JSON classes, only [OnlineSong].
 *
 * Errors (no internet, server error) are NOT caught here: they are thrown
 * to the ViewModel, which decides what message to show.
 */
class MusicSearchRepository(private val api: ITunesApi) {

    suspend fun searchSongs(query: String): List<OnlineSong> =
        api.searchSongs(term = query.trim())
            .results
            .orEmpty()
            .mapNotNull { it.toOnlineSong() }
            .distinctBy { it.id }
}

/** Converts one JSON result; returns null (skipped) when the result has no id or no title. */
internal fun ITunesTrack.toOnlineSong(): OnlineSong? {
    val id = trackId ?: return null
    val title = trackName?.takeIf { it.isNotBlank() } ?: return null
    return OnlineSong(
        id = id,
        title = title,
        artist = artistName.orEmpty(),
        album = collectionName.orEmpty(),
        genre = primaryGenreName.orEmpty()
    )
}

/** Same title + artist (ignoring upper/lower case and extra spaces) = the same song. */
fun songKey(title: String, artist: String): String =
    "${title.trim().lowercase()}|${artist.trim().lowercase()}"
