package com.example.lynproject.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Apple's public iTunes Search API. No key or login needed.
 * Retrofit generates the implementation of this interface at runtime.
 *
 * Example request built by Retrofit:
 * https://itunes.apple.com/search?term=blackbird&entity=song&limit=25
 */
interface ITunesApi {

    @GET("search")
    suspend fun searchSongs(
        @Query("term") term: String,
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 25
    ): ITunesSearchResponse

    companion object {
        const val BASE_URL = "https://itunes.apple.com/"
    }
}

/**
 * The JSON the API returns: {"resultCount": 2, "results": [ {...}, {...} ]}.
 * Gson fills these classes by matching JSON keys to property names.
 * Every field is nullable because the API does not promise every key on every result.
 */
data class ITunesSearchResponse(
    val resultCount: Int?,
    val results: List<ITunesTrack>?
)

data class ITunesTrack(
    val trackId: Long?,
    val trackName: String?,
    val artistName: String?,
    val collectionName: String?,
    val primaryGenreName: String?
)
