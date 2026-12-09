package com.example.lynproject.data

import com.example.lynproject.data.remote.ITunesApi
import com.example.lynproject.data.remote.ITunesSearchResponse
import com.example.lynproject.data.remote.ITunesTrack
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests MusicSearchRepository without internet:
 * a fake ITunesApi returns a prepared answer instead of calling Apple.
 * This works because the repository depends on the ITunesApi interface, not on Retrofit.
 */
class MusicSearchRepositoryTest {

    private class FakeITunesApi(private val response: ITunesSearchResponse) : ITunesApi {
        var lastTerm: String? = null

        override suspend fun searchSongs(term: String, entity: String, limit: Int): ITunesSearchResponse {
            lastTerm = term
            return response
        }
    }

    private fun track(id: Long?, title: String?, artist: String? = "Artist") =
        ITunesTrack(trackId = id, trackName = title, artistName = artist, collectionName = "Album", primaryGenreName = "Rock")

    @Test
    fun keepsValidSongs_andSkipsResultsWithoutIdOrTitle() = runBlocking {
        val api = FakeITunesApi(
            ITunesSearchResponse(
                resultCount = 4,
                results = listOf(
                    track(1, "Blackbird", "The Beatles"),
                    track(null, "No id"),
                    track(3, null),
                    track(4, "   ")
                )
            )
        )

        val songs = MusicSearchRepository(api).searchSongs("blackbird")

        assertEquals(1, songs.size)
        assertEquals(OnlineSong(1, "Blackbird", "The Beatles", "Album", "Rock"), songs.first())
    }

    @Test
    fun missingArtist_becomesEmptyText() = runBlocking {
        val api = FakeITunesApi(ITunesSearchResponse(1, listOf(track(7, "Song", artist = null))))

        val songs = MusicSearchRepository(api).searchSongs("song")

        assertEquals("", songs.first().artist)
    }

    @Test
    fun noResultsField_givesEmptyList() = runBlocking {
        val api = FakeITunesApi(ITunesSearchResponse(resultCount = 0, results = null))

        val songs = MusicSearchRepository(api).searchSongs("nothing")

        assertTrue(songs.isEmpty())
    }

    @Test
    fun searchTerm_isTrimmedBeforeCallingTheApi() = runBlocking {
        val api = FakeITunesApi(ITunesSearchResponse(0, emptyList()))

        MusicSearchRepository(api).searchSongs("  autumn leaves  ")

        assertEquals("autumn leaves", api.lastTerm)
    }

    @Test
    fun sameTitleAndArtist_withDifferentCase_isTheSameSong() {
        assertEquals(songKey("Blackbird ", "the beatles"), songKey("blackbird", "The Beatles"))
    }
}
