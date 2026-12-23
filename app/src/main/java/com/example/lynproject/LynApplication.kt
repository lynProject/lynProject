package com.example.lynproject

import android.app.Application
import com.example.lynproject.data.AppDatabase
import com.example.lynproject.data.MusicSearchRepository
import com.example.lynproject.data.PracticeRepository
import com.example.lynproject.data.SetlistRepository
import com.example.lynproject.data.SongRepository
import com.example.lynproject.data.ThemePreferences
import com.example.lynproject.data.remote.ITunesApi
import com.example.lynproject.reminder.PracticeReminderScheduler
import com.example.lynproject.reminder.ReminderSettings
import androidx.work.WorkManager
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

    val practiceRepository: PracticeRepository by lazy { PracticeRepository(database.practiceSessionDao()) }

    /** Schedules the daily practice reminder (Rym, final). */
    val practiceReminderScheduler: PracticeReminderScheduler by lazy {
        PracticeReminderScheduler(WorkManager.getInstance(this))
    }

    /** The reminder time the user picked (18:00 by default), saved on the phone. */
    val reminderSettings: ReminderSettings by lazy { ReminderSettings(this) }

    /** The user's Light / Dark / System default choice, saved on the phone. */
    val themePreferences: ThemePreferences by lazy { ThemePreferences(this) }
}
