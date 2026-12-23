package com.example.lynproject.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The app's single Room database (file name: "music_companion.db").
 *
 * Tables: songs (Lyn), setlists + setlist_songs (Rym), practice_sessions (Rym).
 *
 * Versions: 1 = songs (Lyn) · 2 = setlists (Rym) · 3 = songs.artist (Lyn, online search)
 *           · 4 = practice_sessions (Rym, practice log).
 * Room uses a Migration when one exists for the version step (MIGRATION_2_3, MIGRATION_3_4 keep the data).
 * fallbackToDestructiveMigration() is only the safety net for steps with no migration
 * (for example from version 1, which only existed on our test phones).
 */
@Database(
    entities = [Song::class, Setlist::class, SetlistSong::class, PracticeSession::class],
    version = 4, // v4: Rym added practice_sessions (see MIGRATION_3_4)
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun songDao(): SongDao

    abstract fun setlistDao(): SetlistDao

    abstract fun practiceSessionDao(): PracticeSessionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** Returns the one shared database instance (creates it the first time). */
        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "music_companion.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
