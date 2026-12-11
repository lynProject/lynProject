package com.example.lynproject

import android.app.Application
import com.example.lynproject.data.AppDatabase
import com.example.lynproject.data.MusicSearchRepository
import com.example.lynproject.data.SetlistRepository
import com.example.lynproject.data.SongRepository
import com.example.lynproject.data.remote.ITunesApi
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Runs once when the app starts, before any screen.
 * It holds the objects the whole app shares (database, network client, repositories),
 * so every ViewModel gets the same instances.
 *
 * Registered in AndroidManifest.xml with android:name=".LynApplication".
 */
class LynApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val songRepository: SongRepository by lazy { SongRepository(database.songDao()) }

    val setlistRepository: SetlistRepository by lazy { SetlistRepository(database.setlistDao()) }

    /** Retrofit client for the iTunes Search API, created once and reused. */
    private val iTunesApi: ITunesApi by lazy {
        Retrofit.Builder()
            .baseUrl(ITunesApi.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ITunesApi::class.java)
    }

    val musicSearchRepository: MusicSearchRepository by lazy { MusicSearchRepository(iTunesApi) }
}
